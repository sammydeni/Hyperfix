package app.hyperfix.android;

import android.content.Intent;
import android.content.pm.*;
import android.view.View;
import java.util.*;

// Page with the apps that turn everything off while they are open (see AutoStop).
final class AutoPanel {
 private AutoPanel(){}
 static String summary(Main ui){
  Set<String> apps=AutoStop.apps(ui);
  if(apps.isEmpty())return "No app chosen";
  if(apps.size()>2)return apps.size()+" apps";
  List<String> names=new ArrayList<>();
  for(String pkg:apps)names.add(AutoStop.label(ui,pkg));
  return String.join(", ",names);
 }
 static void open(Main ui){
  ui.open("Turn off for an app",()->{
   ui.label("Opening a chosen app turns off Hyperfix, Shizuku+ and debugging. After you leave it, what was on comes back without asking: in about 20 seconds, or up to a minute without Wi-Fi.",14,Main.SOFT);
   ui.label("Developer options and Accessibility stay on. Hyperfix only sees which app is in front, and saves nothing about the others.",14,Main.SOFT);
   if(!Keeper.enabled(ui))ui.button("Turn on Hyperfix in Accessibility",ui::manageKeeper);
   if(!PlusControl.supported(ui))ui.label("Needs Shizuku+ with its automation plugin.",14,Main.WARN);
   else ui.label("In Shizuku+, keep Allow automation apps and TCP mode on.",14,Main.SOFT);
   ui.load(()->{
    PackageManager pm=ui.getPackageManager();
    Map<String,String> names=new HashMap<>();
    for(ResolveInfo r:pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0)){
     String pkg=r.activityInfo.packageName;
     if(!pkg.equals(ui.getPackageName())&&!pkg.equals(PlusControl.MANAGER))names.putIfAbsent(pkg,AutoStop.label(ui,pkg));
    }
    // An app removed from the phone can still be switched off here.
    for(String pkg:AutoStop.apps(ui))names.putIfAbsent(pkg,pkg);
    return names;
   },names->{
    Set<String> chosen=AutoStop.apps(ui);
    List<String> list=new ArrayList<>(names.keySet());
    java.text.Collator order=java.text.Collator.getInstance();
    list.sort((x,y)->chosen.contains(x)!=chosen.contains(y)?(chosen.contains(x)?-1:1):order.compare(names.get(x),names.get(y)));
    Map<View,String> rows=ui.filter();
    ui.section("Apps",true);
    for(String pkg:list)rows.put(ui.toggle(names.get(pkg),null,chosen.contains(pkg),on->{
     Set<String> now=AutoStop.apps(ui);
     if(on)now.add(pkg);else now.remove(pkg);
     AutoStop.save(ui,now);
    }),names.get(pkg));
   });
  });
 }
}
