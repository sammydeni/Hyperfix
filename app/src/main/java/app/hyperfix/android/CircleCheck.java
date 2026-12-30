package app.hyperfix.android;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

// Read-only Circle to Search diagnosis from facts collected by CirclePanel.
// Pure Java: no Android classes, so it runs in tests/CircleTest.java on simulated facts.
final class CircleCheck {
 static final String GOOGLE_PACKAGE="com.google.android.googlequicksearchbox";
 // Same component PowerShortcut expects for the assistant and the voice interaction service.
 static final String GOOGLE_SERVICE=GOOGLE_PACKAGE+"/com.google.android.voiceinteraction.GsaVoiceInteractionService";
 private static final Pattern PLAIN=Pattern.compile("[A-Za-z0-9_.:/$-]{1,120}");

 enum Level {OK,WARN,ERROR,UNKNOWN}

 // null = could not be read. Never fill from guesses.
 static final class Facts {
  Boolean googleInstalled,googleEnabled;
  String assistant,voiceService;   // Settings.Secure "assistant" and "voice_interaction_service"
  Boolean shizukuRunning,shizukuAuthorised;
  boolean paused;
  Boolean listener;                // continuous listening on
  String single,twice,hold;        // KeyActions ids chosen in the app
  String clickMiAiKey;             // Settings.System click_mi_ai_key
 }

 static final class Row {
  final String title,detail;final Level level;
  Row(String title,Level level,String detail){this.title=title;this.level=level;this.detail=detail;}
 }

 static final class Report {
  final List<Row> rows=new ArrayList<>();
  Level verdict=Level.OK;
  // True when the Google assistant selection looks lost or incomplete (typical after an OTA).
  boolean reselectGoogle;
  String headline;
  String text(){
   StringBuilder b=new StringBuilder(headline);
   for(Row r:rows)b.append('\n').append(mark(r.level)).append(' ').append(r.title).append(" · ").append(r.detail);
   return b.toString();
  }
 }

 static String mark(Level l){
  switch(l){case OK:return "✓";case WARN:return "!";case ERROR:return "✗";default:return "?";}
 }

 // Settings values are shown only when they look like plain identifiers.
 static String clean(String v){return v!=null && PLAIN.matcher(v).matches()?v:"(unrecognised value)";}
 static boolean empty(String v){return v==null || v.isEmpty() || v.equals("null") || v.equals("none");}
 private static String packageOf(String component){
  int i=component.indexOf('/');return i<0?component:component.substring(0,i);
 }

