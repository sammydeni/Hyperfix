package app.hyperfix.android;

import app.hyperfix.android.CircleCheck.*;

// Circle to Search diagnosis on simulated facts. No device involved.
class CircleTest {
 static void ok(boolean c,String what){if(!c)throw new AssertionError(what);}
 static Facts good(){
  Facts f=new Facts();
  f.googleInstalled=true;f.googleEnabled=true;
  f.assistant=CircleCheck.GOOGLE_SERVICE;f.voiceService=CircleCheck.GOOGLE_SERVICE;
  f.shizukuRunning=true;f.shizukuAuthorised=true;f.listener=true;
  f.single="circle";f.twice="camera";f.hold="system";f.clickMiAiKey="none";
  return f;
 }
 static Level level(CircleCheck.Report r,String title){
  for(Row row:r.rows)if(row.title.equals(title))return row.level;
  throw new AssertionError("Riga mancante "+title);
 }
 static String detail(CircleCheck.Report r,String title){
  for(Row row:r.rows)if(row.title.equals(title))return row.detail;
  throw new AssertionError("Riga mancante "+title);
 }

 static void run(){
  CircleCheck.Report r=CircleCheck.evaluate(good());
  ok(r.verdict==Level.OK && !r.reselectGoogle && r.rows.size()==6,"Tutto corretto");
  ok(r.headline.contains("confirm with a real press"),"Esito prudente");

  // After an OTA the assistant selection is empty.
  Facts f=good();f.assistant="";f.voiceService=null;
  r=CircleCheck.evaluate(f);
  ok(r.verdict==Level.ERROR && r.reselectGoogle && level(r,"Digital assistant app")==Level.ERROR,"Assistente vuoto");
  f=good();f.assistant="null";f.voiceService="null";
  ok(CircleCheck.evaluate(f).reselectGoogle,"Valore null");

  // Half-applied selection and another assistant.
  f=good();f.voiceService="";
  r=CircleCheck.evaluate(f);
  ok(r.reselectGoogle && detail(r,"Digital assistant app").contains("Incomplete"),"Selezione incompleta");
  f=good();f.assistant="com.other.app/.Svc";f.voiceService="com.other.app/.Svc";
  r=CircleCheck.evaluate(f);
  ok(r.reselectGoogle && detail(r,"Digital assistant app").contains("com.other.app"),"Altro assistente");

  // Unreadable settings are unknown, never an error or success.
  f=good();f.assistant=null;f.voiceService=null;f.clickMiAiKey=null;f.googleInstalled=null;
  r=CircleCheck.evaluate(f);
  ok(level(r,"Digital assistant app")==Level.UNKNOWN && level(r,"HyperOS click rule")==Level.UNKNOWN
    && level(r,"Google app")==Level.UNKNOWN && r.verdict==Level.UNKNOWN && !r.reselectGoogle,"Letture mancanti");

  // Google app.
  f=good();f.googleInstalled=false;
  ok(level(CircleCheck.evaluate(f),"Google app")==Level.ERROR,"Google assente");
  f=good();f.googleEnabled=false;
  ok(level(CircleCheck.evaluate(f),"Google app")==Level.ERROR,"Google disattivata");

  // Shizuku and listener.
  f=good();f.shizukuRunning=false;f.shizukuAuthorised=false;f.listener=null;
  r=CircleCheck.evaluate(f);
  ok(level(r,"Shizuku")==Level.ERROR && level(r,"Listener")==Level.UNKNOWN && r.verdict==Level.ERROR,"Shizuku fermo");
  f=good();f.shizukuAuthorised=false;
  ok(detail(CircleCheck.evaluate(f),"Shizuku").contains("not authorised"),"Shizuku non autorizzato");
  f=good();f.listener=false;
  ok(level(CircleCheck.evaluate(f),"Listener")==Level.ERROR,"Ascolto spento");
  f.paused=true;ok(level(CircleCheck.evaluate(f),"Listener")==Level.WARN,"Pausa manuale");f.paused=false;
  f=good();f.listener=null;
  ok(level(CircleCheck.evaluate(f),"Listener")==Level.UNKNOWN,"Worker muto");

  // Assigned action.
  f=good();f.single="torch";
  r=CircleCheck.evaluate(f);
  ok(level(r,"Assigned action")==Level.WARN && r.verdict==Level.WARN,"Nessun gesto circle");
  f=good();f.single="camera";f.twice="circle";f.hold="circle";
  ok(detail(CircleCheck.evaluate(f),"Assigned action").equals("Circle to Search on double press and long press"),"Più gesti");

  // Conflict with the HyperOS click rule.
  f=good();f.clickMiAiKey="launch_voice_assistant";
  r=CircleCheck.evaluate(f);
  ok(level(r,"HyperOS click rule")==Level.WARN && detail(r,"HyperOS click rule").contains("launch_voice_assistant"),"Conflitto click");
  f=good();f.clickMiAiKey="a b; rm -rf";
  ok(detail(CircleCheck.evaluate(f),"HyperOS click rule").contains("(unrecognised value)"),"Valore non mostrato");
  f=good();f.clickMiAiKey="null";
  ok(level(CircleCheck.evaluate(f),"HyperOS click rule")==Level.UNKNOWN,"Click non impostato");

  // CircleCheck.Report text carries every row and the headline.
  f=good();f.listener=false;
  String t=CircleCheck.evaluate(f).text();
  ok(t.startsWith("Circle to Search needs repair") && t.contains("✗ Listener") && t.contains("✓ Shizuku"),"Testo rapporto");
  ok(CircleCheck.OTA_STEPS.length==5 && CircleCheck.TEST_LIMIT.contains("does not prove"),"Guida e limite");
 }
}
