package app.hyperfix.android;

// Fixed, device-wide operations. Only the user's manual confirmation can request a restore.
final class DebugShutdown {
 private static final String SETTINGS="/system/bin/settings";
 private static final String USB="adb_enabled",WIFI="adb_wifi_enabled";
 static final int UNKNOWN=-1;
 private static int read(FcmStatus.Query q,String key)throws Exception{
  String raw=q.read(SETTINGS,"get","global",key).trim();
  return "1".equals(raw)?1:"0".equals(raw)?0:UNKNOWN;
 }
 static int snapshot(FcmStatus.Query q)throws Exception{
  int usb=read(q,USB),wifi=read(q,WIFI);
  return usb<0||wifi<0?UNKNOWN:usb+2*wifi;
 }
 static int parse(String value){
  return value!=null&&value.length()==1&&value.charAt(0)>='0'&&value.charAt(0)<='3'?value.charAt(0)-'0':UNKNOWN;
 }
 static String names(int mask){
  switch(mask){
   case 1:return "USB debugging";
   case 2:return "Wireless debugging";
   case 3:return "USB debugging and Wireless debugging";
   default:return "";
  }
 }
 // Order matters. With debugging off first, Shizuku+ dies as if it had crashed: its Watchdog then
 // starts it again and turns Wireless debugging back on (seen on 13.7.0). So the worker leaves a
 // helper behind. It waits until this worker ($1) and the Shizuku+ server are gone, then turns off
 // only what was on ($2); USB is last because it ends adbd. If they are still running after about
 // 20 seconds it changes nothing. Fixed text: the arguments are two numbers.
 static final String HELPER="n=0; while [ -d /proc/$1 ] || pidof shizuku_plus_server >/dev/null; do "
  +"n=$((n+1)); [ $n -gt 200 ] && exit 1; sleep 0.1; done; "
  +"case $2 in 2|3) settings put global "+WIFI+" 0;; esac; "
  +"case $2 in 1|3) settings put global "+USB+" 0;; esac";
 static final String ARMED="armed";
 interface Launcher{void start(String... command)throws Exception;}
 static String arm(FcmStatus.Query q,int saved,int worker,Launcher launcher)throws Exception{
  if(saved<0||saved>3||worker<=1||snapshot(q)!=saved)return "Debugging status changed or unreadable. No settings changed.";
  if(saved!=0)launcher.start("/system/bin/setsid","/system/bin/sh","-c",HELPER,"hyperfix",""+worker,""+saved);
  return ARMED;
 }
 // Worker side: detached, so it outlives the worker and the ADB connection.
 static void launch(String... command)throws Exception{
  ProcessBuilder b=new ProcessBuilder(command);
  b.environment().remove("CLASSPATH");
  b.environment().put("PATH","/system/bin");
  java.io.File none=new java.io.File("/dev/null");
  b.redirectInput(none).redirectOutput(none).redirectError(none).start();
 }
 // Do not disable anything the user or manager enabled since the pause.
 static int restore(FcmStatus.Query q,int saved)throws Exception{
  if(saved<1||saved>3)return UNKNOWN;
  int before=snapshot(q);
  if(before==UNKNOWN)return UNKNOWN;
  int missing=saved&~before;
  if((missing&1)!=0)q.read(SETTINGS,"put","global",USB,"1");
  if((missing&2)!=0)q.read(SETTINGS,"put","global",WIFI,"1");
  return snapshot(q);
 }
}
