package app.hyperfix.android;

import android.view.View;
import android.content.*;
import android.content.pm.*;
import android.widget.*;
import java.util.*;
import java.util.function.Consumer;

// Main-profile app selection. Intent visibility avoids unrestricted package enumeration.
final class PushPanel {
 private final Main ui;
 private final SharedPreferences prefs;
 private final TextView apps,profile;
 private final Switch night;
 private boolean busy;
 PushPanel(Main activity){
  ui=activity;
  prefs=Bridge.prefs(ui);
  apps=ui.item("App","Protected apps",this::chooser);
  profile=ui.item("Set","Default profile",()->new ProfilePanel(ui,this).open());
  night=ui.option("Nighttime protection","Experimental. Keeps Google Play services from being frozen, also during the day. May use more battery.",this::flipNight);
  refresh();
 }
 private List<String> list(String key){return FcmGuard.packages(prefs.getString(key,""));}
 private boolean nightOn(){return !"off".equals(prefs.getString("nightMode","off"));}
 void refresh(){
  Set<String> all=new HashSet<>(list("unstop"));all.addAll(list("auro"));
  apps.setText(all.isEmpty()?"No app protected":all.size()+(all.size()==1?" app":" apps"));
  profile.setText(new ProfilePanel(ui,this).summary());
  night.setChecked(nightOn());
 }
 void work(java.util.concurrent.Callable<String> task,Consumer<String> done){
  if(busy){ui.toast("Finishing the previous change…");ui.redraw();return;}
  busy=true;
  ProfileSync.queue.execute(()->{
   String v;
   try{v=task.call();}catch(Exception e){v="Could not verify this change. Check Shizuku and ROM support.";}
   final String result=v;
   ui.runOnUiThread(()->{
    busy=false;
    if(!ui.isDestroyed()&&!ui.isFinishing()){refresh();done.accept(result);}
   });
  });
 }
 private void flipNight(){
  boolean on=nightOn();
  night.setChecked(on);
  if(PausePanel.guard(ui))return;
  work(()->{
   String req=on?("added".equals(prefs.getString("nightMode","off"))?"night-remove":"night-keep"):"night-on";
   String result=Bridge.execute(ui,28,req);
   if(on?!result.equals("OK"):!result.equals("added")&&!result.equals("keep"))return result;
   prefs.edit().putString("nightMode",on?"off":result).apply();
   return on?"Nighttime protection off":"Nighttime protection on";
  },ui::toast);
 }
 // One line per app; the page of an app has a switch for each protection.
 private void chooser(){
  ui.open("Protected apps",()->{
   ui.label("FCM marks apps that can receive push messages. Tap an app to choose its protections.",14,Main.SOFT);
   Map<String,String> labels=new HashMap<>();
   Set<String> detected=new HashSet<>();
   ui.load(()->{
    PackageManager pm=ui.getPackageManager();
    List<ResolveInfo> entries=new ArrayList<>(pm.queryBroadcastReceivers(new Intent(FcmPolicy.RECEIVE),0));
    entries.addAll(pm.queryIntentServices(new Intent(FcmPolicy.MESSAGE),0));
    int detectedCount=entries.size();
    entries.addAll(pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0));
    for(int i=0;i<entries.size();i++){
     ResolveInfo r=entries.get(i);
     ApplicationInfo a=r.serviceInfo!=null?r.serviceInfo.applicationInfo:r.activityInfo.applicationInfo;
     if((a.flags&ApplicationInfo.FLAG_SYSTEM)!=0||!FcmPolicy.valid(a.packageName))continue;
     if(i<detectedCount)detected.add(a.packageName);
     if(!labels.containsKey(a.packageName))labels.put(a.packageName,a.loadLabel(pm).toString());
    }
    for(String key:new String[]{"unstop","auro"})for(String pkg:list(key))labels.putIfAbsent(pkg,pkg);
    return labels;
   },found->{
    if(found.isEmpty()){ui.label("No visible apps",14,Main.SOFT);return;}
    Set<String> chosen=new HashSet<>(list("unstop"));chosen.addAll(list("auro"));
    List<String> items=new ArrayList<>(labels.keySet());
    items.sort(Comparator.comparingInt((String p)->chosen.contains(p)?0:detected.contains(p)?1:2)
      .thenComparing(labels::get,String.CASE_INSENSITIVE_ORDER));
    Map<View,String> rows=ui.filter();
    ui.section("Apps",true);
    for(String pkg:items){
     TextView[] value=new TextView[1];
     value[0]=ui.item(detected.contains(pkg)?"FCM":"–",labels.get(pkg),()->app(pkg,labels.get(pkg),value[0]));
     describe(pkg,value[0]);
     rows.put(Main.rowOf(value[0]),labels.get(pkg));
    }
   });
  });
 }
 private void describe(String pkg,TextView row){
  boolean wake=list("unstop").contains(pkg),auro=list("auro").contains(pkg);
  row.setText(wake&&auro?"Auto unstop · Aurogon FCM":wake?"Auto unstop":auro?"Aurogon FCM":"Not protected");
  row.setTextColor(wake||auro?Main.MINT:Main.SOFT);
 }
 private void app(String pkg,String label,TextView row){
  ui.open(label,()->{
   ui.label(pkg,13,Main.SOFT);
   if(prefs.contains(ProfileSync.MANAGED+pkg))ui.label("Uses the default profile. A change here stops the automatic checks for this app.",14,Main.SOFT);
   ui.section("Hyperfix",true);
   ui.toggle("Auto unstop","Lets push messages wake this app again after it is stopped. Works while FCM protection is on.",list("unstop").contains(pkg),on->select(pkg,"unstop",!on,row));
   ui.toggle("Aurogon FCM","Lets the push message through while HyperOS has this app frozen.",list("auro").contains(pkg),on->select(pkg,"auro",!on,row));
   ui.section("HyperOS settings",true);
   ui.label("These stay as they are even when Hyperfix is off.",14,Main.SOFT);
   ui.load(()->Bridge.execute(ui,29,"read:"+pkg),r->{
    String[] status=r.split("[|]",-1);
    if(status.length!=3||!status[0].equals("OK")){ui.label(r,14,Main.WARN);return;}
    setting(pkg,"Autostart","Lets the app start in the background.","auto",status[1],"allow",status[1].equals("unknown"),row);
    setting(pkg,"No battery restrictions","Takes the app out of battery optimisation. May use more battery.","power",status[2],"exempt",status[2].equals("unknown")||status[2].equals("system"),row);
   });
  });
 }
 private void setting(String pkg,String title,String info,String key,String value,String on,boolean fixed,TextView row){
  Switch sw=ui.toggle(title,fixed?"Managed by the system.":info,value.equals(on)||value.equals("system"),
   now->change(pkg,row,()->Bridge.execute(ui,29,key+(now?"On":"Off")+":"+pkg)));
  sw.setEnabled(!fixed);
 }
 private void change(String pkg,TextView row,java.util.concurrent.Callable<String> change){
  if(PausePanel.guard(ui)){ui.redraw();return;}
  if(busy){ui.toast("Finishing the previous change…");ui.redraw();return;}
  work(()->{
   String result=change.call();
   if(result.equals("OK")||result.startsWith("OK|"))ProfileSync.manual(prefs,pkg);
   return result;
  },r->{
   describe(pkg,row);
   if(r.equals("OK")||r.startsWith("OK|"))return;
   ui.toast(r);ui.redraw();
  });
 }
 private void select(String pkg,String key,boolean remove,TextView row){
  change(pkg,row,()->{
   List<String> next=list(key);
   if(remove)next.remove(pkg);else if(!next.contains(pkg))next.add(pkg);
   if(next.size()>50)return "Select up to 50 apps per option.";
   String csv=String.join(",",next);
   if(key.equals("auro")){
    String r=Bridge.execute(ui,28,"rules:"+csv);
    if(!r.equals("OK"))return r;
   }
   prefs.edit().putString(key,csv).apply();
   if(key.equals("unstop")&&Bridge.peek(ui,15,"0|").startsWith("1|"))Bridge.sendUnstop(ui);
   return "OK";
  });
 }
}
