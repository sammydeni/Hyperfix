package app.hyperfix.android;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.*;

// A bounded, local timeline. Keep only typed events, never message text, IDs or network details.
final class FcmHistory {
 static final long DAY=86400000L;
 static final int LIMIT=2000, BUDGET=110000;
 enum Kind {
  RECEIVED("Received by Play services"), SENT("Broadcast to app"), STOPPED("Blocked · app stopped"),
  FAILED("Broadcast failed"), IDLE("Entered Doze"), AWAKE("Exited Doze"),
  OFFLINE("No network"), ONLINE("Network available"), LOST("Push connection missing"),
  CONNECTED("Push connected"), RETRY("Reconnect requested"), WAKE("Unstop requested"),
  RECOVERED("Stopped flag cleared"), UNVERIFIED("Unstop not verified"),
  REPAIR("GMS exemption restored");
  final String label;
  Kind(String label){this.label=label;}
 }
 static final class Entry {
  final long at;
  final Kind kind;
  final String pkg;
  Entry(long at,Kind kind,String pkg){this.at=at;this.kind=kind;this.pkg=pkg;}
  String row(){return at+" "+kind.name()+" "+pkg;}
 }
 private static final Pattern APP=Pattern.compile("^(Received |Successful broadcast to |Failed to broadcast to stopped app |Failed to broadcast to )([a-zA-Z][\\w]*(?:\\.[a-zA-Z][\\w]*)+)(?:\\s|$)");
 private static final DateTimeFormatter DATE=DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss.SSS",Locale.ROOT).withResolverStyle(java.time.format.ResolverStyle.STRICT);
 private final ArrayList<Entry> entries=new ArrayList<>();
 private long cleared;
 private Kind connection;
 private boolean clipped;
 private void prune(long now){
  entries.removeIf(e->e.at<=Math.max(cleared,now-DAY)||e.at>now+5000);
  entries.sort(Comparator.comparingLong(e->e.at));
  int length=0;
  for(int j=entries.size()-1;j>=0;j--){
   length+=entries.get(j).row().length()+1;
   if(length>BUDGET||entries.size()-j>LIMIT){entries.subList(0,j+1).clear();clipped=true;break;}
  }
 }
 synchronized void add(Kind k,String pkg){
  long now=System.currentTimeMillis();
  if(k==Kind.LOST||k==Kind.CONNECTED||k==Kind.OFFLINE){
   if(connection==k)return;
   connection=k;
  }
  entries.add(new Entry(now,k,pkg));prune(now);
 }
 // Repeated reads overlap. Match event multiplicity at the same millisecond without retaining IDs.
 synchronized void ingest(String raw,long now){
  prune(now);
  ZoneId zone=ZoneId.systemDefault();
  int year=Instant.ofEpochMilli(now).atZone(zone).getYear();
  Map<String,Integer> seen=new HashMap<>();
  for(Entry e:entries)seen.merge(e.row(),1,Integer::sum);
  for(String line:raw.split("\n")){
   Matcher m=FcmGuard.EVENT.matcher(line);
   if(!m.matches())continue;
   String event=m.group(2),pkg="";
   Kind k;
   Matcher app=APP.matcher(event);
   if(app.find()){
    pkg=app.group(2);
    if(pkg.length()>255)continue;
    k=event.startsWith("Received")?Kind.RECEIVED:event.startsWith("Successful")?Kind.SENT:
      event.startsWith("Failed to broadcast to stopped app ")?Kind.STOPPED:Kind.FAILED;
   }else if(event.startsWith("Client Entering doze"))k=Kind.IDLE;
   else if(event.startsWith("Client Exiting doze"))k=Kind.AWAKE;
   else if(event.startsWith("Disconnect since no networks"))k=Kind.OFFLINE;
   else if(event.startsWith("Active network is now"))k=Kind.ONLINE;
   else if(event.startsWith("Failed"))k=Kind.FAILED;
   else continue;
   try{
    LocalDateTime dt=LocalDateTime.parse(year+"-"+m.group(1),DATE);
    if(dt.atZone(zone).toInstant().toEpochMilli()>now+5000)dt=dt.minusYears(1);
    long at=dt.atZone(zone).toInstant().toEpochMilli();
    if(at<=Math.max(now-DAY,cleared)||at>now+5000)continue;
    Entry e=new Entry(at,k,pkg);
    if(seen.merge(e.row(),-1,Integer::sum)<0)entries.add(e);
   }catch(DateTimeException ignored){}
  }
  prune(now);
 }
 synchronized void clear(){entries.clear();cleared=System.currentTimeMillis();clipped=false;connection=null;}
 synchronized String encode(long now){
  prune(now);
  StringBuilder b=new StringBuilder("history=").append(cleared).append(' ').append(clipped).append('\n');
  for(Entry e:entries)b.append("event=").append(e.row()).append('\n');
  return b.toString();
 }
 synchronized void restore(String text,long now){
  entries.clear();
  for(String line:text.split("\n")){
   try{
    if(line.startsWith("history=")){
     String[] v=line.substring(8).split(" ");
     if(v.length==2){cleared=Math.min(now,Long.parseLong(v[0]));clipped=Boolean.parseBoolean(v[1]);}
    }else if(line.startsWith("event=")){
     String[] v=line.substring(6).split(" ",-1);
     if(v.length==3&&(v[2].isEmpty()||FcmGuard.PACKAGE.matcher(v[2]).matches()))
      entries.add(new Entry(Long.parseLong(v[0]),Kind.valueOf(v[1]),v[2]));
    }
   }catch(IllegalArgumentException ignored){}
  }
  prune(now);
 }
 // Most recent observed overnight outage, in local time. Counts are log events, not unique messages.
 synchronized String morning(){
  ZoneId zone=ZoneId.systemDefault();
  DateTimeFormatter time=DateTimeFormatter.ofPattern("HH:mm",Locale.UK).withZone(zone);
  long offline=-1,online=-1,connected=-1;
  int sent=0,errors=0;
  for(Entry e:entries){
   if(e.kind==Kind.OFFLINE){
    int hour=Instant.ofEpochMilli(e.at).atZone(zone).getHour();
    if(offline>=0 && online<0)continue;
    if(hour>=23 || hour<7){
     offline=e.at;online=connected=-1;sent=errors=0;
    }else if(offline>=0)break;
    continue;
   }
   if(offline<0)continue;
   if(online<0 && (e.kind==Kind.ONLINE || e.kind==Kind.CONNECTED))online=e.at;
   if(online<0)continue;
   if(e.kind==Kind.CONNECTED && connected<0)connected=e.at;
   if(e.at-online>=15*60000L)continue;
   if(e.kind==Kind.SENT)sent++;
   if(e.kind==Kind.FAILED || e.kind==Kind.STOPPED)errors++;
  }
  if(offline<0)return "No overnight outage recorded (23:00–07:00).";
  String start="Offline at "+time.format(Instant.ofEpochMilli(offline));
  if(online<0)return start+" · No return recorded";
  return start+" · Online at "+time.format(Instant.ofEpochMilli(online))
   +"\nFCM socket · "+(connected<0?"Not observed":time.format(Instant.ofEpochMilli(connected)))
   +"\nFirst 15 min · Handoffs "+sent+" · Failures "+errors
   +"\nPartial logs possible. Retries count separately.";
 }
 synchronized List<Entry> latest(){List<Entry> result=new ArrayList<>(entries);Collections.reverse(result);return result;}
 synchronized boolean limited(){return clipped;}
}
