package app.hyperfix.android;

import android.content.Context;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import java.util.concurrent.TimeUnit;

// Runs in the Shizuku worker (shell UID): every action is a fixed command or system call.
final class KeyRunner {
 static volatile KeyActions.Config config=KeyActions.parse(KeyActions.DEFAULT);
 static volatile Context context;

 // Op 20: without an argument returns the current configuration, otherwise replaces it.
 static String configure(String raw){
  if(raw!=null && !raw.isEmpty()){
   KeyActions.Config c=KeyActions.parse(raw);
   if(c==null)return "!Invalid key settings.";
   config=c;
  }
  return config.format();
 }

 static String run(String action){
  try{
   String r=execute(action);
   if(config.vibrate && !action.equals("none"))exec("/system/bin/cmd","vibrator_manager","synced","oneshot","40");
   return r;
  }catch(Exception e){return KeyActions.name(action)+" failed · "+e.getClass().getSimpleName();}
 }

 private static String execute(String a)throws Exception{
  if(a.startsWith("app:"))return openApp(a.substring(4));
  switch(a){
   case "none": return "No action.";
   case "circle": return Worker.launch(false);
   case "camera": return Screen.unlocked(null)?Worker.launch(true):secureCamera();
   case "torch": return torch();
   case "playpause": return exec("/system/bin/cmd","media_session","dispatch","play-pause")?"Play / pause sent.":"Media key refused.";
   case "next": return exec("/system/bin/cmd","media_session","dispatch","next")?"Next track sent.":"Media key refused.";
   case "screenshot": return exec("/system/bin/input","keyevent","120")?"Screenshot requested.":"Screenshot refused.";
   case "dnd": {
    boolean on=!"0".equals(Report.read("/system/bin/settings","get","global","zen_mode").trim());
    exec("/system/bin/cmd","notification","set_dnd",on?"off":"priority");
    return on?"Do Not Disturb off.":"Do Not Disturb on.";
   }
   case "ringer": return ringer();
   case "notifications": return exec("/system/bin/cmd","statusbar","expand-notifications")?"Notification shade opened.":"Shade refused.";
   case "controls": return exec("/system/bin/cmd","statusbar","expand-settings")?"Control Center opened.":"Control Center refused.";
   case "recents": return exec("/system/bin/input","keyevent","187")?"Recent apps opened.":"Recents refused.";
   case "assistant": return Omni.assistant()?"Gemini requested.":"Gemini not available.";
   case "lens": return lens();
   case "scanner": return start("com.xiaomi.scanner/.app.ScanActivity","Xiaomi Scanner");
   default: return "Unknown action.";
  }
 }

 // Locked: the secure camera opens over the keyguard without unlocking (gallery limited to new
 // photos), like the power key double press. Explicit component: the action alone shows a chooser.
 private static String secureCamera()throws Exception{
  exec("/system/bin/input","keyevent","KEYCODE_WAKEUP");
  String out=Report.read("/system/bin/am","start","--user","current","-a","android.media.action.STILL_IMAGE_CAMERA_SECURE","-n","com.android.camera/.Camera");
  return out.contains("Error")||out.contains("Exception")?"Camera could not be opened.":"Camera opened over the lock screen.";
 }
 private static boolean exec(String... args)throws Exception{
  ProcessBuilder pb=new ProcessBuilder(args);
  pb.environment().remove("CLASSPATH");
  Process p=pb.redirectErrorStream(true).start();
  if(!p.waitFor(4,TimeUnit.SECONDS)){p.destroyForcibly();return false;}
  return p.exitValue()==0;
 }
 private static String start(String component,String label)throws Exception{
  String out=Report.read("/system/bin/am","start","--user","current","-n",component);
  return out.contains("Error")||out.contains("Exception")?label+" could not be opened.":label+" opened.";
 }
 // Lens refuses a direct start without a calling app ("must be started for result"):
 // the Google Lens app launcher starts it from its own package.
 private static String lens()throws Exception{
  String r=openApp(LENS);
  return r.startsWith("App not found")?"Google Lens needs the Google Lens app from Play Store.":"Google Lens opened.";
 }
 static final String LENS="com.google.ar.lens";
 private static String openApp(String pkg)throws Exception{
  String out=Report.read("/system/bin/cmd","package","resolve-activity","--brief","--user","0","-a","android.intent.action.MAIN","-c","android.intent.category.LAUNCHER",pkg).trim();
  String[] lines=out.split("\n");
  String comp=lines[lines.length-1].trim();
  if(!comp.startsWith(pkg+"/"))return "App not found: "+pkg;
  return start(comp,"App");
 }

 // Ringer: normal ↔ vibrate through IAudioService (no shell command for it on HyperOS 4).
 private static String ringer()throws Exception{
  Object binder=Class.forName("android.os.ServiceManager").getMethod("getService",String.class).invoke(null,"audio");
  Object audio=Class.forName("android.media.IAudioService$Stub").getMethod("asInterface",IBinder.class).invoke(null,binder);
  int mode=(Integer)audio.getClass().getMethod("getRingerModeExternal").invoke(audio);
  int next=mode==2?1:2;
  audio.getClass().getMethod("setRingerModeExternal",int.class,String.class).invoke(audio,next,"com.android.shell");
  return next==1?"Vibrate mode.":"Sound on.";
 }

 private static CameraManager cameras;
 private static String torchId;
 private static volatile boolean torchOn;
 private static synchronized String torch()throws Exception{
  if(cameras==null){
   Context c=context;
   if(c==null)return "Flashlight needs a newer Shizuku.";
   CameraManager m=c.getSystemService(CameraManager.class);
   for(String id:m.getCameraIdList()){
    CameraCharacteristics ch=m.getCameraCharacteristics(id);
    Integer facing=ch.get(CameraCharacteristics.LENS_FACING);
    if(Boolean.TRUE.equals(ch.get(CameraCharacteristics.FLASH_INFO_AVAILABLE)) && facing!=null && facing==CameraCharacteristics.LENS_FACING_BACK){torchId=id;break;}
   }
   if(torchId==null)return "No flashlight found.";
   HandlerThread t=new HandlerThread("Hyperfix-torch");t.start();
   m.registerTorchCallback(new CameraManager.TorchCallback(){
    @Override public void onTorchModeChanged(String id,boolean enabled){if(id.equals(torchId))torchOn=enabled;}
   },new Handler(t.getLooper()));
   cameras=m;
   Thread.sleep(150);
  }
  boolean on=!torchOn;
  cameras.setTorchMode(torchId,on);
  return on?"Flashlight on.":"Flashlight off.";
 }
}
