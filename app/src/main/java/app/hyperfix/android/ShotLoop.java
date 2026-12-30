package app.hyperfix.android;

import android.os.FileObserver;
import java.io.File;

// Runs Shots in the Shizuku daemon (op 35). It sleeps until the folder changes; the slow periodic
// look covers a missed event or a folder created later, and never wakes the phone.
// A media store observer is not used: on HyperOS 4 its events never reached this process.
final class ShotLoop {
 private static final long LOOK_MS=10*60000L;
 // Main profile. Environment cannot resolve it here: in the Shizuku process it fails (seen on
 // HyperOS 4), although the same call works in a plain shell process.
 private static final String STORAGE="/storage/emulated/0";
 private static ShotLoop current;
 private final Shots shots;
 private FileObserver watch;
 private boolean stop,changed;

 private ShotLoop(Shots shots){this.shots=shots;}

 private static Shots shots(long since){
  return new Shots(new File(STORAGE,"DCIM/Screenshots"),new File(STORAGE,"Pictures/Screenshots"),since);
 }

 // "on:<ms>" moves screenshots taken since then, "off" stops, "old" moves the ones already there and
 // replies "<moved>|<left>|<error>". Otherwise the state: "0|<files in DCIM>" or
 // "1|<files in DCIM>|<moved>|<last move, ms>|<error>".
 static String handle(String request){
  if(request==null)return state();
  if(request.matches("on:[0-9]{1,15}"))return start(shots(Long.parseLong(request.substring(3))));
  if(request.equals("off"))return stop();
  if(request.equals("old")){
   Shots s=shots(0);
   int n=s.all(System.currentTimeMillis());
   return n+"|"+s.waiting()+"|"+s.error;
  }
  return "Invalid selection";
 }
 private static synchronized String state(){
  if(current==null)return "0|"+shots(0).waiting();
  Shots s=current.shots;
  return "1|"+s.waiting()+"|"+s.moved+"|"+s.last+"|"+s.error;
 }
 private static synchronized String start(Shots shots){
  if(current==null){
   ShotLoop l=current=new ShotLoop(shots);
   new Thread(l::run,"Hyperfix-Shots").start();
  }
  return state();
 }
 private static synchronized String stop(){
  if(current!=null)current.end();
  current=null;
  return state();
 }
 private synchronized void end(){stop=true;notifyAll();}
 private synchronized void event(int event){
  if((event&(FileObserver.DELETE_SELF|FileObserver.MOVE_SELF))!=0){watch.stopWatching();watch=null;}
  changed=true;notifyAll();
 }
 private synchronized void observe(){
  if(watch!=null || !shots.from.isDirectory())return;
  watch=new FileObserver(shots.from,FileObserver.CREATE|FileObserver.MOVED_TO|FileObserver.CLOSE_WRITE|FileObserver.DELETE_SELF|FileObserver.MOVE_SELF){
   @Override public void onEvent(int event,String path){if(watch==this)ShotLoop.this.event(event);}
  };
  watch.startWatching();
 }
 private void run(){
  try{
   while(true){
    synchronized(this){if(stop)return;changed=false;}
    long next=-1;
    // Observe first, then look: a file arriving in between is seen by one or the other.
    try{observe();next=shots.pass(System.currentTimeMillis());}
    catch(Exception e){shots.error=e.getClass().getSimpleName();}
    synchronized(this){if(!stop && !changed)wait(next<0?LOOK_MS:next);}
   }
  }catch(InterruptedException ignored){
  }finally{
   synchronized(this){if(watch!=null)watch.stopWatching();watch=null;}
   synchronized(ShotLoop.class){if(current==this)current=null;}
  }
 }
}
