package app.hyperfix.android;

import android.content.AttributionSource;
import android.os.Binder;
import android.os.Bundle;
import android.os.IBinder;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

// Runs in the Shizuku worker (shell UID). The Context passed by Shizuku cannot open the Settings
// provider ("calling package android does not match caller's uid 2000"), so the provider is taken
// from ActivityManager as shell. One binder call per read (well under 1 ms), no process on key down.
final class AiPolicy {
 private static final IBinder TOKEN=new Binder();
 private static Object provider,source;
 private static Method call;

 static boolean free(){return AiMapping.FREE.equals(value());}

 // Current HyperOS long press value for the owner profile, "unknown" when it cannot be read.
 static synchronized String value(){
  try{return direct();}
  catch(Throwable stale){
   provider=null;
   try{return direct();}catch(Throwable unavailable){provider=null;}
  }
  // Older or changed framework: the settings command, slower but equivalent.
  try{return AiMapping.read(Report::read);}catch(Exception e){return "unknown";}
 }
 private static String direct()throws Exception{
  if(provider==null)connect();
  Bundle args=new Bundle();
  args.putInt("_user",0);
  Bundle r=(Bundle)call.invoke(provider,source,"settings","GET_system",AiMapping.KEY,args);
  String v=r==null?null:r.getString("value");
  return v==null?"unknown":v;
 }
 private static void connect()throws Exception{
  Object am=Class.forName("android.app.ActivityManager").getMethod("getService").invoke(null);
  Object holder=am.getClass().getMethod("getContentProviderExternal",String.class,int.class,IBinder.class,String.class)
    .invoke(am,"settings",0,TOKEN,"hyperfix");
  Field f=holder.getClass().getDeclaredField("provider");
  f.setAccessible(true);
  source=new AttributionSource.Builder(android.os.Process.myUid()).setPackageName("com.android.shell").build();
  call=Class.forName("android.content.IContentProvider")
    .getMethod("call",AttributionSource.class,String.class,String.class,String.class,Bundle.class);
  provider=f.get(holder);
 }
}
