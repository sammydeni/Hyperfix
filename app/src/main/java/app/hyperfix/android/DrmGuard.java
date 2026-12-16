package app.hyperfix.android;

import android.content.Context;
import android.content.SharedPreferences;
import java.text.SimpleDateFormat;
import java.util.*;

// Blocks HyperOS's theme check (miui.intent.action.CHECK_TIME_UP, every 8 hours, first one 30
// minutes after boot), which removes edited theme files. Force-stopping the system package
// "android" makes Android drop the PendingIntent alarms created under that package, among them
// this check, until the next reboot (method found in HyperTheme). Alarms of other apps (Clock,
// Calendar…) belong to their own packages and are not touched; in-process system alarms
// (listeners) stay. To make side effects visible, the worker compares the pending alarms before
// and after, and Hyperfix shows what disappeared. Undo: switch off and restart the phone.
final class DrmGuard {
 private static long last;

 // Worker side (op 26). "check": "absent" or "scheduled\n<ms left>". "block": "absent" when
 // nothing is to be done, else "blocked\n<system alarms lost>\n<other apps' alarms lost>\n<0|1
 // alarm clocks changed>\n<system alarms before>/<after>", or "failed\n<reason>".
 static synchronized String run(String arg)throws Exception{
  AlarmList before=AlarmList.parse(Report.read("/system/bin/dumpsys","alarm"));
  AlarmList.Entry drm=before.find(AlarmList.DRM);
  if(drm==null)return before.pending.isEmpty()?"failed\nCannot read the alarm list.":"absent";
  if(!"block".equals(arg))return "scheduled\n"+drm.in;
  long now=System.nanoTime();
  if(last!=0 && now-last<60_000_000_000L)return "failed\nTried less than a minute ago.";
  last=now;
  String out=Report.read("/system/bin/am","force-stop","android").trim();
  Thread.sleep(1500);
  AlarmList after=AlarmList.parse(Report.read("/system/bin/dumpsys","alarm"));
  if(after.find(AlarmList.DRM)!=null)return "failed\n"+(out.isEmpty()?"The check is still scheduled.":out);
  List<String> sys=AlarmList.lost(before,after,true),other=AlarmList.lost(before,after,false);
  boolean clocks=!before.clocks.equals(after.clocks);
  // Apps and services often cancel and set an alarm again (many do it right after boot):
  // count as lost only what is still missing a few seconds later.
  if(!sys.isEmpty() || !other.isEmpty() || clocks){
   Thread.sleep(5000);
   AlarmList later=AlarmList.parse(Report.read("/system/bin/dumpsys","alarm"));
   sys.retainAll(AlarmList.lost(before,later,true));
   other.retainAll(AlarmList.lost(before,later,false));
   clocks=clocks && !before.clocks.equals(later.clocks);
  }
  return "blocked\n"+String.join(", ",sys)+"\n"+String.join(", ",other)
    +"\n"+(clocks?"1":"0")+"\n"+before.count(true)+"/"+after.count(true);
 }

 static boolean wanted(Context c){return Bridge.prefs(c).getBoolean("blockDrm",false);}

 // App side: called by Resume (Shizuku start, worker restart, periodic check) and when switched
 // on. Returns a line for the resume log, or null when nothing was done.
 static String apply(Context c)throws Exception{
  String r=Bridge.execute(c,26,"block");
  String[] l=(r==null?"":r).split("\n",-1);
  String when=new SimpleDateFormat("dd/MM HH:mm",Locale.UK).format(new Date());
  SharedPreferences.Editor e=Bridge.prefs(c).edit();
  if(l[0].equals("absent")){e.putString("drmState","absent").putString("drmSeen",when).apply();return null;}
  if(l[0].equals("blocked") && l.length>=5){
   e.putString("drmState","blocked").putString("drmLast",when).putString("drmSeen",when)
    .putString("drmLost",l[1]).putString("drmOther",l[2]).putBoolean("drmClock",l[3].equals("1")).putString("drmCount",l[4]);
   // Keep every system alarm ever lost, to judge the side effects over time.
   Set<String> all=new TreeSet<>(Arrays.asList(Bridge.prefs(c).getString("drmLostAll","").split(", ")));
   all.addAll(Arrays.asList(l[1].split(", ")));all.remove("");
   e.putString("drmLostAll",String.join(", ",all)).apply();
   return "theme check blocked";
  }
  String why=l[0].equals("failed") && l.length>1?l[1]:r;
  e.putString("drmState","failed · "+why).putString("drmSeen",when).apply();
  return "theme check not blocked · "+why;
 }

