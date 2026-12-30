package app.hyperfix.android;

import android.content.SharedPreferences;
import android.view.View;
import java.util.*;
import static app.hyperfix.android.ProfileRules.*;
import static app.hyperfix.android.ProfileSync.*;

// Page with the default FCM profile: what it grants, when it is applied and which apps use it.
final class ProfilePanel {
 private final Main ui;
 private final SharedPreferences p;
 private final PushPanel parent;
 private static final String[] EVENTS={"New FCM apps","After app updates","After HyperOS updates"};
 private static final String[] EVENT_INFO={"Applies the profile to apps installed from now on.","Checks assigned apps again after they update.","Checks assigned apps again after a system update."};
 private static final String[] INFO={"Lets push messages wake the app again after it is stopped, also when you stopped it yourself.",
   "Lets the push message through while HyperOS has the app frozen.","Lets the app start in the background.","Takes the app out of battery optimisation. May use more battery."};
 ProfilePanel(Main ui,PushPanel parent){this.ui=ui;this.parent=parent;p=Bridge.prefs(ui);}
 private int mask(){return p.getInt(MASK,AURO);}
 private int flags(){return p.getInt(FLAGS,0);}
 String summary(){
  int n=0,f=flags();
  for(String key:p.getAll().keySet())if(key.startsWith(MANAGED))n++;
  return n+(n==1?" app":" apps")+" · automation "+(f==0?"off":"on");
 }
 void open(){ui.open("Default profile",this::build);}
 private void build(){
  ui.label("A set of protections for the apps you pick below. It only turns protections on: to undo one, use Protected apps.",14,Main.SOFT);
  ui.section("Protections",true);
  for(int i=0;i<4;i++){
   int bit=1<<i;
   ui.toggle(LABELS[i],INFO[i],(mask()&bit)!=0,on->{
    int next=on?mask()|bit:mask()&~bit;
    if(next==0){ui.toast("Keep at least one protection");ui.redraw();return;}
    p.edit().putInt(MASK,next).apply();
   });
  }
  ui.section("Apply automatically",true);
  for(int i=0;i<3;i++){
   int bit=1<<i;
   ui.toggle(EVENTS[i],EVENT_INFO[i],(flags()&bit)!=0,on->{
    int next=on?flags()|bit:flags()&~bit;
    SharedPreferences.Editor e=p.edit().putInt(FLAGS,next);
    if(bit==NEW){if(on)e.putLong(SINCE,System.currentTimeMillis());else e.remove(SINCE);}
    e.apply();Watch.sync(ui);schedule(ui);
   });
  }
  ui.section("Apps",true);
  String last=p.getString(LAST,"");
  if(!last.isEmpty())ui.label("Last check: "+last,13,Main.SOFT);
  ui.button("Apply the profile to assigned apps again",()->{
   if(PausePanel.guard(ui))return;
   ui.toast("Checking apps…");
   parent.work(()->{
    List<Candidate> apps=apps(ui);
    Map<String,Integer> plan=new LinkedHashMap<>();
    for(Candidate a:apps)if(assigned(a)!=0)plan.put(a.pkg,mask());
    return plan.isEmpty()?"No app uses the profile yet":apply(ui,plan,apps);
   },r->{ui.toast(r);ui.redraw();});
  });
  ui.load(()->apps(ui),apps->{
   if(apps.isEmpty()){ui.label("No apps with push messages found",14,Main.SOFT);return;}
   Map<View,String> rows=ui.filter();
   apps.sort(Comparator.comparingInt(a->assigned(a)!=0?0:1));
   for(Candidate a:apps){
    int m=assigned(a);
    rows.put(ui.toggle(a.label,m!=0&&m!=mask()?describe(m):null,m!=0,on->assign(a,on)),a.label);
   }
  });
 }
 private void assign(Candidate a,boolean on){
  if(!on){manual(p,a.pkg);ui.toast(a.label+" keeps its settings, without automatic checks");return;}
  if(PausePanel.guard(ui)){ui.redraw();return;}
  int m=mask();
  if(((m&WAKE)!=0&&!fits(FcmGuard.packages(p.getString("unstop","")),Collections.singleton(a.pkg)))||
     ((m&AURO)!=0&&!fits(FcmGuard.packages(p.getString("auro","")),Collections.singleton(a.pkg)))){
   ui.toast("50 apps per protection at most");ui.redraw();return;
  }
  parent.work(()->apply(ui,Collections.singletonMap(a.pkg,m),apps(ui)),r->{
   ui.toast(a.label+" · "+r);
   if(assigned(a)==0)ui.redraw();
  });
 }
 private int assigned(Candidate a){
  String[] parts=p.getString(MANAGED+a.pkg,"").split("[|]",4);
  if(parts.length!=4||!parts[1].equals(""+a.installed))return 0;
  try{int mask=Integer.parseInt(parts[0]);return mask>0&&mask<=ALL?mask:0;}catch(Exception e){return 0;}
 }
}
