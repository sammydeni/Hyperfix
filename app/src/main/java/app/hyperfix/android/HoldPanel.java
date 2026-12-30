package app.hyperfix.android;

import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.widget.TextView;

// Assignments are app preferences. Changing the native gesture is a separate, confirmed operation.
final class HoldPanel {
 private static final String ORIGINAL="originalAiLongPress";
 private final Main ui;
 private final SharedPreferences prefs;
 private final TextView policy;
 private boolean busy;
 HoldPanel(Main ui){
  this.ui=ui;prefs=Bridge.prefs(ui);
  policy=ui.item("OS","HyperOS long press",this::review);
 }
 private boolean saved(){return AiMapping.ORIGINAL.equals(prefs.getString(ORIGINAL,""));}
 private boolean system(){return "system".equals(ui.keyConfig().hold);}
 void refresh(){
  String state=null;
  try{state=android.provider.Settings.System.getString(ui.getContentResolver(),AiMapping.KEY);}catch(Exception ignored){}
  display(state);
 }
 private void display(String state){
  boolean free=AiMapping.FREE.equals(state);
  String text=free?(system()?(saved()?"Restore Do Not Disturb shortcut":"None in HyperOS"):"Available · Hold 300 ms"):
    AiMapping.ORIGINAL.equals(state)?(system()?"Do Not Disturb":"Conflict · Tap to release shortcut"):"Tap to check with Shizuku";
  policy.setText(text);
  policy.setTextColor((!system()&&!free)||(system()&&free&&saved())?Main.WARN:Main.MINT);
 }
 void review(){query("read");}
 private void query(String op){
  if(busy)return;
  if(android.os.Process.myUid()>=100000){ui.toast("Use the main profile.");return;}
  busy=true;
  new Thread(()->{
   String result;
   try{
    if(op.equals("release")&&!prefs.edit().putString(ORIGINAL,AiMapping.ORIGINAL).commit())
     throw new IllegalStateException();
    result=Bridge.execute(ui,33,op);
    if(op.equals("restore")&&AiMapping.ORIGINAL.equals(result))prefs.edit().remove(ORIGINAL).apply();
   }catch(Exception e){result="Check Shizuku and try again.";}
   String response=result;
   ui.runOnUiThread(()->{
    busy=false;
    if(!ui.isDestroyed()&&!ui.isFinishing())finish(op,response);
   });
  },"Hyperfix-hold").start();
 }
 private void finish(String op,String state){
  display(state);
  boolean free=AiMapping.FREE.equals(state);
  if(!free&&!AiMapping.ORIGINAL.equals(state)){
   ui.toast("Cannot verify AI shortcut. Check Shizuku and HyperOS → AI button.");return;
  }
  if(!op.equals("read")){ui.toast(free?"HyperOS shortcut disabled":"HyperOS shortcut restored");return;}
  boolean restore=system();
  if(restore && (!free||!saved())){ui.toast("HyperOS controls the long press.");return;}
  if(!restore && free){ui.toast("Ready for Continuous listening.");return;}
  new AlertDialog.Builder(ui).setTitle(restore?"Restore HyperOS long press?":"Use long press in Hyperfix?")
   .setMessage(restore?"Restore the original Do Not Disturb shortcut on the AI button?":
    "HyperOS currently runs Do Not Disturb. Set only AI button → Long press to None? This stays in effect even if listening stops. Choose System default to restore it. Your Do Not Disturb schedule stays unchanged.")
   .setNegativeButton("Cancel",null).setPositiveButton(restore?"Restore":"Set to None",(d,w)->{
    if(system()==restore)query(restore?"restore":"release");
   }).show();
 }
}
