package app.hyperfix.android;

import android.os.IBinder;
import android.os.SystemClock;
import android.system.Os;
import android.system.OsConstants;
import android.system.StructPollfd;
import java.io.FileDescriptor;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

final class KeyReader {
 static final String SHORT_PRESS = "AI_SHORT_PRESS";
 private static volatile boolean cancel;
 private static Thread reader;
 private static int activeMode;
 private static IBinder owner;
 private static FileDescriptor stop;
 private static String result = "Test not started.";

 // True also while the listener waits to reopen the key after an error.
 static synchronized boolean continuous(){return activeMode==8 && reader!=null && !cancel;}
 // "1|status" while continuous listening runs, otherwise "0|last result".
 static synchronized String status(){return (continuous()?"1|":"0|")+(activeMode==8||result.startsWith("Continuous")?result:"Continuous listening is off.");}

 static synchronized String command(int operation, IBinder guard) {
  if (operation == 3 || (operation >= 6 && operation <= 8)) {
   if (reader != null) return (operation==8 || activeMode==8)?"Finish the running test first.":"… " + result;
   activeMode=operation;
   owner=guard;
   cancel = false;
   result = "Looking for the physical key…";
   reader = new Thread(() -> {
    String outcome;
    int failures=0;
    while(true){
     long started=SystemClock.elapsedRealtime();
     try { outcome = listen(operation,guard); }
     catch (Exception e) { outcome = "Reading not available · " + e.getClass().getSimpleName(); }
     // Continuous listening never ends by itself: an error (input device reset, failed read)
     // reopens the key, with growing pauses, and gives up only after repeated quick failures.
     if(operation!=8 || cancel)break;
     if(SystemClock.elapsedRealtime()-started>60000)failures=0;
     if(++failures>5)break;
     synchronized(KeyReader.class){result="Reconnecting to the AI key ("+outcome.replace(" · ",", ")+")";}
     for(int w=0;w<10*failures && !cancel;w++)SystemClock.sleep(200);
     if(cancel)break;
    }
    synchronized (KeyReader.class) {
     result = cancel ? "Test stopped." : outcome;
     reader = null;
     activeMode=0;
     owner=null;
     if(operation==8)TrialGuard.notifyService(guard,result,true);
    }
   }, "Hyperfix-AI");
   reader.start();
  } else if (((operation==5 && activeMode!=8) || (operation==9 && activeMode==8)) && reader != null && !cancel) {
   cancel = true;
   if(stop!=null)try{Os.write(stop,new byte[]{1},0,1);}catch(Exception ignored){}
  }
  return (reader == null ? "" : "… ") + result;
 }

 private static String capabilities()throws Exception{
  return Report.read("/system/bin/getevent", "-ip");
 }
 private static StructPollfd pollFd(FileDescriptor fd) {
  StructPollfd p=new StructPollfd();
  p.fd=fd;
  p.events=(short)OsConstants.POLLIN;
  return p;
 }
 private static String listen(int mode, IBinder guard) throws Exception {
  if (!android.os.Process.is64Bit()) return "Reading works only on 64-bit Android.";
  String devices = capabilities();
  if (mode>=6 && HardwareKey.remapping(devices)) return "Pause Remapping in Magic Rear first.";
  String path = HardwareKey.physicalNode(devices);
  if (path == null) return "The physical AI key could not be identified.";
  FileDescriptor fd = Os.open(path, OsConstants.O_RDONLY | OsConstants.O_NONBLOCK | OsConstants.O_CLOEXEC, 0);
  try {
   FileDescriptor[] pipe=Os.pipe();
   try {
    synchronized(KeyReader.class){stop=pipe[1];}
    return read(mode,guard,new StructPollfd[]{pollFd(fd),pollFd(pipe[0])});
   } finally {
    synchronized(KeyReader.class){stop=null;}
    try { Os.close(pipe[0]); } finally { Os.close(pipe[1]); }
   }
  } finally { Os.close(fd); }
 }

