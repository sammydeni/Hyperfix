package app.hyperfix.android;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

// One silent notification while something the user turned on is not running (Shizuku stopped,
// accessibility service off, listener or FCM protection not resumed). It goes away by itself
// at the next check that finds everything running.
final class Alert {
 static final String CHANNEL="status";
 static final int ID=7;

 // Runs off the main thread: it asks the worker for its state.
 static void check(Context c){
  Context a=c.getApplicationContext();
  android.content.SharedPreferences p=Bridge.prefs(a);
  boolean key=p.getBoolean("wantKey",false),fcm=p.getBoolean("wantFcm",false);
  String problem=null;
  if(key||fcm){
   if(!Keeper.enabled(a))problem="The accessibility service is off: HyperOS may stop Hyperfix. Tap to open Hyperfix.";
   else if(!Bridge.ready())problem="Shizuku is not running: the AI key and FCM protection are paused until it starts.";
   else try{
    if(key && !Bridge.status(a).startsWith("1|"))problem="AI key listening is not running. Tap to open Hyperfix and restart it.";
    else if(fcm && !Bridge.peek(a,15,"0|").startsWith("1|"))problem="FCM protection is not running. Tap to open Hyperfix and restart it.";
   }catch(Exception e){problem="The Shizuku service does not answer. Tap to open Hyperfix.";}
  }
  NotificationManager nm=a.getSystemService(NotificationManager.class);
  if(nm==null)return;
  if(problem==null){nm.cancel(ID);return;}
  nm.createNotificationChannel(new NotificationChannel(CHANNEL,"Service status",NotificationManager.IMPORTANCE_LOW));
  Intent open=new Intent(a,Main.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
  nm.notify(ID,new Notification.Builder(a,CHANNEL)
    .setSmallIcon(a.getResources().getIdentifier("nav_key","drawable",a.getPackageName()))
    .setContentTitle("Hyperfix needs attention")
    .setContentText(problem).setStyle(new Notification.BigTextStyle().bigText(problem))
    .setContentIntent(PendingIntent.getActivity(a,ID,open,PendingIntent.FLAG_IMMUTABLE))
    .setOnlyAlertOnce(true).build());
 }
 // Gives a restart time to finish before judging.
 static void later(Context c,long ms){
  Context a=c.getApplicationContext();
  new Thread(()->{try{Thread.sleep(ms);check(a);}catch(Throwable ignored){}},"Hyperfix-alert").start();
 }
}
