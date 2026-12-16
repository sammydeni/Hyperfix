package app.hyperfix.android;

import android.system.Os;
import android.system.OsConstants;
import android.system.StructPollfd;
import java.io.FileDescriptor;
import java.text.SimpleDateFormat;
import java.util.*;
import static app.hyperfix.android.FcmGuard.*;

// Runs FcmGuard.step in the Shizuku daemon until stopped. Ops 13 start (optionally with saved
// counters), 14 stop, 15 status, 17 counters to save, 18 apps to bring back from the stopped state.
final class FcmLoop {
 private static Thread thread;
 private static FileDescriptor stopWrite;
 private static volatile boolean cancel;
 private static State state=new State();

 private static volatile List<String> unstop=Collections.emptyList();
 static synchronized String unstop(String raw){
  unstop=Collections.unmodifiableList(packages(raw));
  state.unstop=unstop;
  return (thread!=null && !cancel?"1|":"0|")+describe(state,thread!=null && !cancel);
 }

 static synchronized String saved(){return thread!=null && !cancel?save(state):"";}

 static synchronized String command(int op,String saved){
  if(op==13 && thread==null){
   State restored=load(saved);
   state=restored!=null?restored:new State();
   if(restored==null)state.started=System.currentTimeMillis();
   state.unstop=unstop;
   cancel=false;
   final FileDescriptor[] pipe;
   try{pipe=Os.pipe();}catch(Exception e){return "Start failed · "+e.getClass().getSimpleName();}
   stopWrite=pipe[1];
   final State s=state;
   thread=new Thread(()->{
    StructPollfd p=new StructPollfd();p.fd=pipe[0];p.events=(short)OsConstants.POLLIN;
    try{
     while(!cancel){
      try{
       step(Report::read,s,android.os.SystemClock.elapsedRealtime(),new SimpleDateFormat("HH:mm",Locale.UK).format(new Date()));
      }catch(Exception e){s.lastError=new SimpleDateFormat("HH:mm",Locale.UK).format(new Date())+" · "+e.getClass().getSimpleName();}
      if(Os.poll(new StructPollfd[]{p},(int)CHECK_MS)!=0)break;
     }
    }catch(Exception ignored){
    }finally{
     synchronized(FcmLoop.class){
      try{Os.close(pipe[0]);Os.close(pipe[1]);}catch(Exception ignored){}
      stopWrite=null;thread=null;
     }
    }
   },"Hyperfix-FCM");
   thread.start();
  }else if(op==14 && thread!=null && !cancel){
   cancel=true;
   try{Os.write(stopWrite,new byte[]{1},0,1);}catch(Exception ignored){}
  }
  return (thread!=null && !cancel?"1|":"0|")+describe(state,thread!=null && !cancel);
 }
}
