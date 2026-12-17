package app.hyperfix.android;

import android.app.AlertDialog;
import android.content.*;
import android.content.pm.*;
import android.widget.*;
import java.util.*;
import java.util.function.Consumer;

// Main-profile app selection. Intent visibility avoids unrestricted package enumeration.
final class PushPanel {
 private final Main ui;
 private final SharedPreferences prefs;
 private final TextView summary;
 private final Button night;
 private boolean busy;
 PushPanel(Main activity){
  ui=activity;
  prefs=Bridge.prefs(ui);
  summary=ui.label("",14,Main.SOFT);
  ui.button("Manage apps",this::chooser);
  night=ui.button("",this::nightDialog);
  refresh();
 }
 private List<String> list(String key){return FcmGuard.packages(prefs.getString(key,""));}
 private boolean nightOn(){return !"off".equals(prefs.getString("nightMode","off"));}
 private void refresh(){
  summary.setText("Auto unstop · "+list("unstop").size()+"    Aurogon · "+list("auro").size());
  night.setText("Nighttime protection  ·  "+(nightOn()?"On":"Off"));
 }
 private void work(java.util.concurrent.Callable<String> task,Consumer<String> done){
  if(busy){ui.toast("Finishing the previous change…");return;}
  busy=true;
  new Thread(()->{
   String v;
   try{v=task.call();}catch(Exception e){v="Could not verify this change. Check Shizuku and ROM support.";}
   final String result=v;
   ui.runOnUiThread(()->{
    busy=false;
    if(!ui.isDestroyed()&&!ui.isFinishing()){refresh();done.accept(result);}
   });
  },"Hyperfix-push-settings").start();
 }
 private void nightDialog(){
  boolean on=nightOn();
  new AlertDialog.Builder(ui).setTitle("Nighttime protection")
   .setMessage(on?"Stop repairing the HyperOS exemption. A pre-existing entry is kept.":
   "Experimental on HyperOS 4. Protects Google Play services from freezing, including during the day. May increase battery use. Deep Doze stays enabled. Notifications still need a network. Turn this off to remove the added entry.")
   .setNegativeButton("Cancel",null).setPositiveButton(on?"Turn off":"Enable",(d,w)->work(()->{
    String req=on?("added".equals(prefs.getString("nightMode","off"))?"night-remove":"night-keep"):"night-on";
    String result=Bridge.execute(ui,28,req);
    if(on?!result.equals("OK"):!result.equals("added")&&!result.equals("keep"))return result;
    prefs.edit().putString("nightMode",on?"off":result).apply();
    return on?"Nighttime protection off":"Exemption verified";
   },ui::toast)).show();
 }
 private void chooser(){
  Map<String,String> labels=new HashMap<>();
  Set<String> detected=new HashSet<>();
  work(()->{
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
   return "OK";
  },result->{
   if(!result.equals("OK")||labels.isEmpty()){ui.toast(labels.isEmpty()?"No visible apps":result);return;}
   Set<String> chosen=new HashSet<>(list("unstop"));chosen.addAll(list("auro"));
   List<String> items=new ArrayList<>(labels.keySet());
   items.sort(Comparator.comparingInt((String p)->chosen.contains(p)?0:detected.contains(p)?1:2)
     .thenComparing(labels::get,String.CASE_INSENSITIVE_ORDER));
   String[] names=new String[items.size()];
   for(int i=0;i<items.size();i++){
    String p=items.get(i);
    names[i]=(chosen.contains(p)?"✓  ":"")+labels.get(p)+(detected.contains(p)?"  ·  FCM":"");
   }
   new AlertDialog.Builder(ui).setTitle("Apps  ·  "+detected.size()+" FCM detected")
    .setItems(names,(d,i)->app(items.get(i))).setNegativeButton("Close",null).show();
  });
 }
 private void app(String pkg){
  work(()->Bridge.execute(ui,29,"read:"+pkg),r->{
   String[] status=r.split("[|]",-1);
   boolean ok=status.length==3&&status[0].equals("OK");
   String auto=ok?status[1]:"unknown",power=ok?status[2]:"unknown";
   boolean wake=list("unstop").contains(pkg),auro=list("auro").contains(pkg);
   String autoLabel=auto.equals("allow")?"Allowed":auto.equals("ignore")?"Blocked":auto;
   String powerLabel=power.equals("optimised")?"Optimised":power.equals("exempt")?"Exempt":power;
   String[] options={"Auto unstop  ·  "+(wake?"On":"Off"),"Aurogon FCM  ·  "+(auro?"On":"Off"),
    "HyperOS Autostart  ·  "+autoLabel,"Battery  ·  "+powerLabel};
   new AlertDialog.Builder(ui).setTitle(ui.appName(pkg)).setItems(options,(dialog,i)->{
    if(i==0)select(pkg,"unstop",wake,"Auto unstop","Allow push delivery again after this app is stopped. Requires FCM protection.");
    if(i==1)select(pkg,"auro",auro,"Aurogon FCM","Allow the FCM broadcast while the app is frozen. This shared HyperOS rule remains until you remove it.");
    if(i==2||i==3){
     if(!ok){ui.toast(r);return;}
     boolean start=i==2;
     if((start?auto:power).equals("unknown")||(!start&&power.equals("system"))){ui.toast("Managed by the system or unavailable.");return;}
     boolean enabled=start?auto.equals("allow"):power.equals("exempt");
     String verb=start?(enabled?"Block autostart":"Allow autostart"):(enabled?"Restore optimisation":"Exempt from optimisation");
     String op=(start?"auto":"power")+(enabled?"Off":"On");
     confirm(pkg,verb,"Changes the system setting for this app. It stays in effect even if monitoring stops.",()->Bridge.execute(ui,29,op+":"+pkg));
    }
   }).setNeutralButton("All apps",(d,w)->chooser()).setNegativeButton("Close",null).show();
  });
 }
 private void confirm(String pkg,String title,String detail,java.util.concurrent.Callable<String> change){
  new AlertDialog.Builder(ui).setTitle(title+"?").setMessage(pkg+"\n\n"+detail)
   .setNegativeButton("Cancel",null).setPositiveButton("Apply",(d,w)->work(change,r->{
    if(r.equals("OK")||r.startsWith("OK|"))app(pkg);else ui.toast(r);
   })).show();
 }
 private void select(String pkg,String key,boolean remove,String title,String detail){
  confirm(pkg,(remove?"Disable ":"Enable ")+title,remove?"Remove this app from the selected protection.":detail,()->{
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
