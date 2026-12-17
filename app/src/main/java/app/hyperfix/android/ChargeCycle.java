package app.hyperfix.android;

import android.content.*;
import android.os.*;

// One receiver in the application process. No polling, wakeup alarms or extra service.
final class ChargeCycle extends BroadcastReceiver {
 static final String START="dischargeStart",AUTO="autoDischarge",END="autoFinish",NOTE="cycleNote";
 private Boolean powered;
 private int generation;

 static void listen(Context c){
  c.registerReceiver(new ChargeCycle(),new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
 }
 @Override public void onReceive(Context c,Intent intent){
  int source=intent.getIntExtra(BatteryManager.EXTRA_PLUGGED,-1);
  if(source<0)return;
  boolean connected=source!=0;
  Boolean before=powered;
  powered=connected;
  if(before==null || before==connected)return; // Initial sticky broadcast isn't an unplug.
  int id=++generation;
  SharedPreferences p=Bridge.prefs(c);
  String key=connected?END:AUTO;
  if(!p.getBoolean(key,true))return;
  String start=p.getString(START,"");
  if(connected && start.isEmpty())return;
  // A new unplug after charging invalidates any unfinished interval.
  if(!connected && !start.isEmpty() && !p.getBoolean(END,true))return;
  PendingResult pending=goAsync();
  Context app=c.getApplicationContext();
  Handler main=new Handler(Looper.getMainLooper());
  new Thread(()->{
   String sample="";
   for(int attempt=0;attempt<3;attempt++){
    try{
     if(attempt>0)Thread.sleep(750);
     sample=Bridge.execute(app,connected?31:10);
     if(sample.startsWith("S|"))break;
    }catch(Exception ignored){}
   }
   String value=sample;
   main.post(()->{
    try{
     if(id!=generation || !p.getBoolean(key,true) || !p.getString(START,"").equals(start))return;
     SharedPreferences.Editor edit=p.edit();
     if(!value.startsWith("S|")){
      edit.putString(NOTE,"Automatic reading unavailable. Check Shizuku and the charger.").apply();
     }else if(!connected){
      edit.putString(START,value).remove(NOTE).apply();
     }else if(finish(p,start,value)==null){
      edit.remove(START).putString(NOTE,"Could not save this cycle. Battery statistics changed or the interval was too short.").apply();
     }
    }finally{pending.finish();}
   });
  },"Hyperfix-discharge").start();
 }
 static String finish(SharedPreferences p,String start,String value){
  String result=Discharge.compare(start,value);
  if(result==null)return null;
  String report=SessionStats.report(start,value);
  SharedPreferences.Editor edit=p.edit().remove(START).remove(NOTE).putString("Hyperfix",result);
  Insights.store(p,edit,report);
  edit.apply();
  return report;
 }
}
