package app.hyperfix.android;
import java.util.*;
import java.util.regex.*;
import java.io.*;
public final class Report {
 static final Map<String,String> labels=new LinkedHashMap<>();
 static {
  String[] keys={"app.hyperfix.android","moe.shizuku.privileged.api","com.google.android.gms","com.google.android.googlequicksearchbox","com.miui.home","com.android.shell"};
  String[] names={"Hyperfix","Shizuku (manager)","Play Services","Google","Launcher","Shell (shared)"};
  for(int i=0;i<keys.length;i++)labels.put(keys[i],names[i]);
 }
 static String read(String... args)throws Exception{
  ProcessBuilder b=new ProcessBuilder(args);b.environment().remove("CLASSPATH");
  Process p=b.redirectErrorStream(true).start();
  StringBuilder s=new StringBuilder();
  try(BufferedReader br=new BufferedReader(new InputStreamReader(p.getInputStream()))){
   for(String l;(l=br.readLine())!=null;){if(s.length()>16000000)throw new IOException("Report too long");s.append(l).append('\n');}
  }finally{p.destroy();}
  return s.toString();
 }
 // Only include the aggregate part when copying a report to the clipboard.
 static String share(String report){
  StringBuilder out=new StringBuilder("Battery usage");
  for(String line:report.split("\n")){
   if(line.startsWith("On battery · ") || line.startsWith("Screen on · ") || line.startsWith("Hyperfix · ") || line.startsWith("Hyperfix (shared UID) · "))
    out.append('\n').append(line);
   if(line.equals("TOP 10 APPS"))break;
  }
  return out.toString();
 }
 static String capture()throws Exception{
  String packages=read("/system/bin/pm","list","packages","-U","--user","0");
  String stats=read("/system/bin/dumpsys","-t","10","batterystats","--charged");
  return parse(packages,stats);
 }
 // "1d 14h 51m 14s 15ms (96.3%) realtime, …" → "1d 14h", with "(96.3%)" when asked.
 static String brief(String raw,boolean share){
  Matcher m=Pattern.compile("^((?:[0-9]+(?:d|h|ms|m|s)\\s*)+)").matcher(raw.trim());
  if(!m.find())return raw.isEmpty()?"—":raw;
  List<String> units=new ArrayList<>();
  for(String t:m.group(1).trim().split("\\s+"))if(!t.endsWith("ms") && !t.matches("0[a-z]+"))units.add(t);
  String out=units.isEmpty()?m.group(1).trim():String.join(" ",units.subList(0,Math.min(2,units.size())));
  Matcher p=Pattern.compile("[(]([0-9.]+%)[)]").matcher(raw);
  return share && p.find()?out+" ("+p.group(1)+")":out;
 }
 static double value(String v){return v==null?-1:Double.parseDouble(v);}
 static String mah(String v){return v==null?"—":String.format(Locale.UK,"%.1f mAh",Double.parseDouble(v));}
 static String uid(String id){
  if(id.matches("u0a[0-9]+"))return ""+(10000+Integer.parseInt(id.substring(3)));
  if(id.matches("u0s[0-9]+"))return id.substring(3);
  return id;
 }
 static String parse(String packages,String stats){
  Map<String,String> ids=new HashMap<>(),mah=new HashMap<>(),wake=new HashMap<>();
  Map<String,Integer> count=new HashMap<>();
  Matcher m=Pattern.compile("package:(\\S+)\\s+uid:(\\d+)").matcher(packages);
  while(m.find()){ids.put(m.group(1),m.group(2));count.merge(m.group(2),1,Integer::sum);}
  Pattern energy=Pattern.compile("^Uid\\s+(\\w+):\\s*([0-9]+(?:\\.[0-9]+)?(?:[Ee][+-]?\\d+)?)(?:\\s|$)",Pattern.CASE_INSENSITIVE);
  Pattern heading=Pattern.compile("^(u\\d+[as]\\d+|[0-9]+):$");
  Pattern duration=Pattern.compile("([0-9]+(?:d|h|ms|m|s)(?:\\s*[0-9]+(?:d|h|ms|m|s))*)\\s+(?:actual |blamed )?partial");
  String active="",time="",screen="";
  boolean section=false;
  for(String raw:stats.split("\n")){
   String l=raw.trim();
   if(l.startsWith("Time on battery:")&&time.isEmpty())time=l.substring(16).trim();
   if(l.startsWith("Screen on:")&&screen.isEmpty())screen=l.substring(10).trim();
   if(l.startsWith("Estimated power use"))section=true;
   if(l.startsWith("Per-app mobile ms per packet:"))section=false;
   m=energy.matcher(l);
   if(section && !l.contains("packets over") && m.find())mah.putIfAbsent(uid(m.group(1)),m.group(2));
   m=heading.matcher(l);
   if(m.matches())active=uid(m.group(1));
   if(l.startsWith("TOTAL wake")||l.startsWith("TOTAL Wake")){
    m=duration.matcher(l);while(m.find())wake.put(active,m.group(1));
   }
  }
  // Layout read by Main.sheet: headline, ALL-CAPS headers, "Label · value" rows, plain notes.
  StringBuilder out=new StringBuilder("Battery usage · "+new java.text.SimpleDateFormat("dd/MM HH:mm",Locale.UK).format(new Date())+"\n");
  out.append("SINCE LAST CHARGE\n");
  out.append("On battery · ").append(brief(time,false)).append("\n");
  out.append("Screen on · ").append(brief(screen,true)).append("\n");
  if(mah.isEmpty())out.append("No mAh estimates, or HyperOS format not recognised.\n");
  if(ids.isEmpty())out.append("Package list not available.\n");
  List<String> tracked=new ArrayList<>();
  for(String k:labels.keySet())if(ids.containsKey(k))tracked.add(k);
  tracked.sort((a,b)->Double.compare(value(mah.get(ids.get(b))),value(mah.get(ids.get(a)))));
  if(!tracked.isEmpty())out.append("TRACKED APPS\n");
  for(String k:tracked){
   String id=ids.get(k);
   out.append(labels.get(k)).append(count.get(id)>1?" (shared UID)":"").append(" · ").append(mah(mah.get(id))).append("\n");
   if(wake.containsKey(id))out.append("  Partial wakelocks · ").append(brief(wake.get(id),false)).append("\n");
  }
  List<String> sorted=new ArrayList<>(mah.keySet());
  sorted.sort((a,b)->Double.compare(value(mah.get(b)),value(mah.get(a))));
  int i=0;
  for(String id:sorted){
   if(!id.matches("[0-9]{5}")||!count.containsKey(id))continue;
   if(i++>=10)break;
   if(i==1)out.append("TOP 10 APPS\n");
   String name="Shared UID "+id;
   if(count.get(id)==1)for(String k:ids.keySet())if(id.equals(ids.get(k)))name=labels.getOrDefault(k,k);
   out.append(name).append(" · ").append(mah(mah.get(id))).append("\n");
  }
  out.append("Android estimates per app, main profile only.");
  return out.toString();
 }
}