 // Actions run on one queue thread: the reader keeps reading the key (and the hold timer stays on
 // time) while an action waits for am, and actions keep the order of the gestures.
 private static java.util.concurrent.ExecutorService actions;
 private static synchronized void queue(Runnable r){
  if(actions==null)actions=java.util.concurrent.Executors.newSingleThreadExecutor(t->{
   Thread th=new Thread(t,"Hyperfix-AI-action");th.setDaemon(true);return th;
  });
  actions.execute(r);
 }
 private static void stopVoice(){}

 private static String read(int mode,IBinder guard,StructPollfd[] fds)throws Exception{
  boolean background=mode>=7;
  Gestures.Key key=new Gestures.Key();
  Gestures gestures=new Gestures();
  byte[] buffer=new byte[HardwareKey.SIZE*64];
  ByteBuffer events=ByteBuffer.wrap(buffer).order(ByteOrder.nativeOrder());
  long end=mode==8?Long.MAX_VALUE:SystemClock.elapsedRealtime()+(background?300000:90000);
  Press press=new Press(mode,guard);
  synchronized(KeyReader.class){
   result=mode==8?"Continuous listening on.":background?"Test running · you can go back to Home.":mode==6
      ?"Listening · press briefly for Circle to Search.":"Listening · press and release the AI key.";
  }
  if(mode==8)TrialGuard.notifyService(guard,result,false);
  // A started voice hold always gets its STOP: release, lost events, stop, timeout or error.
  try{
   while(!cancel){
    long now=SystemClock.elapsedRealtime();
    if(now>=end)return background?"Test finished · "+press.count+" gestures. "+press.last:"Timed out · no complete press.";
    int ready=Os.poll(fds,gestures.pollTimeout(now,end));
    if(cancel || fds[1].revents!=0)break;
    if(ready>0){
     if((fds[0].revents & OsConstants.POLLIN)==0)return "AI key disconnected.";
     // All pending events first: a release read late still counts as released before the timer.
     int n=Os.read(fds[0].fd,buffer,0,buffer.length);
     if(n<=0 || n%HardwareKey.SIZE!=0)return "Unknown event format.";
     for(int o=0;o<n && !cancel;o+=HardwareKey.SIZE){
      long timeUs=events.getLong(o)*1000000L+events.getLong(o+8);
      int k=key.feed(events.getShort(o+16),events.getShort(o+18),events.getInt(o+20),timeUs);
      if(k==Gestures.Key.IGNORE)continue;
      if(k==Gestures.Key.DROPPED){
       // Lost events: the gesture is unknown, so nothing runs and a started voice stops.
       press.eligible=false;
       if(gestures.cancel())stopVoice();
       continue;
      }
      if(!background){
       if(k!=Gestures.Key.RELEASE)continue;
       if(mode==3)return "AI key 689 · press and release detected through Shizuku.";
       return key.shortPress()?SHORT_PRESS:"Long press or invalid duration · no action.";
      }
      if(k==Gestures.Key.PRESS)press.down(gestures,timeUs);
      else if(press.eligible)press.handle(gestures,gestures.up(timeUs,key.durationUs(),SystemClock.elapsedRealtime()));
     }
    }
    // Also when events keep arriving: the hold fires at 300 ms, never waiting for the release.
    for(Gestures.Action a;!cancel && (a=gestures.expire(SystemClock.elapsedRealtime()))!=Gestures.Action.NONE;)press.handle(gestures,a);
   }
   return "Test stopped.";
  }finally{
   press.closed=true;
   if(gestures.cancel())stopVoice();
  }
 }

 // Settings are read at DOWN for the whole press; single and double read them when they run.
 private static final class Press {
  final int mode;
  final IBinder guard;
  boolean eligible;
  volatile boolean closed;
  String holdId;
  volatile int count;
  volatile String last="";
  Press(int mode,IBinder guard){this.mode=mode;this.guard=guard;}

