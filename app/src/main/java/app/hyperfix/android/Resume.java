package app.hyperfix.android;

import android.content.Context;
import android.content.SharedPreferences;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;

// Restarts what the user left on (key listening, FCM protection) when the daemon is gone,
// e.g. after a reboot or a Shizuku restart. Called when the app opens and when Shizuku
// delivers its binder, which also happens right after Shizuku starts.
// While the user has paused Hyperfix's listeners (PauseControl) it starts none of them and
// stops any it finds running; the rest (theme check) goes on.
final class Resume {
 private static final AtomicBoolean running=new AtomicBoolean();

 // False when another run was already in progress and this one did nothing.
 static boolean run(Context c,String via){
  if(!running.compareAndSet(false,true))return false;
  Context a=c.getApplicationContext();
  try{
   // Same lock as a pause or its end; the flag is cleared before the lock is released,
   // so a run queued behind it is never skipped.
   synchronized(PauseControl.LOCK){
    try{body(a,via);}finally{running.set(false);}
   }
  }finally{Alert.check(c);}
  return true;
 }

 private static void body(Context a,String via){
  try{
   if(!Bridge.ready())return;
   SharedPreferences p=Bridge.prefs(a);
   List<String> done=new ArrayList<>();
   if(PauseControl.paused(a)){
    for(String s:PauseControl.stopRunning(a))done.add("paused · "+s);
   }else{
    if(p.getBoolean("wantFcm",false) && !Bridge.peek(a,15,"0|").startsWith("1|")){
     // After an update the old worker may still be shutting down: retry before giving up.
     String r="";
     for(int n=0;n<3 && !r.startsWith("1|");n++){if(n>0)Thread.sleep(1500);r=Bridge.execute(a,13,Bridge.savedFcm(a));}
     if(r.startsWith("1|"))Bridge.sendUnstop(a);
     done.add(r.startsWith("1|")?"FCM protection resumed":"FCM protection not resumed · "+r.replaceFirst("^0[|]",""));
    }
    if(p.getBoolean("wantKey",false) && !Bridge.status(a).startsWith("1|")){
     Bridge.sendKeyConfig(a);
     String r=Bridge.execute(a,8);
     done.add(r.startsWith("… ")?"listening resumed":"listening not resumed · "+r);
    }
    if(ShotPanel.wanted(a) && !Bridge.peek(a,35,"0|").startsWith("1|"))
     done.add(Bridge.execute(a,35,ShotPanel.request(a)).startsWith("1|")?"screenshot folder resumed":"screenshot folder not resumed");
    ProfileSync.schedule(a);
   }
   // Shizuku starts on boot, well before the first theme check (30 minutes after boot).
   // Not a listener: the pause does not cover it.
   if(DrmGuard.wanted(a)){String r=DrmGuard.apply(a);if(r!=null)done.add(r);}
   if(!done.isEmpty())p.edit().putString("resume",new SimpleDateFormat("dd/MM HH:mm",Locale.UK).format(new Date())
     +" · "+via+" · "+String.join(", ",done)).apply();
  }catch(Exception e){
   Bridge.prefs(a).edit().putString("resume","Resume failed · "+via+" · "+e.getClass().getSimpleName()).apply();
  }
 }
}
