package app.hyperfix.android;
import android.os.*;
import java.util.concurrent.TimeUnit;
import java.io.*;
public final class Worker extends Binder {
 private final int ownerUid;
 public Worker(){ownerUid=-1;}
 Worker(android.content.Context context,int uid){ownerUid=uid;KeyRunner.context=context;}
 // Shizuku 13+ passes a Context when the service has this constructor (used for the flashlight).
 public Worker(android.content.Context context){this(context,-1);}
 // Watch the Shizuku server itself. The UI process can disappear without ending the listener.
 private IBinder server;
 private synchronized String startListener(IBinder guard,IBinder binder)throws RemoteException{
  if(binder==null || !binder.isBinderAlive())return "Shizuku disconnected.";
  if(server!=binder){
   binder.linkToDeath(()->{
    synchronized(Worker.this){
     if(server!=binder)return;
     server=null;
     KeyReader.command(9,null);
    }
   },0);
   server=binder;
  }
  return KeyReader.command(8,guard);
 }
 @Override protected boolean onTransact(int code,Parcel data,Parcel reply,int flags) throws RemoteException {
  if(ownerUid!=-1&&!SessionRules.owner(ownerUid,Binder.getCallingUid()))throw new SecurityException("Hyperfix only");
  if(code==16777115){System.exit(0);return true;}
  if(code<1 || code>38 || code==22 || code==24 || code==25 || reply==null) return false;
  data.enforceInterface("app.hyperfix.android.start");
  if(code==23)return wallpaper(reply,data.dataAvail()>0 && "lock".equals(data.readString()));
  String result;
  try {
   if(code>=36){
    int saved=code!=37&&data.dataAvail()>0?DebugShutdown.parse(data.readString()):-1;
    if(data.dataAvail()!=0||!Screen.unlocked(null))result="Unlock the screen. Debugging was not changed.";
    else if(code==37)result=""+DebugShutdown.snapshot(Report::read);
    else if(code==38)result=""+DebugShutdown.restore(Report::read,saved);
    else result=DebugShutdown.arm(Report::read,saved,android.os.Process.myPid(),DebugShutdown::launch);
   }
   else if(code==35)result=ShotLoop.handle(data.dataAvail()>0?data.readString():null);
   else if(code==33)result=AiMapping.handle(Report::read,data.readString());
   else if(code==32)result=PowerShortcut.handle(Report::read,data.readString());
   else if(code==31)result=sample(true);
   else if(code==30)result=FcmLoop.history(data.dataAvail()>0&&"clear".equals(data.readString()));
   else if(code==29)result=FcmPolicy.control(Report::read,data.readString());
   else if(code==28)result=FcmLoop.update(data.readString());
   else if(code==27)result=ApkInstall.handle(data);
   else if(code==16)result=""+Bridge.VERSION;
   else if(code==26)result=DrmGuard.run(data.dataAvail()>0?data.readString():null);
   else if(code==20)result=KeyRunner.configure(data.dataAvail()>0?data.readString():null);
   else if(code==21){String act=data.dataAvail()>0?data.readString():null;result=KeyActions.valid(act)?KeyRunner.run(act):"!Invalid action.";}
   else if(code==19)result=monet(data.dataAvail()>0?data.readString():null);
   else if(code==18)result=FcmLoop.unstop(data.dataAvail()>0?data.readString():null);
   else if(code==17)result=FcmLoop.saved();
   else if(code>=13)result=FcmLoop.command(code,code==13 && data.dataAvail()>0?data.readString():null);
   else if(code==12)result=KeyReader.status();
   else if(code==11)result=FcmStatus.report(Report::read);
   else if(code==10)result=sample(false);
   else if(code==8)result=startListener(data.readStrongBinder(),data.readStrongBinder());
   else if(code>=3)result=KeyReader.command(code,(code>=7 && code<=9)?data.readStrongBinder():null);
   else result=code==2?Report.capture():launch(false);
  }catch(Exception e){result="Operation failed · "+e.getClass().getSimpleName();}
  reply.writeNoException();reply.writeString(result);return true;
 }

 // Monet palette: read, or write a value rebuilt from a validated spec (see Monet).
 private static String monet(String spec)throws Exception{
  if(spec!=null && !spec.isEmpty()){
   String json=Monet.json(spec,System.currentTimeMillis());
   if(json==null)return "!Invalid values.";
   String out=Report.read("/system/bin/settings","put","secure",Monet.KEY,json).trim();
   if(!out.isEmpty())return "!Write refused · "+out;
  }
  return Report.read("/system/bin/settings","get","secure",Monet.KEY).trim();
 }

 // Op 23: the current home (or lock) screen wallpaper file, so Hyperfix can keep a copy of a
 // wallpaper set elsewhere. Shell holds READ_WALLPAPER_INTERNAL; the app does not. Reply: error
 // text ("" when fine), then 1 + the descriptor, or 0.
 private static boolean wallpaper(Parcel reply,boolean lock){
  ParcelFileDescriptor pfd=null;String error="";
  try{
   android.content.Context c=KeyRunner.context;
   if(c==null)error="Needs a newer Shizuku.";
   else pfd=android.app.WallpaperManager.getInstance(c).getWallpaperFile(lock?android.app.WallpaperManager.FLAG_LOCK:android.app.WallpaperManager.FLAG_SYSTEM);
   if(pfd==null && error.isEmpty())error=lock?"The lock screen has no image wallpaper of its own.":"The home screen has no image wallpaper.";
  }catch(Exception e){error="Cannot read the wallpaper · "+e.getClass().getSimpleName();}
  reply.writeNoException();reply.writeString(error);
  if(pfd==null)reply.writeInt(0);
  else{reply.writeInt(1);pfd.writeToParcel(reply,Parcelable.PARCELABLE_WRITE_RETURN_VALUE);}
  return true;
 }

 private static String sample(boolean connected)throws Exception{
  String battery=Report.read("/system/bin/dumpsys","battery");
  if(!connected && Discharge.plugged(battery))return "Unplug the charger and wait for the battery to start discharging.";
  long elapsed=SystemClock.elapsedRealtime();
  String stats=Report.read("/system/bin/dumpsys","-t","10","batterystats","--charged");
  // "Hyperfix" is the stored key of earlier measurements (shown as Hyperfix).
  String base=Discharge.snapshot(battery,stats,"Hyperfix",elapsed,connected);
  if(!base.startsWith("S|"))return base;
  String packages=Report.read("/system/bin/pm","list","packages","-U","--user","0");
  return SessionStats.capture(base,battery,stats,packages,System.currentTimeMillis());
 }

 static String launch(boolean camera)throws Exception{
  if(!camera)return Omni.show()?"Circle to Search requested.":"Check the Google assistant settings in Setup guide.";
  ProcessBuilder pb=new ProcessBuilder("/system/bin/am","start","--user","current","-a","android.media.action.STILL_IMAGE_CAMERA","-p","com.android.camera");
  pb.environment().remove("CLASSPATH");
  java.lang.Process p=pb.redirectErrorStream(true).start();
  if(!p.waitFor(4,TimeUnit.SECONDS)){p.destroyForcibly();return "Android timed out";}
  try(BufferedReader br=new BufferedReader(new InputStreamReader(p.getInputStream()))){
   for(String l;(l=br.readLine())!=null;)if(l.contains("Error")||l.contains("Exception"))return "Android refused to start it.";
  }
  if(p.exitValue()!=0)return "Start failed.";
  return "Camera requested.";
 }
}
