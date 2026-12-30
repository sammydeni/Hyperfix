package app.hyperfix.android;

import java.util.*;
import java.util.regex.*;

// Read only diagnosis: configuration, live connection, Greezer freezes and the GMS delivery log.
// It never changes settings and never shows message ids, device ids or addresses.
final class FcmStatus {
 static final String GOOGLE="com.google.android.gms";
 static final String FIX="net.extrawdw.apps.miuisucks.powerkeeper";
 static final String NO_SOCKET="FCM socket · none established by GMS";
 interface Query { String read(String... command) throws Exception; }

 static String millet(String raw){
  String value=raw.trim();
  if(value.isEmpty() || value.equals("null"))return "unreadable";
  boolean found=false;
  for(String item:value.split(",",-1)){
   String name=item.trim();
   if(!name.matches("[a-zA-Z0-9_]+(?:[.][a-zA-Z0-9_]+)+"))return "unknown format";
   if(GOOGLE.equals(name))found=true;
  }
  return found?"present":"missing";
 }

 // Xiaomi splits com.miui.game.allowlist on underscores.
 static String night(String raw){
  String value=raw.trim();
  if(value.isEmpty() || value.equals("null"))return "not set";
  if(!value.matches("[a-zA-Z0-9_.]+"))return "unknown format";
  return Arrays.asList(value.split("_")).contains(GOOGLE)?"GMS present":"GMS missing";
 }

 static String report(Query query)throws Exception{
  String exemptions=query.read("/system/bin/cmd","deviceidle","whitelist");
  String list=query.read("/system/bin/settings","get","system","MILLET_NO_RESTRICT_APP");
  String game=query.read("/system/bin/settings","get","system","com.miui.game.allowlist");
  Matcher m=Pattern.compile("(?m)^package:"+Pattern.quote(GOOGLE)+"\\s+uid:([0-9]+)\\r?$")
    .matcher(query.read("/system/bin/pm","list","packages","-U","--user","0",GOOGLE));
  int uid=m.find()?Integer.parseInt(m.group(1)):-1;
  StringBuilder out=new StringBuilder("CONNECTION\n");
  if(uid<0)out.append("Google Play Services · UID not found\n");
  else out.append(socket(query.read("/system/bin/cat","/proc/net/tcp","/proc/net/tcp6"),uid)).append('\n');
  out.append(gcm(query.read("/system/bin/dumpsys","-t","10","activity","service",GOOGLE+"/.gcm.GcmService")));
  out.append("GREEZER\n").append(greezer(query.read("/system/bin/dumpsys","-t","10","greezer"),uid));
  out.append("CONFIGURATION\nGMS in the PowerKeeper MILLET list · ").append(millet(list))
    .append("\nNight protection (game list) · ").append(night(game))
    .append("\nGOOGLE PLAY SERVICES\n").append(entry(query,exemptions,GOOGLE,GOOGLE+".persistent",GOOGLE))
    .append("\nHYPEROS FCM FIX\n").append(entry(query,exemptions,FIX,FIX+":guard"))
    .append("\nRead-only check. The GMS log covers recent events only.");
  return out.toString();
 }

 // /proc/net/tcp{,6}: field 2 remote address, 3 state (01 established), 7 uid.
 static String socket(String raw,int uid){
  if(!raw.contains("local_address"))return "FCM socket · unreadable";
  TreeSet<Integer> ports=new TreeSet<>();
  for(String line:raw.split("\\r?\\n")){
   String[] f=line.trim().split("\\s+");
   if(f.length<8 || !f[3].equals("01") || !f[7].equals(""+uid))continue;
   int colon=f[2].lastIndexOf(':');
   if(colon<0)continue;
   try{int port=Integer.parseInt(f[2].substring(colon+1),16);if(port>=5228&&port<=5230)ports.add(port);}
   catch(NumberFormatException e){}
  }
  return ports.isEmpty()?NO_SOCKET:"FCM socket · established, port "+ports.first();
 }

