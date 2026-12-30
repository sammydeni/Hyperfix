package app.hyperfix.android;

import java.text.SimpleDateFormat;
import java.util.*;

// FCM protection in the Shizuku daemon (shell UID), written independently from HyperOS FCM Fix.
// While FCM Fix's own Shizuku guard runs, this only observes: one writer per setting.
// Fixed commands only. No wake lock: checks run when the CPU is already awake.
final class FcmGuard {
 static final String FIX_GUARD=FcmStatus.FIX+":guard";
 static final String MILLET="MILLET_NO_RESTRICT_APP";
 static final long CHECK_MS=30000, GREEZER_MS=15*60000, LOG_MS=10*60000;
 static final java.util.regex.Pattern EVENT=java.util.regex.Pattern.compile(
   "^\\s*([0-9]{2}-[0-9]{2} [0-9]{2}:[0-9]{2}:[0-9]{2}[.][0-9]{3}) net=[^:]*: (.*)$");
 static final java.util.regex.Pattern PACKAGE=java.util.regex.Pattern.compile("[a-zA-Z][a-zA-Z0-9_]*([.][a-zA-Z][a-zA-Z0-9_]*)+");
 static final java.util.regex.Pattern STOPPED=java.util.regex.Pattern.compile("(?m)^package:(\\S+)[ \\t]+.*?\\bstopped=(true|false)\\b");
 static final java.util.regex.Pattern ACTIVE_NETWORK=java.util.regex.Pattern.compile("(?m)^Active default network: [0-9]+\\s*$");
 static final java.util.regex.Pattern NO_NETWORK=java.util.regex.Pattern.compile("(?m)^Active default network: none\\s*$");

 // Counters shown in the app. Times are wall clock HH:mm.
 static final class State {
  final FcmHistory history=new FcmHistory();
  String mode="";
  long started,checks,socketMissing,reconnects,repairs,missingSeen,refused,greezerRuns,noNetwork,unstopped;
  String lastMissingSocket="—",lastMilletEvent="—",lastError="—",lastNoNetwork="—",lastUnstop="—";
  // Apps the user chose to bring back from the stopped state (set by the app, not saved here).
  volatile List<String> unstop=Collections.emptyList();
  volatile boolean night;
  volatile List<String> auro=Collections.emptyList();
  volatile String policyError="";
  void repairPolicies(FcmStatus.Query q){
   String error="";
   if(night)try{FcmPolicy.change(q,FcmPolicy.GAME,true,Collections.emptyList());}
    catch(Exception e){error="Night protection";}
   if(!auro.isEmpty())try{FcmPolicy.change(q,FcmPolicy.AURO,false,auro);}
    catch(Exception e){error+=error.isEmpty()?"Aurogon":" and Aurogon";}
   policyError=error;
  }
  int missingInRow;
  // Offline seen while the socket was missing: the first confirmed-online sample asks for one reconnect.
  boolean offlineSeen,immediateSent;
  long lastGreezer=Long.MIN_VALUE/2;
  // GMS keeps about an hour of events: copy the counts before they roll over.
  long lastLog=Long.MIN_VALUE/2,received,delivered,failed,dozeReceived,dozeWindows,disconnected,connectsNew,connectsLast=-1;
  String lastEvent="",logFrom="";
  boolean doze;
  // GMS retries a failed message on every reconnect: count each message once. Only hashes, kept in memory.
  final Set<Integer> failedSeen=new HashSet<>();
 }

