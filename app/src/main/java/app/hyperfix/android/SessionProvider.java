package app.hyperfix.android;

import android.content.Context;
import android.content.pm.PackageManager;
import android.os.*;
import rikka.shizuku.Shizuku;
import rikka.shizuku.ShizukuProvider;

// Reuse the protected Shizuku endpoint. The regular manager protocol stays unchanged.
public final class SessionProvider extends ShizukuProvider {
 static final String ATTACH="app.hyperfix.android.ATTACH_LOCAL";
 static final SessionRules approval=new SessionRules();
 static boolean manager(Context c){
  try{c.getPackageManager().getApplicationInfo(MANAGER_APPLICATION_ID,0);return true;}
  catch(PackageManager.NameNotFoundException absent){return false;}
  catch(RuntimeException uncertain){return true;}
 }
 @Override public Bundle call(String method,String arg,Bundle extras){
  if(!ATTACH.equals(method))return super.call(method,arg,extras);
  int caller=Binder.getCallingUid();
  if(caller!=SessionRules.SHELL||extras==null||Build.VERSION.SDK_INT<31)return null;
  long identity=Binder.clearCallingIdentity();
  try{
   Context a=getContext().getApplicationContext();
   IBinder worker=extras.getBinder("worker");
   synchronized(Bridge.class){
    if(!approval.admit(SystemClock.elapsedRealtime(),caller,manager(a)||Shizuku.pingBinder(),
        Bridge.local!=null||Bridge.remote!=null,Bridge.current(worker)))return null;
    worker.linkToDeath(()->Bridge.disconnected(a,worker),0);
    if(!worker.isBinderAlive())return null;
    Bridge.local=worker;
   }
   Bundle result=new Bundle();
   result.putBinder("owner",Bridge.owner);
   new Thread(()->Resume.run(a,"Built-in service"),"Hyperfix-session").start();
   return result;
  }catch(Exception e){return null;}
  finally{Binder.restoreCallingIdentity(identity);}
 }
}
