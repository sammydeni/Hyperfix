package app.hyperfix.android;

import android.content.*;
import android.content.pm.*;
import android.os.Build;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import static app.hyperfix.android.ProfileRules.*;

// One queue shared with manual edits. No polling, wake lock or additional service.
final class ProfileSync {
 static final String FLAGS="profileFlags",MASK="profileMask",SINCE="profileSince",LAST="profileResult",
   MANAGED="profileManaged.",MANUAL="profileManual.";
 static final ExecutorService queue=Executors.newSingleThreadExecutor(r->new Thread(r,"Hyperfix-profiles"));
 private static final AtomicBoolean pending=new AtomicBoolean();
 static boolean enabled(Context a){return Bridge.prefs(a).getInt(FLAGS,0)!=0;}
 static void listen(Context a){
  IntentFilter f=new IntentFilter(Intent.ACTION_PACKAGE_ADDED);
  f.addDataScheme("package");
  BroadcastReceiver receiver=new BroadcastReceiver(){
   @Override public void onReceive(Context c,Intent i){schedule(a);}
  };
  if(Build.VERSION.SDK_INT>=33)a.registerReceiver(receiver,f,Context.RECEIVER_NOT_EXPORTED);
  else a.registerReceiver(receiver,f);
 }
 static List<Candidate> apps(Context c){return apps(c,true);}
 private static List<Candidate> apps(Context c,boolean labels){
  PackageManager pm=c.getPackageManager();
  List<ResolveInfo> entries=new ArrayList<>(pm.queryBroadcastReceivers(new Intent(FcmPolicy.RECEIVE),0));
  entries.addAll(pm.queryIntentServices(new Intent(FcmPolicy.MESSAGE),0));
  Map<String,Candidate> found=new LinkedHashMap<>();
  for(ResolveInfo r:entries){
   ApplicationInfo info=r.serviceInfo!=null?r.serviceInfo.applicationInfo:r.activityInfo.applicationInfo;
   String pkg=info.packageName;
   if((info.flags&ApplicationInfo.FLAG_SYSTEM)!=0||!info.enabled||!FcmPolicy.valid(pkg)||found.containsKey(pkg))continue;
   try{
    PackageInfo p=pm.getPackageInfo(pkg,0);
    found.put(pkg,new Candidate(pkg,labels?info.loadLabel(pm).toString():pkg,p.firstInstallTime,p.lastUpdateTime));
   }catch(PackageManager.NameNotFoundException ignored){}
  }
  List<Candidate> result=new ArrayList<>(found.values());
  if(labels)result.sort(Comparator.comparing(a->a.label,String.CASE_INSENSITIVE_ORDER));
  return result;
 }
 static void manual(SharedPreferences p,String pkg){
  p.edit().putBoolean(MANUAL+pkg,true).remove(MANAGED+pkg).apply();
 }
 static void schedule(Context c){
  Context a=c.getApplicationContext();
  if(!enabled(a)||PausePanel.paused(a)||!pending.compareAndSet(false,true))return;
  queue.execute(()->{
   pending.set(false);
   SharedPreferences p=Bridge.prefs(a);
   try{
    if(!Bridge.ready()||PausePanel.paused(a)||!enabled(a))return;
    Map<String,Integer> plan=new LinkedHashMap<>();
    int flags=p.getInt(FLAGS,0);
    // Without discovery, skip the package search until an assigned profile needs checking.
    if((flags&NEW)==0){
     boolean needed=false;
     for(Map.Entry<String,?> entry:p.getAll().entrySet()){
      if(!entry.getKey().startsWith(MANAGED)||!(entry.getValue() instanceof String))continue;
      if((flags&UPDATE)!=0||!entry.getValue().toString().endsWith("|"+Build.FINGERPRINT)){needed=true;break;}
     }
     if(!needed)return;
    }
    List<Candidate> inventory=apps(a,false);
    for(Candidate app:inventory){
     int mask=due(app,p.getString(MANAGED+app.pkg,null),p.getInt(FLAGS,0),p.getLong(SINCE,0),
       p.getInt(MASK,0),Build.FINGERPRINT,p.getBoolean(MANUAL+app.pkg,false));
     if(mask!=0)plan.put(app.pkg,mask);
    }
    if(!plan.isEmpty())apply(a,plan,inventory);
   }catch(Exception e){report(p,"Check failed · open profiles to retry");}
  });
 }
 static String report(SharedPreferences p,String text){
  p.edit().putString(LAST,new java.text.SimpleDateFormat("dd MMM HH:mm",Locale.UK).format(new Date())+" · "+text).apply();
  return text;
 }
 static String apply(Context c,Map<String,Integer> plan,List<Candidate> inventory)throws Exception{
  SharedPreferences p=Bridge.prefs(c);
  if(PausePanel.paused(c)||!Bridge.ready())return report(p,"Resume Hyperfix and check Shizuku");
  List<String> wake=FcmGuard.packages(p.getString("unstop","")),auro=FcmGuard.packages(p.getString("auro",""));
  List<Candidate> selected=new ArrayList<>();
  boolean verifyAuro=false,verifyWake=false;
  for(Candidate app:inventory){
   Integer mask=plan.get(app.pkg);
   if(mask==null||mask<=0||mask>ALL)continue;
   if((mask&WAKE)!=0){verifyWake=true;if(!wake.contains(app.pkg))wake.add(app.pkg);}
   if((mask&AURO)!=0){verifyAuro=true;if(!auro.contains(app.pkg))auro.add(app.pkg);}
   selected.add(app);
  }
  if(selected.size()!=plan.size()||selected.isEmpty())return report(p,"App list changed · review selection");
  if(wake.size()>50||auro.size()>50)
   return report(p,"No changes · limit of 50 apps per protection");
  synchronized(PauseControl.LOCK){
  if(PausePanel.paused(c))return report(p,"Paused · retry after resuming");
  if(verifyAuro){
   String csv=String.join(",",auro);
   if(!"OK".equals(Bridge.execute(c,28,"rules:"+csv)))return report(p,"Aurogon rule could not be verified");
   p.edit().putString("auro",csv).apply();
  }
  if(verifyWake){
   p.edit().putString("unstop",String.join(",",wake)).apply();
   if(p.getBoolean("wantFcm",false)&&!Bridge.sendUnstop(c).startsWith("1|"))
    return report(p,"Saved · check FCM protection and retry");
  }
  }
  int ok=0;
  List<String> errors=new ArrayList<>();
  for(Candidate app:selected){
   synchronized(PauseControl.LOCK){
   if(PausePanel.paused(c))break;
   int mask=plan.get(app.pkg);
   try{
    if(system(app.pkg,mask,op->Bridge.execute(c,29,op))){
     p.edit().putString(MANAGED+app.pkg,app.stamp(mask,Build.FINGERPRINT)).remove(MANUAL+app.pkg).apply();
     ok++;
     continue;
    }
   }catch(Exception ignored){}
   if(errors.size()<3)errors.add(app.label);
   }
  }
  return report(p,ok+" of "+selected.size()+" applied"+(ok==selected.size()?"":" · check "+(errors.isEmpty()?"pause":String.join(", ",errors))+". Some changes may persist.")+
   (verifyWake&&!p.getBoolean("wantFcm",false)?" · enable FCM protection for Auto unstop":""));
 }
}