 // Counters retain their original baseline. The rolling timeline can backfill the visible buffer.
 static void collect(String raw,State s){
  if(!raw.contains("SERVICE "+FcmStatus.GOOGLE+"/.gcm.GcmService"))return;
  s.history.ingest(raw,System.currentTimeMillis());
  java.util.regex.Matcher m=java.util.regex.Pattern.compile("[,\\s]connects=([0-9]+)").matcher(raw);
  // GMS restarts its counter after a reboot: add the increase, or the whole value after a reset.
  if(m.find()){long c=Long.parseLong(m.group(1));if(s.connectsLast>=0)s.connectsNew+=c>=s.connectsLast?c-s.connectsLast:c;s.connectsLast=c;}
  if(raw.contains("Is client connected: false"))s.disconnected++;
  boolean first=s.lastEvent.isEmpty();
  for(String line:raw.split("\\r?\\n")){
   m=EVENT.matcher(line);
   if(!m.matches())continue;
   String at=m.group(1),e=m.group(2);
   // The first read only sets the baseline, so the counts start with the protection.
   if(first || at.compareTo(s.lastEvent)<=0){if(at.compareTo(s.lastEvent)>0)s.lastEvent=at;
    if(e.startsWith("Client Entering doze"))s.doze=true;else if(e.startsWith("Client Exiting doze"))s.doze=false;continue;}
   s.lastEvent=at;
   if(s.logFrom.isEmpty())s.logFrom=at.substring(0,11);
   if(e.startsWith("Client Entering doze")){s.doze=true;s.dozeWindows++;}
   else if(e.startsWith("Client Exiting doze"))s.doze=false;
   else if(e.startsWith("Received ")){s.received++;if(s.doze)s.dozeReceived++;}
   else if(e.startsWith("Successful broadcast to "))s.delivered++;
   else if(e.startsWith("Failed")){
    java.util.regex.Matcher id=FcmStatus.FAILED_ID.matcher(e);
    if(!id.find())s.failed++;
    else if(s.failedSeen.add(id.group(1).hashCode())){s.failed++;if(s.failedSeen.size()>500)s.failedSeen.clear();}
   }
  }
  if(first && s.lastEvent.isEmpty())s.lastEvent="00-00";
 }

 // Comma-separated list from the app; only well-formed package names are kept.
 static List<String> packages(String raw){
  List<String> out=new ArrayList<>();
  if(raw==null)return out;
  for(String x:raw.split(",")){x=x.trim();if(PACKAGE.matcher(x).matches() && !out.contains(x) && out.size()<50)out.add(x);}
  return out;
 }

 // Next MILLET value with GMS appended and every entry preserved; null when nothing safe to write.
 static String withGms(String raw){
  String value=raw.trim();
  if(value.isEmpty() || value.equals("null"))return FcmStatus.GOOGLE;
  if(!FcmStatus.millet(value).equals("missing"))return null;
  return value+", "+FcmStatus.GOOGLE;
 }

 static boolean fixGuardRunning(FcmStatus.Query q)throws Exception{
  return q.read("/system/bin/pidof",FIX_GUARD).trim().matches("[0-9]+( +[0-9]+)*");
 }

 // True only when ConnectivityService names an active default network; unknown output is not a confirmation.
 static boolean networkConfirmed(String out){return ACTIVE_NETWORK.matcher(out).find();}

 private static Map<String,Boolean> stoppedStates(FcmStatus.Query q)throws Exception{
  java.util.regex.Matcher rows=STOPPED.matcher(q.read("/system/bin/cmd","package","list","packages","-U","--user","0","--show-stopped"));
  Map<String,Boolean> states=new HashMap<>();
  while(rows.find())states.put(rows.group(1),Boolean.valueOf(rows.group(2)));
  return states;
 }
 static boolean recoverStopped(FcmStatus.Query q,State s,String clock)throws Exception{
  Map<String,Boolean> before=stoppedStates(q);
  if(before.isEmpty()){s.lastError=clock+" · Cannot read stopped apps";return false;}
  List<String> attempted=new ArrayList<>();
  for(String pkg:s.unstop){
   if(!Boolean.TRUE.equals(before.get(pkg)) || !PACKAGE.matcher(pkg).matches())continue;
   q.read("/system/bin/cmd","package","unstop","--user","0",pkg);
   attempted.add(pkg);
  }
  if(attempted.isEmpty())return false;
  Map<String,Boolean> after=stoppedStates(q);
  for(String pkg:attempted){
   if(Boolean.FALSE.equals(after.get(pkg))){
    s.history.add(FcmHistory.Kind.RECOVERED,pkg);s.unstopped++;s.lastUnstop=clock;
   }else{
    s.lastError=clock+" · Auto unstop not verified";
    s.history.add(FcmHistory.Kind.UNVERIFIED,pkg);
   }
  }
  return true;
 }