 static final Pattern FAILED_ID=Pattern.compile("[(]id=([^ )]+)");
 static final Pattern EVENT=Pattern.compile("^\\s*([0-9]{2}-[0-9]{2} [0-9]{2}:[0-9]{2}):[0-9]{2}[.][0-9]+ net=[^:]*: (.*)$");
 static String gcm(String raw){
  if(!raw.contains("SERVICE "+GOOGLE+"/.gcm.GcmService"))return "GMS log · not available\n";
  StringBuilder out=new StringBuilder();
  Matcher m=Pattern.compile("Is client connected: (true|false)").matcher(raw);
  if(m.find())out.append("GMS client · ").append(m.group(1).equals("true")?"connected":"disconnected").append('\n');
  m=Pattern.compile("[,\\s]connects=([0-9]+)").matcher(raw);
  if(m.find())out.append("Connections counted by GMS · ").append(m.group(1)).append('\n');
  String first=null,last=null;
  int received=0,delivered=0,failed=0,dozeReceived=0,dozeWindows=0,offline=0;
  String offlineFrom=null,offlineTo=null;
  boolean off=false;
  HashSet<Integer> failedIds=new HashSet<>();
  boolean doze=false;
  TreeSet<String> stopped=new TreeSet<>();
  Matcher stop=Pattern.compile("^Failed to broadcast to stopped app ([a-zA-Z0-9_]+(?:[.][a-zA-Z0-9_]+)+)").matcher("");
  for(String line:raw.split("\\r?\\n")){
   m=EVENT.matcher(line);
   if(!m.matches())continue;
   if(first==null)first=m.group(1);
   last=m.group(1);
   String e=m.group(2);
   if(e.startsWith("Client Entering doze")){doze=true;dozeWindows++;}
   else if(e.startsWith("Client Exiting doze"))doze=false;
   else if(e.startsWith("Received ")){received++;if(doze)dozeReceived++;}
   else if(e.startsWith("Successful broadcast to "))delivered++;
   else if(e.startsWith("Failed")){
    // GMS retries each failed message on every reconnect: count messages, not attempts.
    Matcher id=FAILED_ID.matcher(e);
    if(!id.find() || failedIds.add(id.group(1).hashCode()))failed++;
    if(stop.reset(e).find())stopped.add(stop.group(1));
   }
   else if(e.startsWith("Disconnect since no networks are available")){if(!off){offline++;offlineFrom=m.group(1);offlineTo=null;}off=true;}
   else if(e.startsWith("Active network is now")){if(off)offlineTo=m.group(1);off=false;}
  }
  if(first==null)return out.append("GMS log · no recent events\n").toString();
  out.append("GMS LOG ").append(span(first,last).toUpperCase(Locale.UK)).append('\n')
    .append("Received · ").append(received).append("\nDelivered · ").append(delivered).append("\nFailed · ").append(failed).append('\n');
  if(dozeWindows>0)out.append("Received during Doze · ").append(dozeReceived).append('\n');
  if(offline>0)out.append("Phone offline · ").append(offline).append(offline==1?" period":" periods")
    .append("\nLast offline · ").append(offlineTo==null?"since "+offlineFrom.substring(6)+", still ongoing":span(offlineFrom,offlineTo))
    .append("\nWithout network no message can arrive: GMS delivers them when the connection is back.\n");
  if(!stopped.isEmpty()){
   out.append("Blocked at delivery, app stopped · ").append(stopped.size()).append(stopped.size()==1?" app\n":" apps\n");
   for(String app:stopped)out.append("  - ").append(app).append('\n');
   out.append("Historical attempts only. Auto unstop can restore future delivery after a swipe.\n");
  }
  return out.toString();
 }

