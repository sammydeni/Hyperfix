package app.hyperfix.android;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.concurrent.atomic.AtomicBoolean;

// Circle to Search diagnosis and guided repair. Everything here is read-only: PackageManager,
// Settings.Secure / Settings.System reads and Shizuku status. The only action is the manual test,
// which sends the same validated operation 21 "circle" the AI key would send.
final class CirclePanel {
 private static final AtomicBoolean checking=new AtomicBoolean(),testing=new AtomicBoolean();
 private final Main ui;
 private final LinearLayout rows;
 private final TextView headline;
 private AlertDialog dialog;
 private CircleCheck.Report last;

 static void open(Main ui){new CirclePanel(ui).show();}

 private CirclePanel(Main ui){
  this.ui=ui;
  rows=new LinearLayout(ui);rows.setOrientation(LinearLayout.VERTICAL);
  headline=ui.tv("Checking…",17,Main.WHITE);
 }

 private void show(){
  LinearLayout body=new LinearLayout(ui);body.setOrientation(LinearLayout.VERTICAL);
  body.setPadding(ui.dp(22),ui.dp(8),ui.dp(22),ui.dp(8));
  headline.setPadding(0,0,0,ui.dp(8));
  body.addView(headline);
  body.addView(rows);
  body.addView(heading("After an OTA or update"));
  StringBuilder steps=new StringBuilder();
  for(int i=0;i<CircleCheck.OTA_STEPS.length;i++)steps.append(i+1).append(". ").append(CircleCheck.OTA_STEPS[i]).append(i<CircleCheck.OTA_STEPS.length-1?"\n":"");
  TextView guide=ui.tv(steps.toString(),14,Main.SOFT);guide.setPadding(0,ui.dp(2),0,ui.dp(6));
  body.addView(guide);
  body.addView(action("Open assistant settings",this::openSettings));
  body.addView(action("Check again",this::refresh));
  body.addView(heading("Safe manual test"));
  TextView limit=ui.tv(CircleCheck.TEST_LIMIT,14,Main.SOFT);limit.setPadding(0,ui.dp(2),0,ui.dp(6));
  body.addView(limit);
  body.addView(action("Test Circle to Search",this::confirmTest));
  ScrollView scroll=new ScrollView(ui);scroll.addView(body);
  dialog=new AlertDialog.Builder(ui).setTitle("Circle to Search").setView(scroll)
    .setNeutralButton("Copy report",null).setPositiveButton("Close",null).create();
  dialog.show();
  // Keep the dialog open when copying.
  dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v->{
   if(last==null){ui.toast("Check not finished.");return;}
   android.content.ClipboardManager cm=(android.content.ClipboardManager)ui.getSystemService(Context.CLIPBOARD_SERVICE);
   if(cm!=null){cm.setPrimaryClip(android.content.ClipData.newPlainText("Circle to Search",last.text()));ui.toast("Report copied");}
  });
  refresh();
 }

 private TextView heading(String text){
  TextView v=ui.tv(text,15,Main.MINT);v.setTypeface(null,android.graphics.Typeface.BOLD);v.setPadding(0,ui.dp(14),0,ui.dp(2));
  return v;
 }
 private Button action(String text,Runnable run){
  Button b=ui.makeButton(text);
  b.setOnClickListener(v->run.run());
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,ui.dp(4),0,ui.dp(2));
  b.setLayoutParams(lp);
  return b;
 }
 private boolean alive(){return dialog!=null && dialog.isShowing() && !ui.isDestroyed() && !ui.isFinishing();}

 // Reads on a worker thread (Shizuku status may wait for the binder), result on the UI thread.
 private void refresh(){
  if(!checking.compareAndSet(false,true)){ui.toast("Check already running.");return;}
  headline.setText("Checking…");
  Context a=ui.getApplicationContext();
  KeyActions.Config config=ui.keyConfig();
  new Thread(()->{
   CircleCheck.Report r;
   try{r=CircleCheck.evaluate(collect(a,config));}
   catch(Throwable e){r=null;}
   final CircleCheck.Report report=r;
   ui.runOnUiThread(()->{
    checking.set(false);
    if(!alive())return;
    if(report==null){headline.setText("Check failed · try again");return;}
    last=report;render(report);
   });
  },"Hyperfix-circle-check").start();
 }

 private static CircleCheck.Facts collect(Context a,KeyActions.Config config){
  CircleCheck.Facts f=new CircleCheck.Facts();
  try{
   ApplicationInfo info=a.getPackageManager().getApplicationInfo(CircleCheck.GOOGLE_PACKAGE,0);
   f.googleInstalled=true;f.googleEnabled=info.enabled;
  }catch(PackageManager.NameNotFoundException missing){f.googleInstalled=false;
  }catch(Exception unreadable){}
  // A missing value reads as null: report it as an empty selection, not as an unreadable one.
  try{
   f.assistant=orEmpty(Settings.Secure.getString(a.getContentResolver(),"assistant"));
   f.voiceService=orEmpty(Settings.Secure.getString(a.getContentResolver(),"voice_interaction_service"));
  }catch(Exception unreadable){f.assistant=null;f.voiceService=null;}
  try{f.clickMiAiKey=orEmpty(Settings.System.getString(a.getContentResolver(),"click_mi_ai_key"));}
  catch(Exception unreadable){f.clickMiAiKey=null;}
  try{
   f.shizukuRunning=Bridge.running();
   f.shizukuAuthorised=Bridge.ready();
   if(f.shizukuAuthorised){
    String s=Bridge.peek(a,12,"0|","?");
    f.listener=s.startsWith("1|")?Boolean.TRUE:s.startsWith("0|")?Boolean.FALSE:null;
   }
  }catch(Throwable unreadable){f.shizukuRunning=null;f.shizukuAuthorised=null;f.listener=null;}
  f.paused=PausePanel.paused(a);
  f.single=config.single;f.twice=config.twice;f.hold=config.hold;
  return f;
 }
 private static String orEmpty(String v){return v==null?"":v;}

 private static int colour(CircleCheck.Level l){
  switch(l){case OK:return Main.OK;case WARN:return Main.WARN;case ERROR:return Main.ERR;default:return Main.OFF;}
 }
 private void render(CircleCheck.Report r){
  headline.setText(r.headline);headline.setTextColor(colour(r.verdict));
  rows.removeAllViews();
  for(CircleCheck.Row row:r.rows){
   LinearLayout line=new LinearLayout(ui);line.setOrientation(LinearLayout.HORIZONTAL);line.setGravity(Gravity.TOP);
   line.setPadding(0,ui.dp(5),0,ui.dp(5));
   TextView mark=ui.tv(CircleCheck.mark(row.level),16,colour(row.level));mark.setGravity(Gravity.CENTER_HORIZONTAL);
   line.addView(mark,new LinearLayout.LayoutParams(ui.dp(24),-2));
   LinearLayout text=new LinearLayout(ui);text.setOrientation(LinearLayout.VERTICAL);text.setPadding(ui.dp(8),0,0,0);
   text.addView(ui.tv(row.title,15,Main.WHITE));
   text.addView(ui.tv(row.detail,14,Main.SOFT));
   line.addView(text,new LinearLayout.LayoutParams(0,-2,1));
   rows.addView(line);
  }
 }

 // Opens the system page where the digital assistant is chosen. Nothing is changed from here.
 private void openSettings(){
  String[] actions={Settings.ACTION_VOICE_INPUT_SETTINGS,Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS,Settings.ACTION_SETTINGS};
  for(String action:actions){
   try{ui.startActivity(new Intent(action));return;}catch(Exception unavailable){}
  }
  ui.toast("Open Settings and search for Digital assistant app.");
 }

 private void confirmTest(){
  try{if(!Bridge.ready()){ui.toast("Authorise Shizuku first.");return;}}catch(Throwable e){ui.toast("Authorise Shizuku first.");return;}
  new AlertDialog.Builder(ui).setTitle("Test Circle to Search")
   .setMessage("The request is sent 5 seconds after you tap Start. Go to the Home screen or another normal page first, so Google captures that page and not this one.\n\n"+CircleCheck.TEST_LIMIT)
   .setNegativeButton("Cancel",null).setPositiveButton("Start",(d,w)->runTest()).show();
 }

 private void runTest(){
  if(!testing.compareAndSet(false,true)){ui.toast("Test already running.");return;}
  Context a=ui.getApplicationContext();
  ui.toast("Sending in 5 seconds. Go to a normal page now.");
  new Thread(()->{
   String r;
   try{
    Thread.sleep(5000);
    if(a.getSystemService(android.app.KeyguardManager.class).isKeyguardLocked()||!a.getSystemService(android.os.PowerManager.class).isInteractive())r="!Test cancelled · screen locked.";
    else r=Bridge.execute(a,21,"circle");
   }catch(Exception e){r="Cannot connect to Shizuku.";}
   finally{testing.set(false);}
   final String m=r==null?"":r.startsWith("!")?r.substring(1):r;
   // Toast on the application context: the dialog or the activity may be gone by now.
   ui.runOnUiThread(()->{if(!m.isEmpty())android.widget.Toast.makeText(a,m+" Check the screen.",android.widget.Toast.LENGTH_LONG).show();});
  },"Hyperfix-circle-test").start();
 }
}