 // One pass. Returns true when a write or broadcast was attempted.
 static boolean step(FcmStatus.Query q,State s,long nowMs,String clock)throws Exception{
  s.checks++;
  boolean writer=!fixGuardRunning(q);
  s.mode=writer?"active mode":"observer · FCM Fix running";
  boolean acted=false;
  String raw=q.read("/system/bin/settings","get","system",MILLET);
  String state=FcmStatus.millet(raw);
  if(!state.equals("present")){
   s.missingSeen++;
   s.lastMilletEvent=clock+" · GMS "+state;
   String next=withGms(raw);
   if(writer && next==null){s.refused++;s.lastMilletEvent+=" · unsafe format, nothing written";}
   else if(writer){
    // Compare and set: write only if PowerKeeper has not changed the value meanwhile.
    if(q.read("/system/bin/settings","get","system",MILLET).equals(raw)){
     q.read("/system/bin/settings","put","system",MILLET,next);
     String after=q.read("/system/bin/settings","get","system",MILLET);
     boolean ok=FcmStatus.millet(after).equals("present") && kept(raw,after);
     if(ok){s.repairs++;s.history.add(FcmHistory.Kind.REPAIR,"");}
     s.lastMilletEvent+=ok?" · restored":" · check failed";
     acted=true;
    }else s.lastMilletEvent+=" · value changed, retry later";
   }
  }
  String pm=q.read("/system/bin/pm","list","packages","-U","--user","0",FcmStatus.GOOGLE);
  java.util.regex.Matcher m=java.util.regex.Pattern.compile("(?m)^package:"+java.util.regex.Pattern.quote(FcmStatus.GOOGLE)+"\\s+uid:([0-9]+)\\r?$").matcher(pm);
  if(m.find()){
   String socket=FcmStatus.socket(q.read("/system/bin/cat","/proc/net/tcp","/proc/net/tcp6"),Integer.parseInt(m.group(1)));
   String net=socket.equals(FcmStatus.NO_SOCKET)?q.read("/system/bin/dumpsys","-t","5","connectivity","--short"):"";
   if(socket.equals(FcmStatus.NO_SOCKET) && NO_NETWORK.matcher(net).find()){
    // No default network (Nighttime mode, Wi-Fi off): nothing to repair, a reconnect would be useless.
    s.history.add(FcmHistory.Kind.OFFLINE,"");s.noNetwork++;s.lastNoNetwork=clock;s.missingInRow=0;
    s.offlineSeen=true;s.immediateSent=false;
   }else if(socket.equals(FcmStatus.NO_SOCKET) && networkConfirmed(net)){
    boolean returned=s.offlineSeen;
    if(returned)s.history.add(FcmHistory.Kind.ONLINE,"");
    s.offlineSeen=false;
    s.history.add(FcmHistory.Kind.LOST,"");s.socketMissing++;s.missingInRow++;s.lastMissingSocket=clock;
    // A verified return replaces the usual second-sample retry. No wake lock or radio change.
    boolean retry=s.missingInRow==2 && !s.immediateSent;
    boolean prolonged=s.night && (s.missingInRow==12 || s.missingInRow==32);
    if(writer && (returned || retry || prolonged)){
     q.read("/system/bin/am","broadcast","--user","0","-a","com.google.android.intent.action.GCM_RECONNECT","-p",FcmStatus.GOOGLE);
     if(returned)s.immediateSent=true;
     s.history.add(FcmHistory.Kind.RETRY,"");s.reconnects++;acted=true;
    }
   }else if(socket.contains("established,")){
    s.missingInRow=0;s.offlineSeen=false;s.immediateSent=false;
    s.history.add(FcmHistory.Kind.CONNECTED,"");
   }
   // Unknown network/socket output is not evidence of recovery. Wait for a valid sample.
  }
  if(nowMs-s.lastLog>=LOG_MS){
   collect(q.read("/system/bin/dumpsys","-t","10","activity","service",FcmStatus.GOOGLE+"/.gcm.GcmService"),s);
   s.lastLog=nowMs;
  }
  if(writer && !s.unstop.isEmpty()){
   // A swipe from Recents force-stops the app on HyperOS and GMS cannot wake it: clear the
   // stopped state of the chosen apps, like FCM Fix's Auto unstop.
   acted|=recoverStopped(q,s,clock);
  }
  if(writer && nowMs-s.lastGreezer>=GREEZER_MS){
   // Defence in depth after system_server restarts: disable the explicit GMS limiter, keep GMS allowed.
   q.read("/system/bin/dumpsys","greezer","IM","GMS","disable");
   q.read("/system/bin/dumpsys","greezer","LM","add",FcmStatus.GOOGLE);
   s.lastGreezer=nowMs;s.greezerRuns++;acted=true;
  }
  return acted;
 }

