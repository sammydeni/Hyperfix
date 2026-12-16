package app.hyperfix.android;

import android.content.Context;
import android.content.SharedPreferences;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;

// Restarts what the user left on (key listening, FCM protection) when the daemon is gone,
// e.g. after a reboot or a Shizuku restart. Called when the app opens and when Shizuku
// delivers its binder, which also happens right after Shizuku starts.
final class Resume {
 private static final AtomicBoolean running=new AtomicBoolean();

 static void run(Context c,String via){
  if(!running.compareAndSet(false,true))return;
  Context a=c.getApplicationContext();
  try{
   if(!Bridge.ready())return;
   SharedPreferences p=Bridge.prefs(a);
   List<String> done=new ArrayList<>();
   if(p.getBoolean("wantFcm",false) && !Bridge.peek(a,15,"0|").startsWith("1|")){
    // After an update the old worker may still be shutting down: retry before giving up.
    String r="";
    for(int n=0;n<3 && !r.startsWith("1|");n++){if(n>0)Thread.sleep(1500);r=Bridge.execute(a,13,p.getString("fcmState",null));}
    if(r.startsWith("1|"))Bridge.sendUnstop(a);
    done.add(r.startsWith("1|")?"FCM protection resumed":"FCM protection not resumed · "+r.replaceFirst("^0[|]",""));
   }
   if(p.getBoolean("wantKey",false) && !Bridge.status(a).startsWith("1|")){
    String r=Bridge.execute(a,8);
    if(r.startsWith("… "))Bridge.sendKeyConfig(a);
    done.add(r.startsWith("… ")?"listening resumed":"listening not resumed · "+r);
   }
   // Shizuku starts on boot, well before the first theme check (30 minutes after boot).
   if(DrmGuard.wanted(a)){String r=DrmGuard.apply(a);if(r!=null)done.add(r);}
   if(!done.isEmpty())p.edit().putString("resume",new SimpleDateFormat("dd/MM HH:mm",Locale.UK).format(new Date())
     +" · "+via+" · "+String.join(", ",done)).apply();
  }catch(Exception e){
   Bridge.prefs(a).edit().putString("resume","Resume failed · "+via+" · "+e.getClass().getSimpleName()).apply();
  }finally{running.set(false);Alert.check(c);}
 }
}