 static Report evaluate(Facts f){
  Report r=new Report();
  // 1. Google app
  if(f.googleInstalled==null)r.rows.add(new Row("Google app",Level.UNKNOWN,"Not readable"));
  else if(!f.googleInstalled)r.rows.add(new Row("Google app",Level.ERROR,"Not installed · install or update Google in Play Store"));
  else if(Boolean.FALSE.equals(f.googleEnabled))r.rows.add(new Row("Google app",Level.ERROR,"Installed but disabled"));
  else r.rows.add(new Row("Google app",Level.OK,"Installed and enabled"));

  // 2. Digital assistant app and voice interaction service
  boolean assistantGoogle=GOOGLE_SERVICE.equals(f.assistant),serviceGoogle=GOOGLE_SERVICE.equals(f.voiceService);
  if(f.assistant==null && f.voiceService==null)
   r.rows.add(new Row("Digital assistant app",Level.UNKNOWN,"Not readable"));
  else if(assistantGoogle && serviceGoogle)
   r.rows.add(new Row("Digital assistant app",Level.OK,"Google"));
  else if(empty(f.assistant) && empty(f.voiceService)){
   r.reselectGoogle=true;
   r.rows.add(new Row("Digital assistant app",Level.ERROR,"None selected · typical after an OTA"));
  }else if(assistantGoogle!=serviceGoogle){
   r.reselectGoogle=true;
   r.rows.add(new Row("Digital assistant app",Level.ERROR,"Incomplete · assistant "+(empty(f.assistant)?"empty":packageOf(clean(f.assistant)))
     +", voice service "+(empty(f.voiceService)?"empty":packageOf(clean(f.voiceService)))));
  }else{
   r.reselectGoogle=true;
   r.rows.add(new Row("Digital assistant app",Level.ERROR,"Another app · "+packageOf(clean(f.assistant))));
  }

  // 3. Shizuku
  if(f.shizukuRunning==null || f.shizukuAuthorised==null)r.rows.add(new Row("Shizuku",Level.UNKNOWN,"Not readable"));
  else if(!f.shizukuRunning)r.rows.add(new Row("Shizuku",Level.ERROR,"Not running · start Shizuku"));
  else if(!f.shizukuAuthorised)r.rows.add(new Row("Shizuku",Level.ERROR,"Running but Hyperfix is not authorised"));
  else r.rows.add(new Row("Shizuku",Level.OK,"Running and authorised"));

  // 4. Listener (the worker reads the button)
  boolean shizukuOk=Boolean.TRUE.equals(f.shizukuRunning) && Boolean.TRUE.equals(f.shizukuAuthorised);
  if(f.paused)r.rows.add(new Row("Listener",Level.WARN,"Off · turn Hyperfix on from Home"));
  else if(!shizukuOk)r.rows.add(new Row("Listener",Level.UNKNOWN,"Needs Shizuku"));
  else if(f.listener==null)r.rows.add(new Row("Listener",Level.UNKNOWN,"Worker did not answer"));
  else if(f.listener)r.rows.add(new Row("Listener",Level.OK,"Continuous listening is on"));
  else r.rows.add(new Row("Listener",Level.ERROR,"Continuous listening is off · the AI key does nothing"));

  // 5. Assigned action
  List<String> gestures=new ArrayList<>();
  if("circle".equals(f.single))gestures.add("single press");
  if("circle".equals(f.twice))gestures.add("double press");
  if("circle".equals(f.hold))gestures.add("long press");
  if(f.single==null && f.twice==null && f.hold==null)r.rows.add(new Row("Assigned action",Level.UNKNOWN,"Not readable"));
  else if(gestures.isEmpty())r.rows.add(new Row("Assigned action",Level.WARN,"No gesture is set to Circle to Search"));
  else r.rows.add(new Row("Assigned action",Level.OK,"Circle to Search on "+String.join(" and ",gestures)));

  // 6. HyperOS own single-click rule: if it is not none, HyperOS also acts on the same press.
  if(f.clickMiAiKey==null)r.rows.add(new Row("HyperOS click rule",Level.UNKNOWN,"click_mi_ai_key not readable"));
  else if(f.clickMiAiKey.equals("none"))r.rows.add(new Row("HyperOS click rule",Level.OK,"click_mi_ai_key is none · no conflict"));
  else if(f.clickMiAiKey.isEmpty() || f.clickMiAiKey.equals("null"))
   r.rows.add(new Row("HyperOS click rule",Level.UNKNOWN,"click_mi_ai_key is not set · HyperOS may use its default"));
  else r.rows.add(new Row("HyperOS click rule",Level.WARN,"Conflict · click_mi_ai_key is "+clean(f.clickMiAiKey)+", HyperOS may act on the same press"));

  boolean error=false,warn=false,unknown=false;
  for(Row row:r.rows){
   if(row.level==Level.ERROR)error=true;
   else if(row.level==Level.WARN)warn=true;
   else if(row.level==Level.UNKNOWN)unknown=true;
  }
  r.verdict=error?Level.ERROR:warn?Level.WARN:unknown?Level.UNKNOWN:Level.OK;
  r.headline=error?(r.reselectGoogle?"Circle to Search needs repair · reselect Google":"Circle to Search needs repair")
    :warn?"Review the highlighted settings"
    :unknown?"Circle to Search · some checks could not be read"
    :"Checks passed · confirm with a real press";
  return r;
 }

 // Steps shown after an OTA. Reselecting forces Android to bind the voice interaction service again.
 static final String[] OTA_STEPS={
  "Open Settings and search for Digital assistant app.",
  "If Google is already shown, choose None or another app first, then choose Google again and confirm.",
  "Enable Use screenshot or Use screen context if the page offers it.",
  "Open the Google app once and finish any setup it shows.",
  "Return to Hyperfix and tap Check again."
 };

 static final String TEST_LIMIT="This sends the same request the AI key would send, through the Shizuku worker. "
   +"A reply such as \"Circle to Search requested\" only means Android accepted the request. "
   +"It does not prove that Google's overlay appeared, and it does not test the physical button. "
   +"Look at the screen, then press the real AI key once to confirm.";
}