 static boolean kept(String before,String after){
  Set<String> a=new HashSet<>();
  for(String x:after.split(","))a.add(x.trim());
  String b=before.trim();
  if(b.isEmpty()||b.equals("null"))return true;
  for(String x:b.split(","))if(!a.contains(x.trim()))return false;
  return true;
 }

 // Counters survive worker restarts (updates, reboots): the app keeps this text in its private
 // preferences and hands it back on start. Includes the bounded local event history, without message IDs.
 static final String[] LONGS={"started","checks","socketMissing","reconnects","repairs","missingSeen","refused","greezerRuns","noNetwork",
   "received","delivered","failed","dozeReceived","dozeWindows","disconnected","connectsNew","connectsLast","unstopped"};
 static String save(State s){
  StringBuilder o=new StringBuilder("v=1\n");
  long[] v=longs(s);
  for(int i=0;i<LONGS.length;i++)o.append(LONGS[i]).append('=').append(v[i]).append('\n');
  o.append("lastMissingSocket=").append(s.lastMissingSocket).append("\nlastMilletEvent=").append(s.lastMilletEvent)
   .append("\nlastError=").append(s.lastError).append("\nlastNoNetwork=").append(s.lastNoNetwork)
   .append("\nlastUnstop=").append(s.lastUnstop).append("\nlastEvent=").append(s.lastEvent).append("\nlogFrom=").append(s.logFrom).append("\ndoze=").append(s.doze).append('\n');
  return o.append(s.history.encode(System.currentTimeMillis())).toString();
 }
 private static long[] longs(State s){
  return new long[]{s.started,s.checks,s.socketMissing,s.reconnects,s.repairs,s.missingSeen,s.refused,s.greezerRuns,s.noNetwork,
   s.received,s.delivered,s.failed,s.dozeReceived,s.dozeWindows,s.disconnected,s.connectsNew,s.connectsLast,s.unstopped};
 }
 // Null when the text is missing or not a saved state.
 static State load(String raw){
  if(raw==null || !raw.startsWith("v=1\n"))return null;
  Map<String,String> m=new HashMap<>();
  for(String line:raw.split("\n")){int i=line.indexOf('=');if(i>0)m.put(line.substring(0,i),line.substring(i+1));}
  State s=new State();
  try{
   long[] v=new long[LONGS.length];
   for(int i=0;i<LONGS.length;i++)v[i]=Long.parseLong(m.getOrDefault(LONGS[i],"0"));
   s.started=v[0];s.checks=v[1];s.socketMissing=v[2];s.reconnects=v[3];s.repairs=v[4];s.missingSeen=v[5];s.refused=v[6];s.greezerRuns=v[7];s.noNetwork=v[8];
   s.received=v[9];s.delivered=v[10];s.failed=v[11];s.dozeReceived=v[12];s.dozeWindows=v[13];s.disconnected=v[14];s.connectsNew=v[15];s.connectsLast=v[16];s.unstopped=v[17];
  }catch(NumberFormatException e){return null;}
  s.lastMissingSocket=m.getOrDefault("lastMissingSocket","—");s.lastMilletEvent=m.getOrDefault("lastMilletEvent","—");
  s.lastError=m.getOrDefault("lastError","—");s.lastNoNetwork=m.getOrDefault("lastNoNetwork","—");s.lastUnstop=m.getOrDefault("lastUnstop","—");
  s.lastEvent=m.getOrDefault("lastEvent","");s.logFrom=m.getOrDefault("logFrom","");s.doze="true".equals(m.get("doze"));
  s.history.restore(raw,System.currentTimeMillis());
  return s.started>0?s:null;
 }

