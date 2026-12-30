package app.hyperfix.android;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

// One silent notification while something the user turned on is not running (Shizuku stopped,
// accessibility service off, listener or FCM protection not resumed), or while the user has
// paused the listeners. It goes away by itself at the next check that finds everything running.
final class Alert {
 static final String CHANNEL="status";
 static final int ID=7;

 // Runs off the main thread: it asks the worker for its state.
 static void check(Context c){
  Context a=c.getApplicationContext();
  OffTile.refresh(a);
  android.content.SharedPreferences p=Bridge.prefs(a);
  // A manual pause is not a problem, but it is shown so it is never forgotten.
  boolean paused=PauseControl.paused(a);
  int watched=PauseRules.watched(paused,PauseControl.wanted(a));
  boolean key=(watched&PauseRules.KEY)!=0,fcm=(watched&PauseRules.FCM)!=0,shots=(watched&PauseRules.SHOTS)!=0;
  String problem=null,title="Hyperfix needs attention";
  if(key||fcm||shots){
   if(!Keeper.enabled(a))problem="The accessibility service is off: HyperOS may stop Hyperfix. Tap to open Hyperfix.";
   else if(!Bridge.ready())problem="Shizuku is not running: Hyperfix services are paused until it starts.";
   else try{
    if(key && !Bridge.status(a).startsWith("1|"))problem="AI key listening is not running. Tap to open Hyperfix and restart it.";
    else if(fcm && !Bridge.peek(a,15,"0|").startsWith("1|"))problem="FCM protection is not running. Tap to open Hyperfix and restart it.";
    else if(shots && !Bridge.peek(a,35,"0|").startsWith("1|"))problem="Screenshots are not being moved out of DCIM. Tap to open Hyperfix.";
   }catch(Exception e){problem="The Shizuku service does not answer. Tap to open Hyperfix.";}
  }
  if(problem==null && paused){
   title="Hyperfix is off";
   String app=AutoStop.active(a);
   if(!app.isEmpty()){
    title="Off for "+AutoStop.label(a,app);
    problem=AutoStop.result(a).isEmpty()?"Everything comes back about 20 seconds after you leave it.":AutoStop.result(a);
   }else problem=OffSwitch.problem(a).isEmpty()?(PlusControl.offerResume(a)?"Shizuku+ and debugging are off too.":"AI key, FCM protection and screenshots are off."):OffSwitch.problem(a);
  }
  NotificationManager nm=a.getSystemService(NotificationManager.class);
  if(nm==null)return;
  if(problem==null){nm.cancel(ID);return;}
  nm.createNotificationChannel(new NotificationChannel(CHANNEL,"Service status",NotificationManager.IMPORTANCE_LOW));
  Intent open=new Intent(a,Main.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
  PendingIntent home=PendingIntent.getActivity(a,ID,open,PendingIntent.FLAG_IMMUTABLE);
  Notification.Builder builder=new Notification.Builder(a,CHANNEL)
    .setSmallIcon(a.getResources().getIdentifier("nav_key","drawable",a.getPackageName()))
    .setContentTitle(title)
    .setContentText(problem).setStyle(new Notification.BigTextStyle().bigText(problem))
    .setContentIntent(home).setOnlyAlertOnce(true);
  if(paused){
   Notification.Action.Builder action=new Notification.Action.Builder(null,"Turn on",
    PendingIntent.getBroadcast(a,ID,new Intent(a,TurnOn.class),PendingIntent.FLAG_IMMUTABLE));
   if(android.os.Build.VERSION.SDK_INT>=31)action.setAuthenticationRequired(true);
   builder.addAction(action.build());
  }
  nm.notify(ID,builder.build());
 }
 // Gives a restart time to finish before judging.
 static void later(Context c,long ms){
  Context a=c.getApplicationContext();
  new Thread(()->{try{Thread.sleep(ms);check(a);}catch(Throwable ignored){}},"Hyperfix-alert").start();
 }
}
