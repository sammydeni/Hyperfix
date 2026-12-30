package app.hyperfix.android;

import android.content.*;
import android.content.pm.ActivityInfo;
import android.os.*;
import java.util.concurrent.*;
import rikka.shizuku.Shizuku;

// Shizuku+ opt-in Locale plugin. Only the two documented actions, always addressed
// to the manager package. There is no exported entry point in Hyperfix for this operation.
final class PlusControl {
 static final String MANAGER="moe.shizuku.privileged.api";
 private static final String PLUGIN="af.shizuku.manager.automation.locale.";
 private static final String LOCALE="com.twofortyfouram.locale.intent.";
 private static final ComponentName FIRE=new ComponentName(MANAGER,PLUGIN+"LocaleActionFireReceiver");
 private static final ComponentName QUERY=new ComponentName(MANAGER,PLUGIN+"LocaleConditionQueryReceiver");
 private static final String DEBUG="pausedDebugging";
 static int saved(Context c){return Bridge.prefs(c).getInt(DEBUG,0);}
 private static final String REQUEST="plusResumeOffered";
 static boolean supported(Context c){
  if(Bridge.builtIn())return false;
  try{
   for(ComponentName component:new ComponentName[]{FIRE,QUERY}){
    ActivityInfo info=c.getPackageManager().getReceiverInfo(component,0);
    if(!info.enabled||!info.exported||!info.applicationInfo.enabled)return false;
   }
   return true;
  }catch(Exception unavailable){return false;}
 }
 static boolean offerResume(Context c){
  return PauseControl.paused(c)&&Bridge.prefs(c).getBoolean(REQUEST,false);
 }
 private static int status(Context c)throws InterruptedException{
  ArrayBlockingQueue<Integer> result=new ArrayBlockingQueue<>(1);
  c.sendOrderedBroadcast(new Intent(LOCALE+"action.QUERY_CONDITION").setComponent(QUERY),null,
    new BroadcastReceiver(){@Override public void onReceive(Context ctx,Intent i){result.offer(getResultCode());}},
    null,0,null,null);
  Integer code=result.poll(1800,TimeUnit.MILLISECONDS);
  return code==null?0:code;
 }
 private static void send(Context c,boolean start){
  Bundle action=new Bundle();
  action.putString("shizuku_plus_action",start?"start":"stop");
  c.sendBroadcast(new Intent(LOCALE+"action.FIRE_SETTING").setComponent(FIRE)
   .putExtra(LOCALE+"extra.BUNDLE",action));
 }
 // Never conclude that the server stopped from a missing binder alone.
 private static boolean verified(Context c,boolean start)throws InterruptedException{
  return PauseRules.plusConfirmed(start,status(c),Shizuku.pingBinder(),Bridge.ready());
 }
 private static boolean await(Context c,boolean start)throws InterruptedException{
  // Without Wi-Fi the first start only opens Shizuku+'s local TCP port, then waits for a network.
  // A new start finds that port and takes less than a second. Shizuku+ ignores it while the
  // first one is still running, so it is repeated about every 3 seconds, for up to 30.
  for(int n=0;n<(start?33:9);n++){
   Thread.sleep(n<3?350:900);
   if(start&&n>3&&n%3==0&&!Shizuku.pingBinder())send(c,true);
   if(Shizuku.pingBinder()==start&&verified(c,start))return true;
  }
  return false;
 }
 // Pauses the listeners, stops Shizuku+ and turns debugging off, in this order.
 // "" when everything is off, otherwise what is left.
 static String stop(Context c)throws Exception{
  if(!supported(c)||!Bridge.ready()||!verified(c,true))return "Shizuku+ is not running or not authorised. Nothing changed.";
  synchronized(PauseControl.LOCK){
   if(PauseControl.paused(c))return "";
   int original=DebugShutdown.parse(Bridge.execute(c,37));
   if(original<0)return "Cannot read the debugging switches. Unlock the phone and try again. Nothing changed.";
   PauseControl.pause(c);
   if(!PauseControl.paused(c)||!Bridge.ready()||!stopped(c))
    return "Could not confirm that the listeners stopped. Shizuku+ and debugging are still on.";
   if(!Bridge.prefs(c).edit().putBoolean(REQUEST,true).putInt(DEBUG,original).commit())return "Could not save what to turn back on. Shizuku+ and debugging are still on.";
   Alert.check(c);
   String armed;
   try{armed=Bridge.execute(c,36,""+original);}catch(Exception e){armed="The service did not answer.";}
   if(!DebugShutdown.ARMED.equals(armed))return "Listeners are off. Shizuku+ and debugging are still on. "+armed;
   send(c,false);
  }
  if(!await(c,false))return "Listeners are off, but Shizuku+ did not stop, so debugging stays on. In Shizuku+, turn on Allow automation apps.";
  return debuggingOff(c);
 }
 // Read by the app itself: neither Shizuku nor ADB is there any more.
 private static String debuggingOff(Context c)throws InterruptedException{
  for(int n=0;n<20&&debugging(c)!=0;n++)Thread.sleep(400);
  int now=debugging(c);
  return now==0?"":now<0?"Cannot read the debugging switches. Check Developer options.":
   DebugShutdown.names(now)+" still on. Check Developer options.";
 }
 private static int debugging(Context c){
  try{
   ContentResolver r=c.getContentResolver();
   return (android.provider.Settings.Global.getInt(r,"adb_enabled",0)!=0?1:0)
    +(android.provider.Settings.Global.getInt(r,"adb_wifi_enabled",0)!=0?2:0);
  }catch(RuntimeException unreadable){return DebugShutdown.UNKNOWN;}
 }
 private static boolean stopped(Context c)throws Exception{
  for(int op:new int[]{12,15,35}){
   String state=Bridge.peek(c,op,"0|",null);
   if(state==null||!state.startsWith("0|"))return false;
  }
  return true;
 }
 // Called by OffSwitch and AutoStop. Turns back on only what was on. Still paused if it fails.
 static String start(Context c)throws Exception{
  int original=saved(c);
  if(!offerResume(c)||original<0||original>3)return "Nothing saved to turn back on.";
  if(!Bridge.ready()){
   if(!supported(c))return "Start Shizuku+ from its app, then try again.";
   int prior=status(c);
   if(prior==17)send(c,true);
   else if(prior!=16)return "Shizuku+ does not answer. Open it, then try again.";
   if(!await(c,true))return "Shizuku+ did not start. Start it from its app, on Wi-Fi if possible, then try again.";
  }
  if(original!=0){
   int current=DebugShutdown.parse(Bridge.execute(c,38,""+original));
   // Android turns Wireless debugging off by itself without Wi-Fi: not a reason to stay off.
   if(current<0||(original&~current&1)!=0)return "Could not turn "+DebugShutdown.names(original)+" back on. Unlock the phone and try again.";
  }
  return PauseControl.resume(c);
 }
 static void clear(SharedPreferences.Editor prefs){prefs.remove(REQUEST).remove(DEBUG);AutoStop.clear(prefs);}
}
