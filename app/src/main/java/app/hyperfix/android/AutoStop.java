package app.hyperfix.android;

import android.content.*;
import android.os.*;
import java.util.*;

// Turns Shizuku+, Hyperfix listeners and debugging off while an app chosen by the user is open,
// and brings back what was on after leaving it. Keeper reports which app is in front: only the
// package name is compared, nothing is stored or logged about other apps.
final class AutoStop {
 private static final String APPS="autoStopApps",ACTIVE="autoStopFor",RESULT="autoStopResult";
 // Long enough to read a code in another app and come back.
 static final long AWAY_MS=20000,RETRY_MS=15000;
 private static final int TRIES=4;
 private static Handler worker;
 private static volatile boolean working;
 private static volatile String last="";
 private static int tries;
 private static Runnable restore;
 private AutoStop(){}

 static Set<String> apps(Context c){return new TreeSet<>(Bridge.prefs(c).getStringSet(APPS,Collections.emptySet()));}
 static void save(Context c,Set<String> apps){
  Bridge.prefs(c).edit().putStringSet(APPS,new HashSet<>(apps)).apply();
  Keeper.refresh();
 }
 // The app everything is off for, or "".
 static String active(Context c){return Bridge.prefs(c).getString(ACTIVE,"");}
 static String result(Context c){return Bridge.prefs(c).getString(RESULT,"");}
 static boolean needed(Context c){return !apps(c).isEmpty()||!active(c).isEmpty();}
 static void clear(SharedPreferences.Editor prefs){prefs.remove(ACTIVE).remove(RESULT);}
 static String label(Context c,String pkg){
  try{
   android.content.pm.PackageManager pm=c.getPackageManager();
   return pm.getApplicationLabel(pm.getApplicationInfo(pkg,0)).toString();
  }catch(Exception e){return pkg;}
 }
 // Shared with OffSwitch.
 static synchronized Handler worker(){
  if(worker==null){
   HandlerThread t=new HandlerThread("Hyperfix-auto");t.start();
   worker=new Handler(t.getLooper());
  }
  return worker;
 }
 // Main thread, from Keeper.
 static void seen(Context c,String pkg,String window){
  if(pkg==null||pkg.equals(last))return;
  Context a=c.getApplicationContext();
  boolean selected=apps(a).contains(pkg);
  if(!selected){
   if(active(a).isEmpty()&&!working){last=pkg;return;}
   // The shade, the keyboard, dialogs and floating windows do not mean the app was left.
   if(!screen(a,pkg,window))return;
  }
  last=pkg;
  if(selected)working=true;
  worker().post(()->act(a,pkg,selected));
 }
 private static boolean screen(Context a,String pkg,String window){
  if(pkg.equals("android")||pkg.equals("com.android.systemui"))return false;
  if(AutoRules.homePanel(pkg,window))return true;
  android.content.pm.ResolveInfo home=a.getPackageManager().resolveActivity(
   new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),android.content.pm.PackageManager.MATCH_DEFAULT_ONLY);
  if(home!=null&&pkg.equals(home.activityInfo.packageName))return true;
  if(window==null)return false;
  try{a.getPackageManager().getActivityInfo(new ComponentName(pkg,window),0);return true;}
  catch(Exception notAnActivity){return false;}
 }
 private static void act(Context a,String pkg,boolean selected){
  int step=AutoRules.next(selected,PauseControl.paused(a),!active(a).isEmpty());
  if(step==AutoRules.STOP||step==AutoRules.KEEP)cancel();
  try{if(step==AutoRules.STOP)stop(a,pkg);}
  finally{if(selected)working=false;}
  if(step==AutoRules.LEAVE){cancel();tries=0;later(a,AWAY_MS);}
 }
 static void cancel(){if(restore!=null)worker.removeCallbacks(restore);restore=null;}
 private static void later(Context a,long ms){
  restore=()->restore(a);
  worker.postDelayed(restore,ms);
 }
 private static void stop(Context a,String pkg){
  // Written first: if this process dies half way, leaving the app still restores everything.
  Bridge.prefs(a).edit().putString(ACTIVE,pkg).remove(RESULT).commit();
  String r;
  OffSwitch.busy(a,"Turning off…");
  try{r=PlusControl.stop(a);}
  catch(Exception e){r="Could not turn everything off.";}
  boolean off=r.isEmpty();
  SharedPreferences.Editor e=Bridge.prefs(a).edit();
  if(!PauseControl.paused(a))clear(e);
  else if(!off)e.putString(RESULT,r);
  e.commit();
  OffSwitch.busy(a,"");
  Alert.check(a);
  toast(a,off?"Hyperfix · Everything is off":"Hyperfix · "+r);
 }
 private static void restore(Context a){
  restore=null;
  if(active(a).isEmpty())return;
  if(!a.getSystemService(PowerManager.class).isInteractive()||
    a.getSystemService(android.app.KeyguardManager.class).isKeyguardLocked()){later(a,RETRY_MS);return;}
  String r;
  try{
   // Without a saved stop request only the listeners were paused.
   OffSwitch.busy(a,"Turning on…");
   r=PlusControl.offerResume(a)?PlusControl.start(a):PauseControl.resume(a);
  }catch(Exception e){r="Could not turn everything back on.";}
  finally{OffSwitch.busy(a,"");}
  if(!PauseControl.paused(a)){toast(a,"Hyperfix · Everything is back on");Keeper.refresh();return;}
  if(++tries<TRIES){later(a,RETRY_MS);return;}
  Bridge.prefs(a).edit().putString(RESULT,r).commit();
  Alert.check(a);
 }
 private static void toast(Context a,String text){
  new Handler(Looper.getMainLooper()).post(()->android.widget.Toast.makeText(a,text,android.widget.Toast.LENGTH_LONG).show());
 }
}
