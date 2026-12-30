package app.hyperfix.android;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;

// Periodic check, kept only while a background service is wanted. Shizuku+ hands its
// binder only to running processes, so after a reboot or a Shizuku restart nothing would bring
// the daemon back until the app is opened. The job starts (or thaws) this process: Shizuku+ then
// delivers its binder and Resume restarts what is missing. When the daemon runs it only asks
// its state. HyperOS cancels jobs when the app is force-stopped (swipe from Recents).
public final class Watch extends JobService {
 static final int ID=1;
 static final long PERIOD_MS=15*60000L;

 static void sync(Context c){
  Context a=c.getApplicationContext();
  JobScheduler js=a.getSystemService(JobScheduler.class);
  if(js==null)return;
  SharedPreferences p=Bridge.prefs(a);
  // Paused listeners need no periodic restart; Resume still enforces the pause when it runs.
  boolean listeners=!PauseControl.paused(a) && (p.getBoolean("wantFcm",false) || p.getBoolean("wantKey",false) || ShotPanel.wanted(a) || ProfileSync.enabled(a));
  boolean want=listeners || Walls.wanted(a) || DrmGuard.wanted(a);
  if(!want){js.cancel(ID);return;}
  if(js.getPendingJob(ID)!=null)return;
  js.schedule(new JobInfo.Builder(ID,new ComponentName(a,Watch.class))
    .setPeriodic(PERIOD_MS).setPersisted(true).build());
 }

 @Override public boolean onStartJob(JobParameters params){
  Context a=getApplicationContext();
  new Thread(()->{
   try{
    // Shizuku+ delivers the binder shortly after the process starts or thaws.
    for(int n=0;n<40 && !Bridge.ready();n++)Thread.sleep(250);
    try{Walls.check(a);}catch(Throwable ignored){}
    if(Bridge.ready()){Resume.run(a,"periodic check");Bridge.keepFcm(a);}
    else Alert.check(a);
   }catch(Throwable ignored){}
   jobFinished(params,false);
  },"Hyperfix-watch").start();
  return true;
 }

 @Override public boolean onStopJob(JobParameters params){return false;}
}
