package app.hyperfix.android;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.ArrayList;
import java.util.List;

// Manual pause of Hyperfix's own listeners (AI key, FCM protection, screenshot moving).
// The pause flag is written synchronously before anything is stopped, so a pause survives a
// crash, a swipe from Recents or a reboot: Resume, run by the app, by Shizuku and by Watch,
// stops a listener it finds running while paused and starts nothing. Ending the pause clears
// the flag first and then runs Resume, so even if the process dies right after, the next app
// opening, Shizuku start or periodic check restarts what the user left on.
// It never changes the user's switches, Shizuku itself, other apps or system settings.
final class PauseControl {
 static final String PAUSED="pausedListeners",SINCE="pausedSince",RESULT="pauseResult";
 // Shared with Resume: a pause and a resume never interleave.
 static final Object LOCK=new Object();
 private PauseControl(){}

 static boolean paused(Context c){return Bridge.prefs(c).getBoolean(PAUSED,false);}
 static long since(Context c){return Bridge.prefs(c).getLong(SINCE,0);}
 static int wanted(Context c){
  SharedPreferences p=Bridge.prefs(c);
  return PauseRules.mask(p.getBoolean("wantKey",false),p.getBoolean("wantFcm",false),ShotPanel.wanted(c));
 }
 // Runs off the main thread: asks the worker without starting one.
 static int running(Context c) throws Exception {
  if(!Bridge.ready())return 0;
  return PauseRules.mask(Bridge.status(c).startsWith("1|"),
    Bridge.peek(c,15,"0|").startsWith("1|"),Bridge.peek(c,35,"0|").startsWith("1|"));
 }

 // Off the main thread. Returns a short English result for a toast.
 static String pause(Context c){
  Context a=c.getApplicationContext();
  String message;
  synchronized(LOCK){
   if(!paused(a))Bridge.prefs(a).edit().putBoolean(PAUSED,true).putLong(SINCE,System.currentTimeMillis()).commit();
   Watch.sync(a);
   List<String> r;
   try{r=Bridge.ready()?stopRunning(a):null;}
   catch(Exception e){r=new ArrayList<>();r.add("could not reach the Shizuku service");}
   message=r==null?"Paused. Shizuku unavailable. Listener state unverified.":
     r.isEmpty()?"Paused. Nothing was running.":"Paused · "+String.join(", ",r);
   Bridge.prefs(a).edit().putString(RESULT,message).apply();
  }
  Alert.check(a);
  return message;
 }

 // Called by Resume under LOCK while paused, and by pause(). Never starts a worker.
 static List<String> stopRunning(Context a) throws Exception {
  List<String> done=new ArrayList<>();
  int stop=PauseRules.toStop(true,running(a));
  if((stop&PauseRules.KEY)!=0){
   Bridge.execute(a,9);
   done.add(Bridge.status(a).startsWith("1|")?"AI key listening not stopped":"AI key listening stopped");
  }
  if((stop&PauseRules.FCM)!=0){
   // Keep the FCM history (a stop by hand clears it, a pause does not).
   Bridge.keepFcm(a);
   Bridge.execute(a,14);
   done.add(Bridge.peek(a,15,"0|").startsWith("1|")?"FCM protection not stopped":"FCM protection stopped");
  }
  if((stop&PauseRules.SHOTS)!=0){
   Bridge.execute(a,35,"off");
   done.add(Bridge.peek(a,35,"0|").startsWith("1|")?"screenshot moving not stopped":"screenshot moving stopped");
  }
  return done;
 }

 // Off the main thread. Ends the pause and restarts only what the switches still want.
 static String resume(Context c){
  Context a=c.getApplicationContext();
  synchronized(LOCK){
   SharedPreferences.Editor change=Bridge.prefs(a).edit().putBoolean(PAUSED,false).remove(SINCE).remove(RESULT);
   PlusControl.clear(change);
   change.commit();
   Watch.sync(a);
  }
  int want=wanted(a);
  if(want==0){ProfileSync.schedule(a);Alert.check(a);return "Resumed. All three were already off and stay off.";}
  if(!Bridge.ready()){Alert.check(a);return "Resumed. They restart when Shizuku is running.";}
  // Another Resume may be finishing: it then sees the cleared flag, or we retry.
  for(int n=0;n<20 && !Resume.run(a,"pause ended");n++)
   try{Thread.sleep(250);}catch(InterruptedException e){Thread.currentThread().interrupt();break;}
  int missing;
  try{missing=want&~running(a);}catch(Exception e){return "Resumed. Could not read the Shizuku service.";}
  return missing==0?"Resumed · "+PauseRules.list(want,""):
    "Resumed, not running yet · "+PauseRules.list(missing,"");
 }
}