 static List<String> split(String v){
  List<String> out=new ArrayList<>();
  for(String x:v.split(", "))if(!x.isEmpty())out.add(x);
  return out;
 }
 // State of the block for the Theme card ("" when off).
 static String state(Context c){
  SharedPreferences p=Bridge.prefs(c);
  String st=p.getString("drmState",null),lastBlock=p.getString("drmLast",null);
  if(!wanted(c))return "";
  if(st==null)return "waiting for Shizuku";
  if(st.equals("blocked")||(st.equals("absent") && lastBlock!=null))return "blocked "+lastBlock;
  if(st.equals("absent"))return "not scheduled now";
  return st;
 }
 // Count of system alarms dropped at the last block, or -1 before the first block.
 static int dropped(Context c){
  SharedPreferences p=Bridge.prefs(c);
  return p.getString("drmLast",null)==null?-1:split(p.getString("drmLost","")).size();
 }
 static boolean warning(Context c){
  SharedPreferences p=Bridge.prefs(c);
  // 1.31 compared only once, right after boot, and took alarms set again a moment later for
  // lost ones (checked by hand on 16/12: Calendar alarms present, no alarm clock set).
  if(!p.getBoolean("drmRecheck",false)){p.edit().putBoolean("drmRecheck",true).remove("drmOther").remove("drmClock").apply();return false;}
  return !p.getString("drmOther","").isEmpty() || p.getBoolean("drmClock",false);
 }
 // "com.android.server.action.NETWORK_STATS_POLL" → "NETWORK_STATS_POLL"; app alarms keep their app.
 static String shortName(String tag){
  int app=tag.lastIndexOf(" (");
  String name=app>0?tag.substring(0,app):tag;
  if(name.matches("[A-Za-z0-9_$]+(\\.[A-Za-z0-9_$]+)+"))name=name.substring(name.lastIndexOf('.')+1);
  return app>0?name+tag.substring(app):name;
 }
 // Full report, for the side-effects dialog.
 static String details(Context c){
  SharedPreferences p=Bridge.prefs(c);
  StringBuilder s=new StringBuilder();
  String last=p.getString("drmLast",null);
  if(last==null)return "No block so far.";
  s.append("Last block: ").append(last).append(" (system alarms ").append(p.getString("drmCount","?").replace("/"," → ")).append(")\n\n");
  List<String> lost=split(p.getString("drmLost","")),other=split(p.getString("drmOther",""));
  s.append("Your alarms and app reminders: ").append(other.isEmpty() && !p.getBoolean("drmClock",false)?"untouched.":"check them, changes seen.").append('\n');
  for(String o:other)s.append("  • ").append(shortName(o)).append('\n');
  if(p.getBoolean("drmClock",false))s.append("  • the list of alarm clocks changed\n");
  s.append("\nSystem alarms dropped until the next reboot: ").append(lost.isEmpty()?"none.":lost.size()).append('\n');
  for(String l:lost)s.append("  • ").append(shortName(l)).append('\n');
  List<String> all=split(p.getString("drmLostAll",""));
  all.removeAll(lost);
  if(!all.isEmpty()){
   s.append("\nDropped at earlier blocks:\n");
   for(String l:all)s.append("  • ").append(shortName(l)).append('\n');
  }
  return s.toString().trim();
 }
}