 static String greezer(String raw,int uid){
  if(!raw.contains("Greezer History") && !raw.contains("Greeze Stats"))return "Greezer dump · not available\n";
  StringBuilder out=new StringBuilder();
  Matcher m=Pattern.compile("mGmsLimitEnabled : (true|false)").matcher(raw);
  out.append("HyperOS GMS limiter · ").append(m.find()?(m.group(1).equals("true")?"on":"off"):"not found").append('\n');
  if(uid<0)return out.toString();
  String[] lines=raw.split("\\r?\\n");
  String header="["+GOOGLE+"] uid="+uid;
  for(int i=0;i<lines.length;i++){
   if(!lines[i].trim().equals(header))continue;
   Matcher s=i+1<lines.length?Pattern.compile("frozen=([0-9]+)s .*live=([0-9]+)s").matcher(lines[i+1]):null;
   if(s!=null && s.find())out.append("GMS frozen · ").append(duration(Long.parseLong(s.group(1))))
     .append(" of ").append(duration(Long.parseLong(s.group(2)))).append('\n');
   for(int j=i+1;j<lines.length && !lines[j].trim().startsWith("[");j++)
    if(lines[j].contains("latestNoControl")){
     out.append("Last exemption · ").append(lines[j].contains("NO_RESTRICT_APP")?"via NO_RESTRICT_APP":"without NO_RESTRICT_APP").append('\n');
     break;
    }
   break;
  }
  int freezes=0;
  String from=null,to=null;
  Pattern history=Pattern.compile("^([0-9]{4}-[0-9]{2}-[0-9]{2})T([0-9]{2}:[0-9]{2}).* - (.*)$");
  String id=""+uid;
  for(String line:lines){
   Matcher h=history.matcher(line);
   if(!h.matches())continue;
   if(from==null)from=h.group(1).substring(5)+" "+h.group(2);
   to=h.group(1).substring(5)+" "+h.group(2);
   String e=h.group(3);
   if(!e.startsWith("FZ ") && !e.startsWith("LM FZ "))continue;
   int at=e.indexOf("uid = ");
   if(at<0)continue;
   String rest=e.substring(at+6).trim();
   List<String> uids=rest.startsWith("[")
     ? Arrays.asList(rest.substring(1,Math.max(1,rest.indexOf(']'))).trim().split("\\s+"))
     : List.of(rest.split("\\s+")[0]);
   if(uids.contains(id))freezes++;
  }
  if(from!=null)out.append("GMS freezes · ").append(freezes).append("\nFreeze log · ").append(span(from,to)).append('\n');
  return out.toString();
 }

 // "MM-dd HH:mm" pairs; repeat the day only when it changes.
 static String span(String from,String to){
  return from+" → "+(from.substring(0,5).equals(to.substring(0,5))?to.substring(6):to);
 }

 static String duration(long s){
  if(s<60)return s+" s";
  if(s<3600)return s/60+" min";
  return s/3600+" h "+(s%3600)/60+" min";
 }

 // Any of the processes counts: recent Play Services run GcmService in the main process, older ones
 // in ".persistent". pidof matches whole names, so ":snet" or ".ui" alone never count.
 private static String entry(Query query,String exemptions,String pkg,String... processes)throws Exception{
  String enabled=query.read("/system/bin/pm","list","packages","-e","--user","0",pkg);
  if(!Pattern.compile("(?m)^package:"+Pattern.quote(pkg)+"\\r?$").matcher(enabled).find())
   return "App · not installed or disabled";
  String[] pidof=new String[processes.length+1];
  pidof[0]="/system/bin/pidof";
  System.arraycopy(processes,0,pidof,1,processes.length);
  boolean active=query.read(pidof).trim().matches("[0-9]+( +[0-9]+)*");
  String mode="not found";
  for(String line:exemptions.split("\\r?\\n")){
   String[] fields=line.split(",");
   if(fields.length!=3 || !pkg.equals(fields[1]))continue;
   if(fields[0].equals("system"))mode="system";
   if(fields[0].equals("user"))mode="user";
  }
  return "App · enabled\nProcess · "+(active?"running":"not found")+"\nDoze exemption · "+mode;
 }
}
