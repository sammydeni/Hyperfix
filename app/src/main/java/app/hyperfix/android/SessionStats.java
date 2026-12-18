package app.hyperfix.android;

import java.util.*;
import java.util.regex.*;
import java.text.SimpleDateFormat;

// Compact endpoint samples. Only owner-profile UID estimates cross Binder, never raw dumps.
final class SessionStats {
 private static final String NUM="([0-9]+(?:[.][0-9]+)?(?:[Ee][+-]?[0-9]+)?)";
 private static final Pattern UID=Pattern.compile("^UID (u0a[0-9]+|[0-9]+):\\s*"+NUM+"(?:\\s|$)",Pattern.CASE_INSENSITIVE);
 private static final Pattern PART=Pattern.compile("\\b(fg|bg|fgs):\\s*"+NUM+"(?: \\(([^)]+)\\))?");
 private static final Pattern UNIT=Pattern.compile("\\G\\s*(\\d+)(ms|[dhms])");
 private static final String[] METRICS={"Discharge","Screen on discharge","Screen off discharge","Device deep doze discharge",
  "Time on battery screen doze","Device full idling","Total partial wakelock time","Time on battery screen off"};
 static long duration(String s){
  Matcher m=UNIT.matcher(s);
  long time=0;boolean found=false;
  while(m.find()){
   found=true;time+=Long.parseLong(m.group(1))*switch(m.group(2)){
    case "d"->86400000L;case "h"->3600000L;case "m"->60000L;case "s"->1000L;default->1L;};
  }
  return found?time:-1;
 }
 static String capture(String base,String battery,String stats,String packages,long wall){
  StringBuilder out=new StringBuilder(base).append("\nwhen=").append(wall);
  Matcher temp=Pattern.compile("(?m)^\\s*temperature: (-?\\d+)").matcher(battery);
  if(temp.find())out.append("\ntemp=").append(temp.group(1));
  Matcher charge=Pattern.compile("(?im)^\\s*Charge counter: (\\d+)").matcher(battery);
  if(charge.find()&&Long.parseLong(charge.group(1))>0)out.append("\ncharge=").append(charge.group(1));
  Map<String,String> names=new HashMap<>();
  Matcher pk=Pattern.compile("package:([\\w.]+)\\s+uid:(\\d+)").matcher(packages);
  while(pk.find())names.merge(pk.group(2),pk.group(1),(x,y)->"shared");
  boolean energy=false;
  Set<String> seen=new HashSet<>();
  for(String raw:stats.split("\n")){
   String line=raw.trim();
   if(line.startsWith("Amount discharged while screen on:")||line.startsWith("Amount discharged while screen off:")){
    String val=line.substring(line.indexOf(':')+1).trim();
    if(val.matches("[0-9]+"))out.append(line.contains("screen on:")?"\nonPts=":"\noffPts=").append(val);
   }
   if(line.startsWith("Estimated power use")){energy=true;continue;}
   if(line.startsWith("Per-app mobile ms per packet"))break;
   if(!energy){
    int colon=line.indexOf(':');if(colon<1)continue;
    String key=line.substring(0,colon),v=line.substring(colon+1).trim();
    if(key.equals("Screen on")){
     Matcher count=Pattern.compile("\\) (\\d+)x").matcher(v);
     if(count.find())out.append("\nwakes=").append(count.group(1));
    }
    for(int i=0;i<METRICS.length;i++)if(key.equals(METRICS[i])&&seen.add(key)){
     if(i==7){int comma=v.indexOf(',');if(comma<0)break;v=v.substring(comma+1);}
     if(i<4){
      if(v.matches(NUM+" mAh.*"))out.append("\nm").append(i).append('=').append(v.split(" ")[0]);
     }else if(duration(v)>=0)out.append("\nm").append(i).append('=').append(duration(v));
    }
    continue;
   }
   Matcher u=UID.matcher(line);if(!u.find()||line.contains("packets over"))continue;
   String id=Report.uid(u.group(1)),pkg=names.get(id);
   if(pkg==null||!id.matches("1[0-9]{4}")||!seen.add(id)||pkg.length()>255)continue;
   if(out.length()>130000){out.append("\nlimited=1");break;}
   String p="app:"+id+":"+pkg;
   out.append('\n').append(p).append('=').append(u.group(2));
   Matcher part=PART.matcher(line);
   while(part.find()){
    out.append("\n").append(part.group(1)).append(id).append('=').append(part.group(2));
    if(part.group(3)!=null)out.append("\nt").append(part.group(1)).append(id).append('=').append(duration(part.group(3)));
   }
  }
  return out.toString();
 }
 private final Map<String,Double> a=new HashMap<>(),b=new HashMap<>();
 private static void parse(String s,Map<String,Double> fields){
  for(String line:s.split("\n")){
   int i=line.indexOf('=');
   if(i>0)try{fields.put(line.substring(0,i),Double.parseDouble(line.substring(i+1)));}catch(NumberFormatException ignored){}
  }
 }
 private double diff(String key){
  if(!a.containsKey(key)||!b.containsKey(key))return -1;
  double d=b.get(key)-a.get(key);
  return Double.isFinite(d)&&d>=0?d:-1;
 }
 static String time(long ms){
  if(ms<0)return "—";
  if(ms>0&&ms<1000)return "<1s";
  long sec=ms/1000;
  if(sec<60)return sec+"s";
  if(sec<3600)return sec/60+"m "+sec%60+"s";
  return sec/3600+"h "+sec/60%60+"m";
 }
 static String fmt(String f,Object... args){return String.format(Locale.UK,f,args);}
 static String mah(double d){return d<0?"—":d>0&&d<0.005?"<0.01 mAh":fmt("%.2f mAh",d);}
 static String stamp(double t){return new SimpleDateFormat("dd MMM HH:mm",Locale.UK).format(new Date((long)t));}
 private String energy(String key,long ms){
  double d=diff(key);
  return mah(d)+(d>=0&&ms>=60000?fmt("   ·   %.1f mAh/h",d*3600000/ms):"");
 }
 private String usage(String title,String key,long ms,long total){
  double pts=diff(key.equals("m1")?"onPts":"offPts");
  return "\n"+title+" · "+time(ms)+fmt("  (%.1f%%)",100d*ms/total)+"\n  Drain · "+energy(key,ms)
   +(pts>=0&&ms>=60000?fmt("\n  Level drop · %.0f pts   ·   %.2f pts/h",pts,pts*3600000/ms):"");
 }
 // Live snapshots are independent of the stored report and never advance the baseline.
 static final class Live {
  final long on,off,duration;
  final int from,to;
  final String total,rate,temperature,started,display,standby,overview;
  final String[] apps;
  Live(SessionStats data,String start,String finish,String report){
   String[] sections=report.split("\n@",2);
   apps=sections[1].split("\n");
   String[] times=apps[0].split(",");
   on=Long.parseLong(times[0]);off=Long.parseLong(times[1]);duration=on+off;
   from=Integer.parseInt(start.split("[|]",6)[4]);to=Integer.parseInt(finish.split("[|]",6)[4]);
   total=mah(data.diff("m0"));
   rate=duration<60000||from==to?"—":fmt("%.2f pts/h",(from-to)*3600000d/duration);
   temperature=data.b.containsKey("temp")?fmt("%.1f °C",data.b.get("temp")/10):"—";
   started=data.a.containsKey("when")?stamp(data.a.get("when")):"Earlier build";
   String[] groups=sections[0].split("\nDISPLAY\n|\nSTANDBY\n");
   overview=groups[0];display=groups[1];standby=groups[2];
  }
 }
 static Live preview(String start,String finish){
  if(Discharge.compare(start,finish)==null)return null;
  SessionStats data=new SessionStats();
  return new Live(data,start,finish,data.build(start,finish));
 }
 static String report(String start,String finish){
  if(Discharge.compare(start,finish)==null)return null;
  return new SessionStats().build(start,finish);
 }
 private String build(String start,String finish){
  parse(start,a);parse(finish,b);
  String[] first=start.split("\n",2)[0].split("[|]"),last=finish.split("\n",2)[0].split("[|]");
  long duration=Long.parseLong(last[5])-Long.parseLong(first[5]);
  long off=Math.min(duration,Long.parseLong(last[6])-Long.parseLong(first[6])),on=duration-off;
  int loss=Integer.parseInt(first[4])-Integer.parseInt(last[4]);
  StringBuilder s=new StringBuilder();
  s.append("Time · ").append(a.containsKey("when")?stamp(a.get("when")):"Earlier build").append(" → ").append(stamp(b.get("when")))
   .append("\nDuration · ").append(time(duration)).append("\nBattery · ").append(first[4]).append("% → ").append(last[4]).append("%")
   .append("\nAverage drain · ").append(fmt("%.2f points/h",loss*3600000d/duration))
   .append("\nTotal drain · ").append(energy("m0",duration));
  if(a.containsKey("charge")&&b.containsKey("charge")){
   double used=(a.get("charge")-b.get("charge"))/1000;
   if(used>=0)s.append("\nCharge counter drop · ").append(mah(used));
  }
  if(duration<900000||loss==0)s.append("\nShort or low-drain session. Rounded totals and hourly rates may be misleading.");
  if(a.containsKey("temp")&&b.containsKey("temp"))s.append(fmt("\nTemperature · %.1f → %.1f °C",a.get("temp")/10,b.get("temp")/10));
  s.append("\nDISPLAY").append(usage("Screen on","m1",on,duration)).append(usage("Screen off","m2",off,duration));
  if(diff("wakes")>=0)s.append("\nScreen activations · ").append((long)diff("wakes"));
  s.append("\nSTANDBY\nScreen doze · ").append(time((long)diff("m4")))
   .append("\nDeep Doze · ").append(time((long)diff("m5")))
   .append("\n  Drain · ").append(mah(diff("m3")));
  if(diff("m7")>=0&&diff("m7")<=off+1000){
   long awake=Math.min(off,(long)diff("m7"));
   s.append("\nAwake with screen off · ").append(time(awake)).append("\nAsleep with screen off · ").append(time(off-awake));
  }
  s.append("\nPartial wakelocks · ").append(time((long)diff("m6")))
   .append("\nDoze and wakelocks can overlap other times. Rounded readings may differ from the total. A dash means the reading is unavailable.");
  if(a.containsKey("limited")||b.containsKey("limited"))s.append("\nSome app estimates were omitted due to size.");
  List<String> apps=new ArrayList<>();
  for(String k:b.keySet())if(k.startsWith("app:")&&diff(k)>0)apps.add(k);
  apps.sort(Comparator.comparingDouble(this::diff).reversed().thenComparing(k->k));
  s.append("\n@").append(on).append(',').append(off);
  for(String key:apps){
   String[] fields=key.split(":");String id=fields[1];
   s.append("\n").append(fields[2].equals("shared")?"Shared UID "+id:fields[2]).append('|').append(diff(key));
   for(String type:new String[]{"fg","bg","fgs"})s.append('|').append(diff(type+id)).append('|').append((long)diff("t"+type+id));
  }
  return s.toString();
 }
}
