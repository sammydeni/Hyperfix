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

 // The settings persist on HyperOS. Stopping monitoring only pauses repairs.
 static synchronized String update(String request)throws Exception{
  if(fixGuardRunning(Report::read))return "Another FCM guard is running";
  if(request.startsWith("rules:")){
   String csv=request.substring(6);
   List<String> apps=packages(csv);
   if(!String.join(",",apps).equals(csv))return "Invalid app list";
   FcmPolicy.change(Report::read,FcmPolicy.AURO,false,apps);
   state.auro=apps;
  }else if(request.equals("night-on")){
   boolean added=FcmPolicy.change(Report::read,FcmPolicy.GAME,true,Collections.emptyList());
   state.night=true;
   return added?"added":"keep";
  }else if(request.equals("night-remove")||request.equals("night-keep")){
   if(request.equals("night-remove"))FcmPolicy.change(Report::read,FcmPolicy.GAME,false,Collections.emptyList());
   state.night=false;
  }else return "Invalid selection";
  return "OK";
 }
 static synchronized String unstop(String raw){
  String[] fields=raw.split("[|]",-1);
  if(fields.length!=3)return "Invalid configuration";
  state.night=fields[0].equals("added")||fields[0].equals("keep");
  state.auro=packages(fields[1]);
  state.unstop=packages(fields[2]);
  return (thread!=null && !cancel?"1|":"0|")+describe(state,thread!=null && !cancel);
 }

 static synchronized String history(boolean clear)throws Exception{
  if(thread==null||cancel)return "Enable FCM protection to collect events.";
  if(clear)state.history.clear();
  else state.history.ingest(Report.read("/system/bin/dumpsys","-t","10","activity","service",FcmStatus.GOOGLE+"/.gcm.GcmService"),System.currentTimeMillis());
  return state.history.encode(System.currentTimeMillis());
 }
 static synchronized String saved(){return thread!=null && !cancel?save(state):"";}

 static synchronized String command(int op,String saved){
  if(op==13 && thread==null){
   State restored=load(saved);
   state=restored!=null?restored:new State();
   if(restored==null){
    state.started=System.currentTimeMillis();
    if(saved!=null&&saved.startsWith("history="))state.history.restore(saved,state.started);
   }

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
       synchronized(FcmLoop.class){
        if(!cancel&&s.mode.equals("active mode"))s.repairPolicies(Report::read);
       }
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
