package app.hyperfix.android;

import android.content.AttributionSource;
import android.content.Context;
import android.os.*;
import java.lang.reflect.*;

// Adapted from RikkaW's Shizuku-API/server-shared UserService (MIT, LICENSE-Shizuku).
// Only this APK's Worker can be created. No dynamic class, package or command arguments.
// Runs from an explicitly authorised ADB terminal, never from an app background job.
public final class LocalUserService {
 private static final String PKG="app.hyperfix.android",AUTH=PKG+".shizuku";
 public static void main(String[] args)throws Exception{
  if(args.length!=0||android.os.Process.myUid()!=SessionRules.SHELL||Build.VERSION.SDK_INT<31)
   throw new SecurityException("Requires Android 12+ and an authorised ADB shell.");
  Looper.prepareMainLooper();
  Class<?> thread=Class.forName("android.app.ActivityThread");
  Object system=thread.getMethod("systemMain").invoke(null);
  Context base=(Context)thread.getMethod("getSystemContext").invoke(system);
  Context context=base.createPackageContext(PKG,0);
  int uid=context.getApplicationInfo().uid;
  if(!SessionRules.owner(uid,uid))throw new SecurityException("Main profile only");
  Worker worker=new Worker(context,uid);
  Bundle data=new Bundle();data.putBinder("worker",worker);
  Bundle reply=attach(data);
  IBinder owner=reply==null?null:reply.getBinder("owner");
  if(owner==null){
   System.err.println("Session declined. Open Home → Shizuku → Built-in service and approve a session.");
   System.exit(1);return;
  }
  owner.linkToDeath(()->{System.exit(0);},0);
  System.out.println("Hyperfix UserService connected. Keep this terminal open. Stop from Home → Shizuku.");
  Looper.loop();
 }

 // The system context belongs to Android, so use the same explicit shell attribution as AiPolicy.
 private static Bundle attach(Bundle data)throws Exception{
  Object am=Class.forName("android.app.ActivityManager").getMethod("getService").invoke(null);
  IBinder token=new Binder();
  Object holder=am.getClass().getMethod("getContentProviderExternal",String.class,int.class,IBinder.class,String.class)
   .invoke(am,AUTH,0,token,"hyperfix");
  if(holder==null)return null;
  try{
   Field field=holder.getClass().getDeclaredField("provider");field.setAccessible(true);
   Object provider=field.get(holder);
   AttributionSource source=new AttributionSource.Builder(SessionRules.SHELL).setPackageName("com.android.shell").build();
   return (Bundle)Class.forName("android.content.IContentProvider")
    .getMethod("call",AttributionSource.class,String.class,String.class,String.class,Bundle.class)
    .invoke(provider,source,AUTH,SessionProvider.ATTACH,null,data);
  }finally{
   am.getClass().getMethod("removeContentProviderExternal",String.class,IBinder.class).invoke(am,AUTH,token);
  }
 }
}
