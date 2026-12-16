package app.hyperfix.android;

import android.os.Bundle;
import android.os.IBinder;
import android.os.SystemClock;
import java.lang.reflect.Method;

// Circle to Search straight from the Shizuku worker: the voice interaction service starts an
// omni session of the default assistant (Google). Removes the need for MiCTS when it works.
final class Omni {
 static boolean show(){
  try{
   Object binder=Class.forName("android.os.ServiceManager").getMethod("getService",String.class).invoke(null,"voiceinteraction");
   Object vims=Class.forName("com.android.internal.app.IVoiceInteractionManagerService$Stub")
     .getMethod("asInterface",IBinder.class).invoke(null,binder);
   Bundle args=new Bundle();
   args.putLong("invocation_time_ms",SystemClock.elapsedRealtime());
   args.putInt("omni.entry_point",1);
   // 7 = SHOW_WITH_ASSIST | SHOW_WITH_SCREENSHOT | SHOW_SOURCE_ASSIST_GESTURE.
   Method m=vims.getClass().getMethod("showSessionFromSession",IBinder.class,Bundle.class,int.class,String.class);
   return Boolean.TRUE.equals(m.invoke(vims,null,args,7,"hyperOS_home"));
  }catch(Throwable e){return false;}
 }
 // Plain assistant session (Gemini overlay): SHOW_WITH_ASSIST | SHOW_SOURCE_ASSIST_GESTURE, no screenshot.
 static boolean assistant(){
  try{
   Object binder=Class.forName("android.os.ServiceManager").getMethod("getService",String.class).invoke(null,"voiceinteraction");
   Object vims=Class.forName("com.android.internal.app.IVoiceInteractionManagerService$Stub")
     .getMethod("asInterface",IBinder.class).invoke(null,binder);
   Bundle args=new Bundle();
   args.putLong("invocation_time_ms",SystemClock.elapsedRealtime());
   Method m=vims.getClass().getMethod("showSessionFromSession",IBinder.class,Bundle.class,int.class,String.class);
   return Boolean.TRUE.equals(m.invoke(vims,null,args,5,"hyperOS_home"));
  }catch(Throwable e){return false;}
 }
}
