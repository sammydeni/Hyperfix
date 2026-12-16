package app.hyperfix.android;

import java.util.*;
import java.util.regex.*;

// Pending alarms read from "dumpsys alarm", to compare them before and after blocking the theme
// check: every alarm is listed with its package, tag and time left. Plain Java, used by the tests.
final class AlarmList {
 static final String DRM="CHECK_TIME_UP";
 // An alarm due this soon may simply have fired between the two readings.
 static final long SOON_MS=90000;
 static final class Entry {
  final String pkg,tag;final long in;
  Entry(String pkg,String tag,long in){this.pkg=pkg;this.tag=tag;this.in=in;}
  String key(){return pkg+"\u0000"+tag;}
 }
 final List<Entry> pending=new ArrayList<>();
 // Lines of "Next alarm clock information" (alarm clocks set by apps, such as Clock).
 final Set<String> clocks=new TreeSet<>();
 private static final Pattern HEAD=Pattern.compile("^ {4}\\S+ #\\d+: Alarm\\{.* (\\S+)\\}\\s*$");
 private static final Pattern PART=Pattern.compile("(\\d+)(ms|d|h|m|s)");

 static AlarmList parse(String dump){
  AlarmList a=new AlarmList();
  int mode=0;// 1 alarm clocks, 2 pending alarms
  String pkg=null,tag=null;long in=Long.MAX_VALUE;
  for(String l:dump.split("\n")){
   boolean header=!l.startsWith("    ");
   if(header || HEAD.matcher(l).matches()){
    if(pkg!=null && tag!=null)a.pending.add(new Entry(pkg,tag,in));
    pkg=null;tag=null;in=Long.MAX_VALUE;
   }
   if(header){
    String t=l.trim();
    if(t.isEmpty() && mode==1)continue;
    mode=t.startsWith("Next alarm clock information")?1:t.matches("\\d+ pending alarms:.*")?2:0;
    continue;
   }
   // Without the time left, which changes between two readings.
   if(mode==1){a.clocks.add(l.trim().replaceAll("[+-]\\d[0-9dhms]*",""));continue;}
   if(mode!=2)continue;
   Matcher m=HEAD.matcher(l);
   if(m.matches()){pkg=m.group(1);continue;}
   String t=l.trim();
   if(pkg==null)continue;
   if(t.startsWith("tag="))tag=t.substring(4).trim();
   else if(t.startsWith("whenElapsed="))in=duration(t.substring(12).split(" ")[0]);
  }
  if(pkg!=null && tag!=null)a.pending.add(new Entry(pkg,tag,in));
  return a;
 }
 // "+3h2m1s5ms" / "-34s974ms" → milliseconds; "--" or unreadable → never.
 static long duration(String s){
  if(s.isEmpty() || s.startsWith("--"))return Long.MAX_VALUE;
  long sign=s.startsWith("-")?-1:1,ms=0;boolean any=false;
  Matcher m=PART.matcher(s);
  while(m.find()){
   any=true;long v=Long.parseLong(m.group(1));
   switch(m.group(2)){case "d":v*=86400000L;break;case "h":v*=3600000L;break;case "m":v*=60000L;break;case "s":v*=1000L;break;default:break;}
   ms+=v;
  }
  return any?sign*ms:Long.MAX_VALUE;
 }
 Entry find(String needle){
  for(Entry e:pending)if(e.tag.contains(needle))return e;
  return null;
 }
 int count(boolean system){
  int n=0;
  for(Entry e:pending)if(system==e.pkg.equals("android"))n++;
  return n;
 }
 // Alarms present before and gone after, apart from the theme check and those due within
 // SOON_MS: system ones (package "android") or those of other apps.
 static List<String> lost(AlarmList before,AlarmList after,boolean system){
  Map<String,Integer> left=new HashMap<>();
  for(Entry e:after.pending)left.merge(e.key(),1,Integer::sum);
  List<String> out=new ArrayList<>();
  for(Entry e:before.pending){
   Integer n=left.get(e.key());
   if(n!=null && n>0){left.put(e.key(),n-1);continue;}
   if(e.tag.contains(DRM) || e.in<SOON_MS || system!=e.pkg.equals("android"))continue;
   String name=e.tag.replaceFirst("^[*][a-z]*alarm[*]:","");
   out.add(system?name:name+" ("+e.pkg+")");
  }
  return out;
 }
}
