package app.hyperfix.android;

import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.widget.Button;
import android.widget.Switch;
import java.text.SimpleDateFormat;
import java.util.*;

// Keeps screenshots out of the camera folder (see Shots). The worker does the work: this is the
// switch, its state and the confirmed move of the screenshots already there.
final class ShotPanel {
 private static final String WANT="wantShots",SINCE="shotsSince";
 private final Main ui;
 private final SharedPreferences prefs;
 private final Switch keep;
 private final Button old;
 private String[] state;
 private String problem="";
 private boolean busy;

 ShotPanel(Main ui){
  this.ui=ui;prefs=Bridge.prefs(ui);
  keep=ui.option("Move new screenshots out of DCIM",null,this::flip);
  ui.label("HyperOS saves them in the camera folder, so Google Photos backs them up with your photos. Hyperfix moves them to Pictures/Screenshots. In Google Photos → Backup → Back up device folders, leave Screenshots off.",14,Main.SOFT);
  old=ui.button("Move existing screenshots…",this::confirmOld);
  sync();
 }
 static boolean wanted(Context c){return Bridge.prefs(c).getBoolean(WANT,false);}
 // Screenshots taken since the switch was turned on, including those made while Shizuku was stopped.
 static String request(Context c){return "on:"+Bridge.prefs(c).getLong(SINCE,System.currentTimeMillis());}
 // null when the worker cannot be read.
 void update(String value){
  if(busy)return;
  problem=value!=null && !value.matches("[01][|][0-9]+([|].*)?")?value:"";
  state=value==null || !problem.isEmpty()?null:value.split("[|]",-1);
  sync();
 }
 private boolean running(){return state!=null && state[0].equals("1") && state.length>=5;}
 private int waiting(){
  try{return state==null?0:Integer.parseInt(state[1]);}catch(RuntimeException e){return 0;}
 }
 private void sync(){
  boolean want=wanted(ui);
  if(!busy && keep.isChecked()!=want)keep.setChecked(want);
  boolean paused=PausePanel.paused(ui);
  keep.setEnabled(!busy&&!paused);
  String line;
  if(busy)line="Updating…";
  else if(paused)line=PausePanel.NOTE;
  else if(!problem.isEmpty())line=problem;
  else if(!want)line="Off. Files already moved stay in Pictures.";
  else if(!running())line="Waiting for the Shizuku service.";
  else if(!state[4].isEmpty())line=state[4];
  else line=state[2].equals("0")?"On. A new screenshot moves after about 3 seconds.":
    "On. "+state[2]+" moved since the service started, last "+new SimpleDateFormat("dd/MM HH:mm",Locale.UK).format(new Date(Long.parseLong(state[3])))+".";
  Main.info(keep,line);
  int n=waiting();
  old.setEnabled(!busy && n>0);
  old.setText(n>0?"Move existing screenshots ("+n+")…":"Move existing screenshots…");
 }
 // Home tile.
 void tile(Main.Tile t){
  if(!wanted(ui))t.set(Main.OFF,"Saved with camera photos",null);
  else if(!running())t.set(Main.WARN,"Not running","Waiting for the Shizuku service.");
  else if(!state[4].isEmpty())t.set(Main.WARN,"Needs attention",state[4]);
  else t.set(Main.OK,"Kept out of DCIM",state[2].equals("0")?null:state[2]+" moved");
 }
 private void flip(){
  boolean on=keep.isChecked();
  if(busy)return;
  if(PausePanel.guard(ui)){sync();return;}
  if(on && !Bridge.ready()){keep.setChecked(false);ui.toast("Authorise Shizuku first");return;}
  SharedPreferences.Editor e=prefs.edit().putBoolean(WANT,on);
  if(on)e.putLong(SINCE,System.currentTimeMillis());
  e.apply();
  Watch.sync(ui);
  run(on?request(ui):"off",r->update(r));
 }
 private void confirmOld(){
  int n=waiting();
  new AlertDialog.Builder(ui).setTitle("Move "+n+(n==1?" screenshot?":" screenshots?"))
   .setMessage("From DCIM/Screenshots to Pictures/Screenshots. Dates are kept.\n\nCopies already backed up stay in Google Photos. Hyperfix does not move the files back.")
   .setNegativeButton("Cancel",null)
   .setPositiveButton("Move",(d,w)->run("old",r->{
     String[] p=r.split("[|]",-1);
     if(p.length<3){ui.toast(r);return;}
     ui.toast(p[2].isEmpty()?p[0]+" moved":p[0]+" moved · "+p[2]);
     if(state!=null)state[1]=p[1];
     sync();
    })).show();
 }
 private void run(String request,java.util.function.Consumer<String> done){
  if(busy)return;
  busy=true;sync();
  Context a=ui.getApplicationContext();
  new Thread(()->{
   String r;
   // Turning it off must not start a worker only to stop it.
   try{synchronized(PauseControl.LOCK){r=request.startsWith("on:")&&PausePanel.paused(a)?"0|0":request.equals("off") && !Bridge.peek(a,35,"0|").startsWith("1|")?"0|0":Bridge.execute(a,35,request);}}
   catch(Exception e){r="Check Shizuku and try again.";}
   final String result=r;
   ui.runOnUiThread(()->{
    busy=false;
    if(ui.isDestroyed())return;
    if(result.matches("[0-9]+[|].*"))done.accept(result);else ui.toast(result);
    sync();
   });
  },"Hyperfix-shots").start();
 }
}
