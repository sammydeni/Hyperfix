package app.hyperfix.android;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;

final class PowerPanel {
 private final Main ui;
 private final PowerShortcut shortcut;
 private final SharedPreferences prefs;
 private final String backup,title;
 private PowerPanel(Main ui,PowerShortcut shortcut){
  this.ui=ui;this.shortcut=shortcut;prefs=Bridge.prefs(ui);
  backup="powerBackup."+shortcut.name();
  title=shortcut==PowerShortcut.GEMINI?"Hold 0.5 s · Gemini":"Double press · Google Wallet";
 }
 static void open(Main ui,PowerShortcut shortcut){
  if(android.os.Process.myUid()>=100000){ui.toast("Use the main profile.");return;}
  new PowerPanel(ui,shortcut).run("",null);
 }
 private void run(String operation,String save){
  new Thread(()->{
   try{
    // Persist before writing so even a process restart leaves a recovery option.
    if(save!=null && !prefs.edit().putString(backup,save).commit()){
     message("Could not save the previous shortcut.");return;
    }
    String result=Bridge.execute(ui,32,shortcut.name()+operation);
    if(operation.isEmpty() && result.matches("[a-zA-Z0-9_]{1,80}:[01]{2}")){
     String[] parts=result.split(":");
     ui.runOnUiThread(()->{if(!ui.isDestroyed()&&!ui.isFinishing())show(parts[0],parts[1]);});
    }else if("OK".equals(result)){
     if(operation.startsWith(":restore:"))prefs.edit().remove(backup).apply();
     message(operation.equals(":disable")?"Shortcut disabled":
       operation.startsWith(":restore:")?"Shortcut restored":"Shortcut enabled");
    }else message(result);
   }catch(Exception e){message("Check Shizuku and try again.");}
  },"Hyperfix-power").start();
 }
 private void message(String text){ui.runOnUiThread(()->{if(!ui.isDestroyed())ui.toast(text);});}
 private void show(String current,String flags){
  boolean gemini=shortcut==PowerShortcut.GEMINI,configured=current.equals(shortcut.target);
  String old=prefs.getString(backup,"");
  boolean restore=configured && PowerShortcut.known(old) && !old.equals(current) && !old.equals("none");
  boolean apply=!configured && PowerShortcut.known(current) && shortcut.ready(flags);
  boolean disabled=current.equals("none");
  String text=configured?"Shortcut enabled in HyperOS":disabled?"Shortcut disabled in HyperOS":"Current shortcut · "+current;
  boolean first=flags.charAt(0)=='1',second=flags.charAt(1)=='1';
  if(gemini){
   text+="\n\nGoogle assistant service · "+(first?"Detected":"Check selection")
     +"\nGoogle voice input · "+(second?"Detected":"Check selection")
     +"\n\nSelect Google under Digital assistant app and Speech Recognition & Synthesis from Google under Voice input. Choose Gemini in Google. This shortcut uses the selected Google assistant.";
  }else{
   text+="\n\nGoogle Wallet · "+(first?"Enabled":"Install or enable")
     +"\nGoogle NFC payment service · "+(second?"Selected":"Not detected")
     +"\n\nFor payments, check Settings → More connectivity options → NFC → Contactless payment. Opening Wallet does not change your payment app.";
  }
  if(!PowerShortcut.known(current))text+="\n\nUnrecognized shortcut. No changes available.";
  AlertDialog.Builder b=new AlertDialog.Builder(ui).setTitle(title).setMessage(text).setNegativeButton("Close",null);
  if(restore)b.setNeutralButton("Restore…",(d,w)->confirm("Restore",current,old,":restore:"+old,null));
  else if(gemini && !configured)b.setNeutralButton("Assistant settings",(d,w)->{
   try{ui.startActivity(new Intent("android.settings.VOICE_INPUT_SETTINGS"));}
   catch(Exception e){ui.toast("Open Settings → Apps → Default apps → Assist & voice input.");}
  });
  if(configured)b.setPositiveButton("Disable…",(d,w)->confirm("Disable",current,"none",":disable",null));
  else if(apply)b.setPositiveButton("Enable…",(d,w)->confirm("Enable",current,shortcut.target,
    ":apply:"+current,disabled?null:current));
  b.show();
 }
 private void confirm(String action,String current,String next,String operation,String save){
  new AlertDialog.Builder(ui).setTitle(title)
   .setMessage(action+" this Power shortcut?\n\n"+current+" → "+("null".equals(next)?"System default":next)
     +"\n\nYour assistant and payment app stay unchanged.")
   .setNegativeButton("Cancel",null).setPositiveButton(action,(dialog,which)->run(operation,save)).show();
 }
}
