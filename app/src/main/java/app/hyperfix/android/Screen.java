package app.hyperfix.android;

import android.os.IBinder;
import java.lang.reflect.Method;

// Runs in the Shizuku worker (shell UID). HyperOS Greezer can freeze the app process even with a
// foreground service, and closing it from Recents force-stops it, so the key path must not
// depend on the app process at all.
final class Screen {
 private static Object power,window;
 private static Method interactive,locked;

 private static synchronized void connect()throws Exception{
  if(power!=null)return;
  Method get=Class.forName("android.os.ServiceManager").getMethod("getService",String.class);
  Object p=Class.forName("android.os.IPowerManager$Stub").getMethod("asInterface",IBinder.class).invoke(null,get.invoke(null,"power"));
  Object w=Class.forName("android.view.IWindowManager$Stub").getMethod("asInterface",IBinder.class).invoke(null,get.invoke(null,"window"));
  interactive=p.getClass().getMethod("isInteractive");
  locked=w.getClass().getMethod("isKeyguardLocked");
  window=w;power=p;
 }

 // Screen on (the keyguard may be showing).
 static boolean interactive(IBinder guard){
  try{connect();return (Boolean)interactive.invoke(power);}catch(Throwable e){synchronized(Screen.class){power=null;}return false;}
 }
 // Screen on and keyguard dismissed. Falls back to asking the app only if the system query fails.
 static boolean unlocked(IBinder guard){
  try{
   connect();
   return (Boolean)interactive.invoke(power) && !(Boolean)locked.invoke(window);
  }catch(Throwable e){
   synchronized(Screen.class){power=null;}
   try{return guard!=null && guard.isBinderAlive() && TrialGuard.unlocked(guard);}catch(Exception ignored){return false;}
  }
 }
}