 // Layout read by Main.sheet: headline, ALL-CAPS headers, "Label · value" rows, plain notes.
 static String describe(State s,boolean running){
  if(!running && s.started==0)return "FCM protection is off.";
  StringBuilder o=new StringBuilder(running?"FCM protection running · "+s.mode:"FCM protection is off");
  o.append("\nSTATUS\nRunning since · ").append(new SimpleDateFormat("dd/MM HH:mm",Locale.UK).format(new Date(s.started)))
   .append("\nChecks · ").append(s.checks);
  if(!s.lastError.equals("—"))o.append("\nLast error · ").append(s.lastError);
  o.append("\nMILLET LIST\nGMS found missing · ").append(times(s.missingSeen));
  if(s.missingSeen>0)o.append("\nLast event · ").append(s.lastMilletEvent.replace(" · GMS missing","").replace(" · ",", "));
  o.append("\nRepairs · ").append(s.repairs);
  if(s.refused>0)o.append("\nRefused · ").append(s.refused);
  o.append("\nCONNECTION\nFCM socket missing · ").append(times(s.socketMissing));
  if(s.socketMissing>0)o.append(", last ").append(s.lastMissingSocket);
  if(s.noNetwork>0)o.append("\nNo network · ").append(times(s.noNetwork)).append(", last ").append(s.lastNoNetwork);
  o.append("\nReconnects requested · ").append(s.reconnects)
   .append("\nGreezer runs · ").append(s.greezerRuns);
  if(s.connectsLast>=0)o.append("\nNew GMS connections · ").append(s.connectsNew)
    .append("\nDisconnected samples · ").append(s.disconnected);
  if(s.night||!s.auro.isEmpty())o.append("\nEXTRA PROTECTION\nNighttime · ").append(s.night?"Enabled":"Off")
   .append("\nAurogon apps · ").append(s.auro.size());
  if(!s.policyError.isEmpty())o.append("\nRepair pending · ").append(s.policyError);
  if(!s.unstop.isEmpty() || s.unstopped>0){
   o.append("\nWAKE CLOSED APPS\nApps chosen · ").append(s.unstop.size()).append("\nWake-ups · ").append(s.unstopped);
   if(s.unstopped>0)o.append(", last ").append(s.lastUnstop);
  }
  if(!s.logFrom.isEmpty() || s.received>0)
   o.append("\nDELIVERIES SINCE ").append(s.logFrom.isEmpty()?"START":s.logFrom)
    .append("\nReceived · ").append(s.received).append("\nDelivered · ").append(s.delivered).append("\nFailed · ").append(s.failed)
    .append("\nDoze periods · ").append(s.dozeWindows).append("\nReceived during Doze · ").append(s.dozeReceived);
  o.append("\nChecks run only while the CPU is already awake, without wake locks.");
  return o.toString();
 }
 static String times(long n){return n==1?"1 time":n+" times";}

}
