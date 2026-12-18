package app.hyperfix.android;

import java.util.Arrays;
import java.util.List;

// HyperOS owns the gestures. Never listen to Power or change assistant/payment roles.
enum PowerShortcut {
 GEMINI("long_press_power_key","launch_google_search"),
 WALLET("double_click_power_key","launch_QAW_wallet");

 final String key,target;
 PowerShortcut(String key,String target){this.key=key;this.target=target;}
 private static final String SETTINGS="/system/bin/settings";
 private static final String GOOGLE="com.google.android.googlequicksearchbox/com.google.android.voiceinteraction.GsaVoiceInteractionService";
 private static final List<String> PRESETS=Arrays.asList("null","none","launch_camera","launch_voice_assistant",
   "launch_google_search","launch_QAW_wallet","launch_wallet","turn_on_torch","launch_smarthome");
 static boolean known(String value){return PRESETS.contains(value);}
 private static String secure(FcmStatus.Query q,String key)throws Exception{
  return q.read(SETTINGS,"--user","0","get","secure",key).trim();
 }
 private String current(FcmStatus.Query q)throws Exception{
  return q.read(SETTINGS,"--user","0","get","system",key).trim();
 }
 private String requirements(FcmStatus.Query q)throws Exception{
  if(this==WALLET){
   boolean installed=q.read("/system/bin/pm","list","packages","-e","--user","0","com.google.android.apps.walletnfcrel")
     .trim().equals("package:com.google.android.apps.walletnfcrel");
   boolean nfc=secure(q,"nfc_payment_default_component").startsWith("com.google.android.gms/com.google.android.gms.tapandpay.");
   return (installed?"1":"0")+(nfc?"1":"0");
  }
  boolean assistant=GOOGLE.equals(secure(q,"assistant")) && GOOGLE.equals(secure(q,"voice_interaction_service"));
  boolean speech=secure(q,"voice_recognition_service").startsWith("com.google.android.tts/");
  return (assistant?"1":"0")+(speech?"1":"0");
 }
 boolean ready(String flags){return flags.equals("11") || (this==WALLET && flags.equals("10"));}
 static synchronized String handle(FcmStatus.Query q,String request)throws Exception{
  if(request==null)return "Invalid request";
  String[] p=request.split(":",-1);
  PowerShortcut s="GEMINI".equals(p[0])?GEMINI:"WALLET".equals(p[0])?WALLET:null;
  if(s==null)return "Invalid request";
  if(p.length==1){
   String value=s.current(q);
   if(!value.matches("[a-zA-Z0-9_]{1,80}"))return "Could not read the shortcut.";
   return value+":"+s.requirements(q);
  }
  if(p.length==2 && p[1].equals("disable")){
   if(!s.current(q).equals(s.target))return "Shortcut changed. Check again.";
   return s.write(q,"none");
  }
  if(p.length!=3 || !known(p[2]) || s.target.equals(p[2]))return "Invalid request";
  boolean apply=p[1].equals("apply");
  if(!apply && !p[1].equals("restore"))return "Invalid request";
  if(apply && !s.ready(s.requirements(q)))return "Check the prerequisites again.";
  if(!s.current(q).equals(apply?p[2]:s.target))return "Shortcut changed. Check again.";
  return s.write(q,apply?s.target:p[2]);
 }
 private String write(FcmStatus.Query q,String next)throws Exception{
  if(next.equals("null"))q.read(SETTINGS,"--user","0","delete","system",key);
  else q.read(SETTINGS,"--user","0","put","system",key,next);
  return next.equals(current(q))?"OK":"Could not verify the shortcut.";
 }
}
