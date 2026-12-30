package app.hyperfix.android;

// Simulated tests for PauseRules (pure Java, no device). Called as PauseTest.run().
final class PauseTest {
 private PauseTest(){}
 private static void eq(Object want,Object got,String what){
  if(!want.equals(got))throw new AssertionError(what+": expected "+want+", got "+got);
 }
 private static void auto(){
  eq(AutoRules.STOP,AutoRules.next(true,false,false),"chosen app opened");
  eq(AutoRules.KEEP,AutoRules.next(true,true,true),"back in the chosen app");
  eq(AutoRules.LEAVE,AutoRules.next(false,true,true),"chosen app left");
  eq(AutoRules.NONE,AutoRules.next(true,true,false),"manual pause kept on opening");
  eq(AutoRules.NONE,AutoRules.next(false,true,false),"manual pause kept on leaving");
  eq(AutoRules.NONE,AutoRules.next(false,false,false),"other apps");
  eq(true,AutoRules.homePanel("com.miui.personalassistant","android.widget.FrameLayout"),"Home panel");
  eq(true,AutoRules.homePanel("com.android.quicksearchbox","android.widget.FrameLayout"),"Home search");
  eq(false,AutoRules.homePanel("com.android.systemui","android.widget.FrameLayout"),"shade is not Home");
  eq(false,AutoRules.homePanel("com.miui.personalassistant",null),"no window name");
 }
 private static void debugOff(){
  try{
   for(String usb:new String[]{"0","1","unknown"})for(String wifi:new String[]{"0","1","null"}){
    boolean known=usb.length()==1&&wifi.length()==1;
    int mask=known?Integer.parseInt(usb)+2*Integer.parseInt(wifi):-1;
    java.util.List<String[]> started=new java.util.ArrayList<>();
    FcmStatus.Query q=cmd->{eq("get",cmd[1],"arming only reads");return cmd[3].equals("adb_enabled")?usb:wifi;};
    eq(known,DebugShutdown.arm(q,mask,4321,started::add).equals(DebugShutdown.ARMED),"armed");
    eq(known&&mask!=0?1:0,started.size(),"helper only when something is on");
    if(!started.isEmpty())eq("4321 "+mask,started.get(0)[5]+" "+started.get(0)[6],"arguments");
    if(known)eq(false,DebugShutdown.arm(q,(mask+1)%4,4321,started::add).equals(DebugShutdown.ARMED),"stale snapshot");
   }
   helper();
  }catch(Exception e){throw new AssertionError(e);}
 }
 // The real helper script, with stand-ins for pidof, settings and sleep.
 private static void helper()throws Exception{
  java.nio.file.Path dir=java.nio.file.Files.createTempDirectory("helper"),log=dir.resolve("log"),count=dir.resolve("count");
  stub(dir,"settings","echo \"$@\" >>"+log);
  stub(dir,"sleep","echo x >>"+count);
  // The server is seen three times, then it is gone.
  stub(dir,"pidof","[ \"$1\" = shizuku_plus_server ] && [ $(cat "+count+" 2>/dev/null | wc -l) -lt ${ALIVE:-3} ]");
  String wifi="put global adb_wifi_enabled 0\n",usb="put global adb_enabled 0\n";
  String[] want={"",usb,wifi,wifi+usb};
  for(int mask=0;mask<4;mask++){
   eq(0,helper(dir,"3",mask),"helper exit");
   eq(3,java.nio.file.Files.readAllLines(count).size(),"waits for the server");
   eq(want[mask],java.nio.file.Files.exists(log)?new String(java.nio.file.Files.readAllBytes(log)):"","writes, USB last");
   java.nio.file.Files.deleteIfExists(log);java.nio.file.Files.delete(count);
  }
  eq(1,helper(dir,"999",3),"gives up");
  eq(false,java.nio.file.Files.exists(log),"server still running: nothing written");
  for(java.io.File f:dir.toFile().listFiles())f.delete();
  dir.toFile().delete();
 }
 private static void stub(java.nio.file.Path dir,String name,String body)throws Exception{
  java.nio.file.Path f=dir.resolve(name);
  java.nio.file.Files.write(f,("#!/bin/sh\n"+body+"\n").getBytes());f.toFile().setExecutable(true);
 }
 private static int helper(java.nio.file.Path dir,String alive,int mask)throws Exception{
  // A process id that cannot exist: the worker is already gone.
  ProcessBuilder b=new ProcessBuilder("/bin/sh","-c",DebugShutdown.HELPER,"hyperfix","99999999",""+mask);
  b.environment().put("PATH",dir+":/usr/bin:/bin");b.environment().put("ALIVE",alive);
  return b.inheritIO().start().waitFor();
 }
 private static void restore(){
  try{
   for(String arg:new String[]{null,"","4","-1","12","1 ","1;id","usb","０"})
    eq(-1,DebugShutdown.parse(arg),"reject invalid mask");
   for(int initial=0;initial<=3;initial++)for(int target=0;target<=3;target++){
    int[] state={initial};
    FcmStatus.Query q=cmd->{
     eq("/system/bin/settings",cmd[0],"settings");eq("global",cmd[2],"scope");
     int flag="adb_enabled".equals(cmd[3])?1:"adb_wifi_enabled".equals(cmd[3])?2:0;
     if(flag==0)throw new AssertionError("Unexpected key");
     if("get".equals(cmd[1]))return (state[0]&flag)==0?"0":"1";
     eq("put",cmd[1],"verb");eq("1",cmd[4],"only enable");
     eq(0,state[0]&flag,"never rewrite active switch");state[0]|=flag;return "";
    };
    eq(initial,DebugShutdown.snapshot(q),"preflight");
    eq(target,DebugShutdown.parse(""+target),"parse mask");
    eq(target==0?-1:initial|target,DebugShutdown.restore(q,target),"verified restore");
    eq(initial|target,state[0],"keep extra switches");
    eq(-1,DebugShutdown.restore(q,4),"invalid mask");
   }
   FcmStatus.Query unknown=cmd->{eq("get",cmd[1],"no write");return "null";};
   eq(-1,DebugShutdown.restore(unknown,3),"unreadable");
   eq(0,DebugShutdown.restore(cmd->"0",3),"permission denied");
  }catch(Exception e){throw new AssertionError(e);}
 }
 static void run(){
  restore();
  auto();
  debugOff();
  for(int code:new int[]{0,16,17,-1})for(boolean binder:new boolean[]{true,false})
   for(boolean access:new boolean[]{true,false}){
    eq(code==16&&binder&&access,PauseRules.plusConfirmed(true,code,binder,access),"Verify start");
    eq(code==17&&!binder&&!access,PauseRules.plusConfirmed(false,code,binder,access),"Verify stop");
   }
  int K=PauseRules.KEY,F=PauseRules.FCM,S=PauseRules.SHOTS;
  eq(K|S,PauseRules.mask(true,false,true),"mask");
  // Not paused: start only what is wanted and missing.
  eq(F,PauseRules.toStart(false,K|F,K),"start missing");
  eq(0,PauseRules.toStart(false,0,0),"nothing wanted");
  // Paused: never start, stop everything running (even if not wanted).
  eq(0,PauseRules.toStart(true,K|F|S,0),"paused start");
  eq(K|S,PauseRules.toStop(true,K|S),"paused stop");
  eq(0,PauseRules.toStop(false,K|F|S),"no stop when not paused");
  eq(0,PauseRules.toStop(true,8),"unknown bits ignored");
  // Alerts and the periodic job ignore paused listeners.
  eq(0,PauseRules.watched(true,K|F|S),"paused watched");
  eq(F,PauseRules.watched(false,F),"watched");
  // A listener off before the pause stays off after it: resume starts only wanted ones.
  int wantedBefore=K|S;
  eq(K|S,PauseRules.toStart(false,wantedBefore,0),"resume keeps off services off");
  eq("AI key listening",PauseRules.list(K,"none"),"list one");
  eq("AI key listening and screenshot moving",PauseRules.list(K|S,"none"),"list two");
  eq("AI key listening, FCM protection and screenshot moving",PauseRules.list(K|F|S,"none"),"list three");
  eq("none",PauseRules.list(0,"none"),"list empty");
  eq("Fcm",PauseRules.capital("fcm"),"capital");
 }
 public static void main(String[] a){run();System.out.println("PauseTest ok");}
}
