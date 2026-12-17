package app.hyperfix.android;

import java.util.*;

// Shared HyperOS settings. Never replace a cloud section or an existing exemption.
final class FcmPolicy {
 static final String RECEIVE="com.google.android.c2dm.intent.RECEIVE";
 static final String MESSAGE="com.google.firebase.MESSAGING_EVENT";
 static final String GAME="com.miui.game.allowlist", AURO="aurogon_enable";
 static final String SELF="app.hyperfix.android";
 static final String PREFIX="broadcastctrl:true#"+SELF+"/"+SELF+".FCM_V1#";
 private static final String SETTINGS="/system/bin/settings",CMD="/system/bin/cmd";
 private static String value(String raw){
  String s=raw.replaceFirst("\\r?\\n$","");
  if(s.isEmpty()||s.length()>60000||!s.matches("[a-zA-Z0-9._,;:#/*=+|@-]+"))
   throw new IllegalArgumentException("Unrecognised setting");
  return s.equals("null")?"":s;
 }
 static String night(String raw,boolean add){
  String s=value(raw);
  if(s.isEmpty())return add?FcmStatus.GOOGLE:"";
  if(!s.contains(".")||!s.matches("[a-zA-Z0-9_.]+"))throw new IllegalArgumentException();
  List<String> list=new ArrayList<>(Arrays.asList(s.split("_",-1)));
  if(add){if(!list.contains(FcmStatus.GOOGLE))list.add(FcmStatus.GOOGLE);}
  else list.remove(FcmStatus.GOOGLE);
  return String.join("_",list);
 }
 static String rules(String raw,List<String> apps){
  String s=value(raw);
  List<String> base=new ArrayList<>();
  Map<String,String> actions=new HashMap<>();
  boolean restricted=true;
  for(String section:s.split(";",-1)){
   if(section.startsWith(PREFIX)){
    for(String token:section.substring(PREFIX.length()).split("#",-1)){
     String[] pair=token.split("/",-1);
     if(pair.length!=2||!FcmGuard.PACKAGE.matcher(pair[0]).matches()||
       !(pair[1].equals(RECEIVE)||pair[1].endsWith(","+RECEIVE)))throw new IllegalArgumentException();
    }
    continue;
   }
   base.add(section);
   if(!section.startsWith("broadcastctrl:"))continue;
   String[] fields=section.split("#",-1);
   if(!fields[0].matches("broadcastctrl:(true|false)"))throw new IllegalArgumentException();
   restricted=fields[0].endsWith("true");
   for(int i=1;i<fields.length;i++){
    String[] pair=fields[i].split("/",-1);
    if(pair.length!=2||pair[1].isEmpty())throw new IllegalArgumentException();
    actions.put(pair[0],pair[1]);
   }
  }
  String old=String.join(";",base);
  if(!restricted)return old;
  StringJoiner overlay=new StringJoiner("#");
  for(String pkg:new TreeSet<>(apps)){
   if(!valid(pkg))throw new IllegalArgumentException();
   String prev=actions.getOrDefault(pkg,"");
   if(prev.equals("ALL")||Arrays.asList(prev.split(",")).contains(RECEIVE))continue;
   overlay.add(pkg+"/"+(prev.isEmpty()?"":prev+",")+RECEIVE);
  }
  return overlay.length()==0?old:old+(old.isEmpty()?"":";")+PREFIX+overlay;
 }
 static boolean valid(String pkg){
  return pkg.length()<=255 && FcmGuard.PACKAGE.matcher(pkg).matches()&&!pkg.equals(SELF)&&!pkg.equals(FcmStatus.GOOGLE);
 }
 static String read(FcmStatus.Query q,String key)throws Exception{
  return q.read(SETTINGS,"--user","0","get",GAME.equals(key)?"system":"global",key);
 }
 static boolean change(FcmStatus.Query q,String key,boolean enable,List<String> apps)throws Exception{
  String raw=read(q,key);
  String next=GAME.equals(key)?night(raw,enable):rules(raw,apps);
  if(value(raw).equals(next))return false;
  if(!raw.equals(read(q,key)))throw new IllegalStateException("Concurrent update");
  String ns=GAME.equals(key)?"system":"global";
  if(next.isEmpty())q.read(SETTINGS,"--user","0","delete",ns,key);
  else q.read(SETTINGS,"--user","0","put",ns,key,next);
  if(!next.equals(value(read(q,key))))throw new IllegalStateException("Write refused");
  return true;
 }
 // Only these fixed operations are exposed to the UI. No caller-supplied commands.
 static String control(FcmStatus.Query q,String request)throws Exception{
  if(request==null)return "Invalid request";
  String[] fields=request.split(":",-1);
  if(fields.length!=2||!valid(fields[1]))return "Invalid app";
  String pkg=fields[1],op=fields[0];
  if(!Arrays.asList("read","autoOn","autoOff","powerOn","powerOff").contains(op))return "Unknown action";
  if(!Arrays.asList(q.read(CMD,"package","list","packages","-3","--user","0",pkg).split("\\R")).contains("package:"+pkg))
   return "App unavailable in the main profile";
  if(!op.equals("read")&&FcmGuard.fixGuardRunning(q))return "Another FCM guard is running";
  if(op.startsWith("auto")){
   String mode=op.equals("autoOn")?"allow":"ignore";
   Map<String,String> prior=new LinkedHashMap<>();
   for(String code:new String[]{"10008","10053"}){
    String before=appOp(q,pkg,code);
    if(before.equals("unknown")){
     if(code.equals("10008"))return "Autostart unavailable";
     continue;
    }
    if(!before.equals(mode))prior.put(code,before);
   }
   List<String> attempted=new ArrayList<>();
   try{
    for(String code:prior.keySet()){
     attempted.add(code);
     setOp(q,pkg,code,mode);
    }
   }catch(Exception failed){
    Collections.reverse(attempted);
    boolean restored=true;
    for(String code:attempted)try{
     String current=appOp(q,pkg,code);
     if(current.equals(mode))setOp(q,pkg,code,prior.get(code));
     else if(!current.equals(prior.get(code)))restored=false;
    }catch(Exception ignored){restored=false;}
    return restored?"Autostart unchanged":"Check Autostart in HyperOS. Restore incomplete.";
   }
  }
  if(op.startsWith("power"))q.read(CMD,"deviceidle","whitelist",(op.equals("powerOn")?"+":"-")+pkg);
  String auto=appOp(q,pkg,"10008"),extra=appOp(q,pkg,"10053");
  if(!extra.equals("unknown")&&!extra.equals(auto))auto="mixed";
  String power=powerStatus(q.read(CMD,"deviceidle","whitelist"),pkg);
  if(op.startsWith("power")&&!power.equals(op.equals("powerOn")?"exempt":"optimised"))return "Battery change not verified";
  return "OK|"+auto+"|"+power;
 }
 static String powerStatus(String dump,String pkg){
  boolean readable=false;
  for(String line:dump.split("\\R")){
   String[] row=line.split(",");
   if(row.length<3||!row[0].matches("user|system|system-excidle"))continue;
   readable=true;
   if(row[1].equals(pkg)&&!row[0].equals("system-excidle"))return row[0].equals("user")?"exempt":"system";
  }
  return readable?"optimised":"unknown";
 }
 private static void setOp(FcmStatus.Query q,String pkg,String code,String mode)throws Exception{
  q.read(CMD,"appops","set","--user","0",pkg,code,mode);
  if(!appOp(q,pkg,code).equals(mode))throw new IllegalStateException("AppOp refused");
 }
 static String appOp(FcmStatus.Query q,String pkg,String code)throws Exception{
  String text=q.read(CMD,"appops","get","--user","0",pkg,code);
  if(text.contains("Bad operation")||text.contains("Exception")||text.contains("Unknown operation"))return "unknown";
  java.util.regex.Matcher m=java.util.regex.Pattern.compile(":\\s*(allow|ignore|default|deny|foreground)\\b").matcher(text);
  if(m.find())return m.group(1);
  return text.trim().startsWith("No operations")?"default":"unknown";
 }
}