  void down(Gestures g,long timeUs){
   long receivedAt=SystemClock.elapsedRealtime();
   KeyActions.Config cfg=KeyRunner.config;
   boolean unlocked=Screen.unlocked(guard);
   Gestures.Hold hold=Gestures.Hold.SYSTEM;
   holdId=null;
   if(mode==8){
    holdId=cfg.hold;
    hold=Gestures.Hold.of(holdId,!Gestures.SYSTEM.equals(holdId) && free());
    // Locked: voice never, a hold action only if lock screen actions allow it.
    if(!unlocked && (hold==Gestures.Hold.VOICE || (hold==Gestures.Hold.ACTION && !(cfg.locked && KeyActions.safe(holdId)))))
     hold=Gestures.Hold.NONE;
   }
   g.doubleEnabled=mode!=8 || !cfg.twice.equals("none");
   eligible=unlocked || (mode==8 && lockedAllowed(cfg));
   if(eligible)handle(g,g.press(timeUs,receivedAt,hold));
   else{
    g.reset();
    if(mode==8)status("Press ignored: phone locked and lock screen actions off.",false);
   }
  }

  void handle(Gestures g,Gestures.Action action){
   if(action==Gestures.Action.HOLD_STOP){
    stopVoice();
    status("Hold · voice release requested.",true);
    return;
   }
   if(action==Gestures.Action.NONE)return;
   if(cancel){if(action==Gestures.Action.HOLD_START)g.notStarted();return;}
   if(action==Gestures.Action.HOLD_START){
    String skip=!free()?"AI key long press not free.":!Screen.unlocked(guard)?"phone locked.":null;
    if(skip!=null){g.notStarted();status("Hold · voice ignored, "+skip,false);return;}
    done("Hold · voice start requested.");
    return;
   }
   if(action==Gestures.Action.LONG){
    Gestures.Hold h=g.mode();
    done(h==Gestures.Hold.SYSTEM?(holdId==null||Gestures.SYSTEM.equals(holdId)?"Long · handled by HyperOS.":"Hold · ignored, HyperOS long press not free."):h==Gestures.Hold.VOICE?"Hold · released before voice started.":"Hold · no action.");
    return;
   }
   boolean unlocked=Screen.unlocked(guard);
   if(mode!=8){
    if(!unlocked)return;
    boolean twice=action==Gestures.Action.DOUBLE;
    queue(()->{
     String r;
     if(cancel||closed||!Screen.unlocked(guard))return;
     try{r=Worker.launch(twice);}catch(Exception e){r="failed · "+e.getClass().getSimpleName();}
     done((twice?"Double · ":"Single · ")+r);
    });
    return;
   }
   KeyActions.Config cfg=KeyRunner.config;
   String chosen,which;
   if(action==Gestures.Action.HOLD){
    if(!free()){status("Hold · ignored, AI key long press not free.",false);return;}
    chosen=holdId;which="Hold · ";
   }else if(action==Gestures.Action.SINGLE){chosen=cfg.single;which="Single · ";}
   else{chosen=cfg.twice;which="Double · ";}
   if(chosen==null)return;
   // Locked: only harmless actions, only if enabled; with the screen off, not from a pocket.
   String skip=unlocked?null:!cfg.locked?"ignored, phone locked."
     :!KeyActions.safe(chosen)?"ignored, not allowed while locked."
     :!Screen.interactive(guard) && Pocket.covered(KeyRunner.context)?"ignored, proximity sensor covered.":null;
   if(skip!=null){status(which+KeyActions.name(chosen)+" "+skip,false);return;}
   queue(()->{
    if(cancel||closed)return;
    if(!Screen.unlocked(guard) && (!cfg.locked || !KeyActions.safe(chosen)))return;
    if(action==Gestures.Action.HOLD && !free())return;
    done(which+KeyRunner.run(chosen));
   });
  }

  private boolean free(){
   try{return AiPolicy.free();}catch(Throwable e){return false;}
  }
  private void done(String text){
   synchronized(KeyReader.class){count++;last=text;}
   status(text,true);
  }
  private void status(String text,boolean counted){
   String r;
   synchronized(KeyReader.class){
    if(cancel||closed)return;
    r=(mode==8?"Continuous · ":"Test running · ")+count+" · "+text;
    result=r;
   }
   if(mode==8 && counted)TrialGuard.notifyService(guard,r,false);
  }
 }
 // Also with the screen off: the proximity check runs only once the action is known.
 private static boolean lockedAllowed(KeyActions.Config cfg){
  return cfg.locked && (KeyActions.safe(cfg.single) || KeyActions.safe(cfg.twice) || KeyActions.safe(cfg.hold));
 }
}
