package app.hyperfix.android;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

// One switch for everything: Hyperfix listeners, Shizuku+ and debugging. Used by Home, the Quick
// Settings tile and the notification. Runs on the same thread as AutoStop, so they never overlap.
final class OffSwitch {
 private static final String FULL="offFull",RESULT="offResult";
 private static volatile String busy="";
 private OffSwitch(){}
 // "" when idle.
 static String busy(){return busy;}
 static void busy(Context c,String text){busy=text;OffTile.refresh(c);}
 // Off means Shizuku+ and debugging too, unless the user limited it to the listeners.
 static boolean full(Context c){return Bridge.prefs(c).getBoolean(FULL,true);}
 static void full(Context c,boolean on){Bridge.prefs(c).edit().putBoolean(FULL,on).apply();}
 // Why the last change did not complete, or "".
 static String problem(Context c){return Bridge.prefs(c).getString(RESULT,"");}

 static void flip(Context c,boolean on){
  if(!busy.isEmpty())return;
  Context a=c.getApplicationContext();
  busy(a,on?"Turning on…":"Turning off…");
  AutoStop.worker().post(()->{
   String r;
   try{r=on?on(a):off(a);}
   catch(Exception e){r="Could not finish. Check Shizuku+ and try again.";}
   Bridge.prefs(a).edit().putString(RESULT,r).commit();
   busy(a,"");
   Alert.check(a);
   String text=r.isEmpty()?(on?"Everything is back on":PlusControl.offerResume(a)?"Everything is off":"Services are off"):r;
   new Handler(Looper.getMainLooper()).post(()->android.widget.Toast.makeText(a,"Hyperfix · "+text,android.widget.Toast.LENGTH_LONG).show());
  });
 }
 private static String off(Context a)throws Exception{
  if(PauseControl.paused(a))return "";
  if(full(a)&&PlusControl.supported(a))return PlusControl.stop(a);
  PauseControl.pause(a);
  return "";
 }
 private static String on(Context a)throws Exception{
  AutoStop.cancel();
  if(!PauseControl.paused(a))return "";
  String r=PlusControl.offerResume(a)?PlusControl.start(a):PauseControl.resume(a);
  return PauseControl.paused(a)?r:"";
 }
}
