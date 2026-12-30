package app.hyperfix.android;
import android.content.*;
import android.os.*;
import java.util.concurrent.*;
import java.util.*;
import rikka.shizuku.Shizuku;
final class Bridge {
 static SharedPreferences prefs(Context c){return c.getSharedPreferences("private",0);}
 static final Binder owner=new Binder();
 static volatile IBinder local;
 static boolean builtIn(){IBinder b=local;return b!=null&&b.isBinderAlive();}
 static boolean running(){return builtIn()||Shizuku.pingBinder();}
 static boolean ready(){return local!=null?builtIn():Shizuku.pingBinder() && Shizuku.checkSelfPermission()==0;}
 private static IBinder worker(){IBinder b=local;return b!=null?b:remote;}
 static void disconnected(Context a,IBinder service){
  synchronized(Bridge.class){if(local!=service)return;local=null;}
  Alert.later(a,1000);
  if(Shizuku.pingBinder())new Thread(()->Resume.run(a,"External Shizuku"),"Hyperfix-reconnect").start();
 }
 static synchronized boolean endLocal(Context a)throws Exception{
  IBinder b=local;
  if(b==null)return true;
  keepFcm(a,b);
  Parcel d=Parcel.obtain();
  try{
   b.transact(16777115,d,null,IBinder.FLAG_ONEWAY);
   return true;
  }finally{d.recycle();}
 }
 static volatile IBinder remote;
 static volatile CountDownLatch latch;
 static volatile Context app;
 static final ServiceConnection connection=new ServiceConnection(){
  public void onServiceConnected(ComponentName n,IBinder b){remote=b; CountDownLatch l=latch;if(l!=null)l.countDown();}
  // The worker died (not an unbind): restart what was on after a short pause, not at the next periodic check.
  public void onServiceDisconnected(ComponentName n){
   remote=null;
   Context a=app;
   if(a!=null)new Thread(()->{
    try{Thread.sleep(3000);if(ready())Resume.run(a,"worker restart");}catch(Throwable ignored){}
   },"Hyperfix-reconnect").start();
  }
 };
 // Daemon: the worker keeps listening when HyperOS force-stops the app (swipe from Recents).
 // Bump VERSION whenever worker code changes, so Shizuku replaces a running old worker.
 static final int VERSION=57;
 static Shizuku.UserServiceArgs args(Context c){
  return new Shizuku.UserServiceArgs(new ComponentName(c.getPackageName(),Worker.class.getName()))
    .daemon(true).processNameSuffix("hyperfix").version(VERSION);
 }
 // Continuous listening state without starting a worker: "1|status" or "0|status".
 static String status(Context c) throws Exception {return peek(c,12,"0|Continuous listening is off.");}
 // Query a running worker (op 12 key, 15 FCM) without starting one.
 static synchronized String peek(Context c,int op,String idle) throws Exception {
  return peek(c,op,idle,idle);
 }
 // The dashboard must distinguish a missing worker from a pending or failed connection.
 static synchronized String peek(Context c,int op,String idle,String unknown) throws Exception {
  if(!ready())return unknown;
  if(local!=null)return execute(c,op);
  IBinder b=remote;
  if(b==null || !b.pingBinder()){
   latch=new CountDownLatch(1);
   if(Shizuku.peekUserService(args(c),connection)<0)return idle;
   if(!latch.await(2,TimeUnit.SECONDS))return unknown;
   // peekUserService attaches to a worker of any version: retire one left by an older build.
   if(!current(remote)){
    keepFcm(c,remote);
    Shizuku.unbindUserService(args(c),connection,true);
    remote=null;
    return unknown;
   }
  }
  return execute(c,op);
 }
 static boolean current(IBinder b){
  if(b==null)return false;
  Parcel d=Parcel.obtain(),r=Parcel.obtain();
  try{
   d.writeInterfaceToken("app.hyperfix.android.start");
   if(!b.transact(16,d,r,0))return false;
   r.readException();
   return (""+VERSION).equals(r.readString());
  }catch(Exception e){return false;}finally{d.recycle();r.recycle();}
 }
 // FCM protection counters, kept in the app's private preferences so they survive worker
 // restarts (op 17 reads them, op 13 takes them back). Called before retiring a worker and periodically.
 static String savedFcm(Context c){
  SharedPreferences p=prefs(c);
  String state=p.getString("fcmState",null);
  long stopped=p.getLong("fcmStoppedAt",0);
  return state!=null||stopped==0?state:"history="+stopped+" false\n";
 }
 static void keepFcm(Context c,IBinder b){
  if(b==null)return;
  Parcel d=Parcel.obtain(),r=Parcel.obtain();
  try{
   d.writeInterfaceToken("app.hyperfix.android.start");
   if(!b.transact(17,d,r,0))return;
   r.readException();
   String v=r.readString();
   if(v!=null && !v.isEmpty())prefs(c).edit().putString("fcmState",v).apply();
  }catch(Exception ignored){}finally{d.recycle();r.recycle();}
 }
 static void keepFcm(Context c){
  try{if(peek(c,15,"0|").startsWith("1|"))keepFcm(c,worker());}catch(Exception ignored){}
 }
 // Apps to bring back from the stopped state, chosen by the user in the Notifiche page.
 static String sendUnstop(Context c) throws Exception {android.content.SharedPreferences p=prefs(c);
  return execute(c,18,p.getString("nightMode","off")+"|"+p.getString("auro","")+"|"+p.getString("unstop",""));}
 // AI key actions chosen in the Tasto AI page (op 20, validated again by the worker).
 static String sendKeyConfig(Context c) throws Exception {return execute(c,20,prefs(c).getString("keyConfig",KeyActions.DEFAULT));}
 static String execute(Context c,int operation) throws Exception {return execute(c,operation,null);}
 static synchronized String execute(Context c,int operation,String arg) throws Exception {
  if(operation==9 && !status(c).startsWith("1|"))return "Continuous listening is off.";
  if(operation==14 && !peek(c,15,"0|").startsWith("1|"))return "0|FCM protection is off.";
  return call(c,operation,arg,Parcel::readString,s->s);
 }
 // Copy of the current home or lock screen wallpaper (op 23), or an error message.
 static Object wallpaper(Context c,boolean lock) throws Exception {
  return call(c,23,lock?"lock":"home",r->{
   String error=r.readString();
   return r.readInt()==1?ParcelFileDescriptor.CREATOR.createFromParcel(r):error;
  },s->s);
 }
 // The installer only supplies descriptors for the private files reviewed by the user.
 static String install(Context context,ApkSet set)throws Exception{
  if(!Integer.toString(VERSION).equals(execute(context,16)))return "Start Shizuku and authorise Hyperfix.";
  IBinder service=worker();
  if(service==null || !current(service))return "Shizuku is not connected.";
  Parcel request=Parcel.obtain(),reply=Parcel.obtain();
  try{
   request.writeInterfaceToken("app.hyperfix.android.start");
   request.writeString(set.pkg);
   request.writeInt(set.files.size());
   for(java.io.File file:set.files){
    try(ParcelFileDescriptor fd=ParcelFileDescriptor.open(file,ParcelFileDescriptor.MODE_READ_ONLY)){
     fd.writeToParcel(request,0);
    }
   }
   if(!service.transact(27,request,reply,0))return "Installer is not available.";
   reply.readException();
   return reply.readString();
  }finally{request.recycle();reply.recycle();}
 }
 interface Reader<T>{T read(Parcel r);}
 private static synchronized <T> T call(Context c,int operation,String arg,Reader<T> reader,java.util.function.Function<String,T> fail) throws Exception {
  for(int n=0;n<20&&!ready();n++)Thread.sleep(50);
  if(!ready())return fail.apply("Check Shizuku and its permission.");
  boolean embedded=local!=null;
  IBinder b=worker();
  // A worker of an older build may still be shutting down: never send it new operations.
  for(int attempt=0;!embedded && (b==null || !b.pingBinder() || !current(b)) && attempt<3;attempt++){
   if(b!=null && b.pingBinder()){Shizuku.unbindUserService(args(c),connection,true);remote=null;Thread.sleep(300);}
   latch=new CountDownLatch(1);
   Shizuku.bindUserService(args(c),connection);
   if(!latch.await(3,TimeUnit.SECONDS)) return fail.apply("Shizuku service did not start.");
   b=remote;
  }
  if(b==null || !current(b))return fail.apply("Shizuku service not updated yet. Try again.");
  Parcel d=Parcel.obtain(),r=Parcel.obtain();
  try{d.writeInterfaceToken("app.hyperfix.android.start");
   if(operation>=7 && operation<=9)d.writeStrongBinder(new TrialGuard(c));
   if(operation==8)d.writeStrongBinder(embedded?owner:Shizuku.getBinder());
   if(arg!=null)d.writeString(arg);
   if(!b.transact(operation,d,r,0))return fail.apply("Service not available");
   r.readException();return reader.read(r);
  }finally{d.recycle();r.recycle();}
 }
}
