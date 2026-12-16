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

 private static String read(int mode,IBinder guard,StructPollfd[] fds)throws Exception{
  boolean background=mode>=7;
  HardwareKey key=new HardwareKey();
  Gestures gestures=new Gestures();
  ByteBuffer event=ByteBuffer.allocate(HardwareKey.SIZE).order(ByteOrder.nativeOrder());
  long end=mode==8?Long.MAX_VALUE:SystemClock.elapsedRealtime()+(background?300000:90000);
  boolean eligible=false;
  String last="";
  int count=0;
  synchronized(KeyReader.class){
   result=mode==8?"Continuous listening on.":background?"Test running · you can go back to Home.":mode==6
      ?"Listening · press briefly for Circle to Search.":"Listening · press and release the AI key.";
  }
  if(mode==8)TrialGuard.notifyService(guard,result,false);
  while(!cancel){
   long now=SystemClock.elapsedRealtime();
   if(now>=end)return background?"Test finished · "+count+" gestures. "+last:"Timed out · no complete press.";
   int ready=Os.poll(fds,gestures.pollTimeout(now,end));
   if(cancel || fds[1].revents!=0)break;
   Gestures.Action action=Gestures.Action.NONE;
   if(ready==0){
    action=gestures.expire(SystemClock.elapsedRealtime());
   }else{
    if((fds[0].revents & OsConstants.POLLIN)==0)return "AI key disconnected.";
    int n=Os.read(fds[0].fd,event.array(),0,HardwareKey.SIZE);
    if(n!=HardwareKey.SIZE)return "Unknown event format.";
    if(event.getShort(16)!=1 || event.getShort(18)!=689)continue;
    boolean wasDown=key.isDown();
    boolean complete=key.completed(event);
    if(!background){
     if(!complete)continue;
     if(mode==3)return "AI key 689 · press and release detected through Shizuku.";
     return key.shortPress()?SHORT_PRESS:"Long press or invalid duration · no action.";
    }
    long timeUs=event.getLong(0)*1000000L+event.getLong(8);
    if(!wasDown && key.isDown()){
     KeyActions.Config cfg=KeyRunner.config;
     gestures.doubleEnabled=mode!=8 || !cfg.twice.equals("none");
     eligible=Screen.unlocked(guard) || (mode==8 && lockedAllowed(cfg,guard));
     if(eligible)gestures.down(timeUs);
     else{
      gestures.reset();
      if(mode==8)synchronized(KeyReader.class){result="Continuous · "+count+" · Press ignored: phone locked and lock screen actions off.";}
     }
    }
    if(complete && eligible)action=gestures.up(timeUs,key.durationUs(),SystemClock.elapsedRealtime());
   }
   if(action==Gestures.Action.NONE)continue;
   if(HardwareKey.remapping(capabilities()))return "Test stopped · Magic Rear is active.";
   if(cancel)continue;
   boolean unlocked=Screen.unlocked(guard);
   if(action==Gestures.Action.LONG){last="Long · handled by HyperOS.";}
   else if(mode!=8){
    if(!unlocked)continue;
    last=action==Gestures.Action.SINGLE?"Single · "+Worker.launch(false):"Double · "+Worker.launch(true);
   }else{
    KeyActions.Config cfg=KeyRunner.config;
    String chosen=action==Gestures.Action.SINGLE?cfg.single:cfg.twice;
    String which=action==Gestures.Action.SINGLE?"Single · ":"Double · ";
    // Locked: only harmless actions, only if enabled; with the screen off, not from a pocket.
    String skip=unlocked?null:!cfg.locked?"ignored, phone locked."
      :!KeyActions.safe(chosen)?"ignored, not allowed while locked."
      :!Screen.interactive(guard) && Pocket.covered(KeyRunner.context)?"ignored, proximity sensor covered.":null;
    if(skip!=null){
     synchronized(KeyReader.class){result="Continuous · "+count+" · "+which+KeyActions.name(chosen)+" "+skip;}
     continue;
    }
    last=which+KeyRunner.run(chosen);
   }
   count++;
   synchronized(KeyReader.class){result=(mode==8?"Continuous · ":"Test running · ")+count+" · "+last;}
   if(mode==8)TrialGuard.notifyService(guard,result,false);
  }
  return "Test stopped.";
 }
 // Also with the screen off: the proximity check runs only once the action is known.
 private static boolean lockedAllowed(KeyActions.Config cfg,IBinder guard){
  return cfg.locked && (KeyActions.safe(cfg.single) || KeyActions.safe(cfg.twice));
 }
}
