package app.hyperfix.android;
class Check {
 public static void main(String[] args) throws Exception {
 checkPower();
 checkAiMapping();
 GestureCheck.run();
 CircleTest.run();
 PauseTest.run();
 ProfileTest.run();
 SessionTest.run();
 // Morphe filters the exported APK VIEW handlers by declared installer permission.
 var doc=javax.xml.parsers.DocumentBuilderFactory.newInstance().newDocumentBuilder()
     .parse(new java.io.File("app/src/main/AndroidManifest.xml"));
 var xpath=javax.xml.xpath.XPathFactory.newInstance().newXPath();
 String attr="@*[name()='android:name']";
 String filter="//activity["+attr+"='.Installer' and @*[name()='android:exported']='true']/intent-filter"+
    "[action["+attr+"='android.intent.action.VIEW'] and category["+attr+"='android.intent.category.DEFAULT']"+
    " and data[@*[name()='android:scheme']='content'] and data[@*[name()='android:mimeType']='application/vnd.android.package-archive']]";
 if(!"true".equals(xpath.evaluate("boolean("+filter+" and //uses-permission["+attr+"='android.permission.REQUEST_INSTALL_PACKAGES'])",doc)))
    throw new AssertionError("APK installer discovery");
 policyChecks();
 insightsChecks();
 String physical="add device 3: /dev/input/event12\n  name:     \"gpio-keys\"\n  location: \"gpio-keys/input0\"\n    KEY (0001): 0073  02b1 \n";
 String virtual=physical.replace("event12","event8").replace("gpio-keys/input0","xiaomi-ai-remapper/pass-through");
 if(!"/dev/input/event12".equals(HardwareKey.physicalNode(virtual+physical)) ||
    HardwareKey.physicalNode(physical+physical)!=null || HardwareKey.physicalNode(virtual)!=null ||
    HardwareKey.physicalNode(physical.replace("02b1","0074"))!=null)throw new AssertionError("Nodo fisico");
 HardwareKey key=new HardwareKey();
 java.nio.ByteBuffer e=java.nio.ByteBuffer.allocate(24).order(java.nio.ByteOrder.LITTLE_ENDIAN);
 e.putShort(16,(short)1).putShort(18,(short)689);
 if(key.completed(e) || key.completed(e.putShort(18,(short)115).putInt(20,1)) ||
    key.completed(e.putShort(18,(short)689).putInt(20,0)) || key.completed(e.putInt(20,1)) ||
    key.completed(e.putInt(20,2)) || key.completed(e.putShort(16,(short)0).putInt(20,0)) ||
    !key.completed(e.putShort(16,(short)1)) || key.completed(e)) throw new AssertionError("Sequenza AI");
 if(HardwareKey.remapping(physical) || !HardwareKey.remapping(physical+virtual))
  throw new AssertionError("Rimappatura");
 for(long us:new long[]{120000,279999,280000,550000,1500000,-1}){
  key.completed(e.putLong(0,5).putLong(8,900000).putInt(20,1));
  long end=5900000+us;
  if(!key.completed(e.putLong(0,end/1000000).putLong(8,end%1000000).putInt(20,0)) ||
     key.shortPress()!=(us>=0 && us<280000))throw new AssertionError("Durata "+us);
 }
 Gestures g=new Gestures();
 if(g.pollTimeout(410000,Long.MAX_VALUE)!=-1 || g.pollTimeout(10,300010)!=300000 ||
    g.pollTimeout(300010,300010)!=0)throw new AssertionError("Scadenza ascolto");
 if(g.up(100000,100000,100)!=Gestures.Action.NONE || g.pollTimeout(100,Long.MAX_VALUE)!=300 ||
    g.pollTimeout(100,120)!=20 || g.expire(399)!=Gestures.Action.NONE ||
    g.expire(400)!=Gestures.Action.SINGLE || g.expire(401)!=Gestures.Action.NONE)
  throw new AssertionError("Singola");
 g.up(100000,100000,100);
 g.down(400000);
 if(g.expire(410)!=Gestures.Action.NONE || g.up(500000,100000,500)!=Gestures.Action.DOUBLE ||
    g.expire(999)!=Gestures.Action.NONE)throw new AssertionError("Doppia");
 if(g.up(1200000,280000,1200)!=Gestures.Action.LONG || g.expire(1600)!=Gestures.Action.NONE)
  throw new AssertionError("Lunga");
 // HyperOS takes over at 300 ms: a 400 ms press, even as a second press, never runs a Hyperfix action.
 g.up(1300000,100000,1300);g.down(1450000);
 if(g.up(1850000,400000,1850)!=Gestures.Action.LONG || g.expire(5000)!=Gestures.Action.NONE ||
    g.up(6000000,279999,6000)!=Gestures.Action.NONE || g.expire(6300)!=Gestures.Action.SINGLE)
  throw new AssertionError("Lunga di HyperOS");
 g.up(1800000,100000,1800);
 g.reset();
 if(g.expire(2300)!=Gestures.Action.NONE)throw new AssertionError("Annullamento");
 String battery="  AC powered: false\n  USB powered: false\n  status: 3\n  level: 80\n  scale: 100\n";
 String stats="  Start clock time: start\n  Time on battery: 1h 2s 10ms (90%) realtime\n  Time on battery screen off: 50m (80%) realtime\n";
 String begin=Discharge.snapshot(battery,stats,"Magic Rear",6000000);
 String end=Discharge.snapshot(battery.replace("80","78"),stats.replace("1h","2h").replace("50m","1h 50m"),"Magic Rear",9600000);
 String charging=battery.replace("false","true").replace("status: 3","status: 2").replace("80","78");
 String lastStats=stats.replace("1h","2h").replace("50m","1h 50m");
 String atPlug=Discharge.snapshot(charging,lastStats,"Magic Rear",9600000,true);
 if(!atPlug.equals(end) || Discharge.snapshot(charging,lastStats,"Magic Rear",9600000).startsWith("S|")
    || Discharge.snapshot(battery,lastStats,"Magic Rear",9600000,true).startsWith("S|")
    || !SessionStats.report(begin,SessionStats.capture(atPlug,charging,lastStats,"",9600000)).contains("Screen off"))throw new AssertionError("Power connected");
 if(!Discharge.compare(begin,end).contains("2.00 points/h") ||
    Discharge.compare(begin,end.replace("Magic Rear","Hyperfix"))!=null ||
    Discharge.compare(begin,end.replace("9600000","9800000"))!=null ||
    Discharge.compare(begin,end.replace("start","reset"))!=null ||
    !Discharge.plugged(battery.replace("false","true")) ||
    !Discharge.plugged(battery.replace("status: 3","status: 2")))throw new AssertionError("Scarica");
 if(!FcmStatus.millet("a.b, com.google.android.gms, c.d").equals("present") ||
    !FcmStatus.millet("com.google.android.gms.extra").equals("missing") ||
    !FcmStatus.millet("null").equals("unreadable") ||
    !FcmStatus.millet("Permission denied").equals("unknown format"))throw new AssertionError("MILLET");
 String tcp="  sl  local_address rem_address   st tx_queue rx_queue tr tm->when retrnsmt   uid  timeout inode\n"+
   "   0: 010200C0:B828 056433C6:146C 01 00000000:00000000 00:00000000 00000000 10255 0 1 1\n"+
   "   1: 010200C0:B829 056433C6:146D 01 00000000:00000000 00:00000000 00000000 10999 0 1 1\n";
 String gcm="SERVICE com.google.android.gms/.gcm.GcmService abc pid=1 user=0\n  Client:\n    DeviceID: SEGRETO\n"+
   "    streamId=1/1,connects=7,failedLogins=0\n    Is client connected: true\n"+
   "    12-15 20:19:03.531 net=1: Received a.b 0:111%SEGRETO\n"+
   "    12-15 20:19:03.883 net=1: Successful broadcast to a.b (id=0:111%SEGRETO time=3ms)\n"+
   "    12-15 21:22:00.773 net=1: Client Entering doze\n"+
   "    12-15 21:23:00.000 net=1: Received c.d 0:222%SEGRETO\n"+
   "    12-15 21:23:00.003 net=1: Failed to broadcast to stopped app c.d (id=0:222%SEGRETO time=3ms)\n"+
   "    12-15 21:26:13.596 net=1: Client Exiting doze\n    12-16 00:01:00.000 net=1: Received a.b 0:3%X\n";
 String gz="Settings:\nGreezer History : \n"+
   "2026-12-15T10:09:07.1 - LM FZ [10345] uid = [ 10296 10255 ]\n"+
   "2026-12-15T10:10:21.1 - FZ uid = 10255 pid = [ 9 ]  reason : tobg\n"+
   "2026-12-15T10:10:22.1 - FZ uid = 102550 pid = [ 9 ]\n"+
   "2026-12-15T21:36:17.2 - THAW uid = 10255 pid = [ 9 ]\n"+
   "IM mGmsLimitEnabled : false\n======== Greeze Stats ========\n"+
   "  [com.google.android.gms] uid=10255\n    frozen=0s  bg=79870s  live=80606s  rate=0.00\n"+
   "    latestNoControl: duration=115s reason=NO_RESTRICT_APP|whiteapp\n  [x.y] uid=10256\n";
 String fcm=FcmStatus.report(cmd -> switch(cmd[0]){
  case "/system/bin/settings" -> cmd[3].equals("MILLET_NO_RESTRICT_APP")?"a.b, com.google.android.gms":"x.y_com.google.android.gms";
  case "/system/bin/cmd" -> "system,"+FcmStatus.GOOGLE+",10255\nuser,"+FcmStatus.FIX+",10356\n";
  case "/system/bin/pm" -> cmd[3].equals("-U")?"package:com.google.android.gms.policy uid:1\npackage:com.google.android.gms uid:10255\n":"package:"+cmd[cmd.length-1]+"\n";
  case "/system/bin/pidof" -> cmd[1].endsWith(":guard")?"":"1234";
  case "/system/bin/cat" -> tcp;
  case "/system/bin/dumpsys" -> cmd[3].equals("greezer")?gz:gcm;
  default -> throw new AssertionError("Comando FCM imprevisto");
 });
 System.out.println(fcm);
 for(String want:new String[]{"Process · running\nDoze exemption · system","Process · not found\nDoze exemption · user","FCM socket · established, port 5228",
   "GMS client · connected","Connections counted by GMS · 7","GMS LOG 12-15 20:19 → 12-16 00:01","Received · 3\nDelivered · 1\nFailed · 1",
   "Received during Doze · 1","app stopped · 1 app\n  - c.d\n","HyperOS GMS limiter · off","GMS frozen · 0 s of 22 h 23 min",
   "via NO_RESTRICT_APP","GMS freezes · 2\nFreeze log · 12-15 10:09 → 21:36","PowerKeeper MILLET list · present","game list) · GMS present",
   "\nGREEZER\n","\nCONFIGURATION\n","\nGOOGLE PLAY SERVICES\nApp · enabled","\nHYPEROS FCM FIX\nApp · enabled"})
  if(!fcm.contains(want))throw new AssertionError("Stato FCM: "+want);
 // GcmService in the main process, no ".persistent" (Play Services on 22/12); then no process at all.
 for(String running:new String[]{FcmStatus.GOOGLE,FcmStatus.GOOGLE+".persistent",FcmStatus.GOOGLE+":snet"}){
  String r=FcmStatus.report(cmd->cmd[0].endsWith("/pm")?"package:"+cmd[cmd.length-1]+"\n":
    cmd[0].endsWith("/pidof")&&java.util.Arrays.asList(cmd).subList(1,cmd.length).contains(running)?"77\n":"");
  String gms=r.substring(r.indexOf("GOOGLE PLAY SERVICES"),r.indexOf("HYPEROS FCM FIX"));
  if(gms.contains("Process · running")==running.endsWith(":snet"))throw new AssertionError("Processo GMS: "+running);
 }
 if(fcm.contains("1234")||fcm.contains("SEGRETO")||fcm.contains("056433C6")||fcm.contains("10999"))throw new AssertionError("Dati FCM esposti");
 if(!FcmStatus.socket(tcp.replace(" 10255 "," 1 "),10255).equals("FCM socket · none established by GMS") || !FcmStatus.socket("Permission denied",1).contains("unreadable") ||
    !FcmStatus.gcm("No services").contains("not available") || !FcmStatus.night("null").equals("not set") ||
    !FcmStatus.night("com.google.android.gms.x").equals("GMS missing") || !FcmStatus.greezer("",1).contains("not available"))
  throw new AssertionError("Casi limite FCM");
 if(FcmStatus.report(cmd->"package:com.google.android.gms.extra").contains("· enabled") || !FcmStatus.report(cmd->"").contains("App · not installed"))
  throw new AssertionError("Stato FCM");
 if(!"com.google.android.gms".equals(FcmGuard.withGms("null\n")) || FcmGuard.withGms("a.b, com.google.android.gms")!=null ||
    FcmGuard.withGms("Permission denied")!=null || !"a.b, c.d, com.google.android.gms".equals(FcmGuard.withGms("a.b, c.d\n")) ||
    !FcmGuard.kept("a.b, c.d","c.d, a.b, com.google.android.gms") || FcmGuard.kept("a.b, c.d","a.b, com.google.android.gms"))
  throw new AssertionError("MILLET guard");
 for(boolean fixRunning:new boolean[]{true,false}){
  java.util.List<String> writes=new java.util.ArrayList<>();
  String[] millet={"a.b, c.d\n"};
  boolean[] socket={false};
  FcmStatus.Query q=cmd->{
   String c=String.join(" ",cmd);
   if(cmd[0].equals("/system/bin/pidof"))return fixRunning?"4321\n":"";
   if(c.startsWith("/system/bin/settings get system MILLET_NO_RESTRICT_APP"))return millet[0];
   if(c.startsWith("/system/bin/settings put system MILLET_NO_RESTRICT_APP ")){writes.add(c);millet[0]=cmd[4]+"\n";return "";}
   if(cmd[0].equals("/system/bin/pm"))return "package:com.google.android.gms uid:10255\n";
   if(cmd[0].equals("/system/bin/cat"))return socket[0]?tcp:tcp.replace(" 10255 "," 1 ");
   if(c.startsWith("/system/bin/dumpsys -t 10 activity service"))return gcm;
   if(c.equals("/system/bin/dumpsys -t 5 connectivity --short"))return "Active default network: 138\n";
   if(cmd[0].equals("/system/bin/am")||cmd[0].equals("/system/bin/dumpsys")){writes.add(c);return "";}
   throw new AssertionError("Comando guardia imprevisto: "+c);
  };
  FcmGuard.State st=new FcmGuard.State();
  FcmGuard.step(q,st,0,"01:00");
  FcmGuard.step(q,st,30000,"01:01");
  socket[0]=true;
  FcmGuard.step(q,st,60000,"01:02");
  FcmGuard.step(q,st,FcmGuard.GREEZER_MS,"01:15");
  if(fixRunning){
   if(!writes.isEmpty() || st.missingSeen!=4 || st.socketMissing!=2 || !st.mode.startsWith("observer"))throw new AssertionError("Osservatore: "+writes);
  }else{
   long puts=writes.stream().filter(w->w.contains(" put ")).count();
   long reconnects=writes.stream().filter(w->w.contains("GCM_RECONNECT")).count();
   long greezer=writes.stream().filter(w->w.contains("greezer IM GMS disable")).count();
   if(puts!=1 || st.repairs!=1 || reconnects!=1 || greezer!=2 || !millet[0].equals("a.b, c.d, com.google.android.gms\n"))
    throw new AssertionError("Protezione attiva: "+writes);
  }
  System.out.println(FcmGuard.describe(st,true));
 }
 {
  FcmGuard.State st=new FcmGuard.State();
  FcmGuard.collect(gcm,st);
  if(st.received!=0)throw new AssertionError("Baseline GMS");
  FcmGuard.collect(gcm+"    12-16 00:02:00.000 net=1: Client Entering doze\n    12-16 00:03:00.000 net=1: Received x.y 0:9%SEGRETO\n"
    +"    12-16 00:03:00.100 net=1: Successful broadcast to x.y (id=0:9%SEGRETO)\n    12-16 00:04:00.000 net=1: Client Exiting doze\n",st);
  FcmGuard.collect(gcm.replace("connects=7","connects=9")+"    12-16 00:04:00.000 net=1: Client Exiting doze\n",st);
  String d=FcmGuard.describe(st,true);
  if(st.received!=1 || st.dozeReceived!=1 || st.dozeWindows!=1 || st.delivered!=1 || !d.contains("New GMS connections · 2") || d.contains("SEGRETO") || d.contains("x.y"))
   throw new AssertionError("Storico GMS: "+d);
 }
 // No default network (Nighttime mode): socket gaps are not counted and no reconnect is sent.
 {
  java.util.List<String> writes=new java.util.ArrayList<>();
  FcmGuard.State st=new FcmGuard.State();
  FcmStatus.Query q=cmd->{
   String c=String.join(" ",cmd);
   if(cmd[0].equals("/system/bin/pidof"))return "";
   if(cmd[0].equals("/system/bin/settings"))return "a.b, com.google.android.gms\n";
   if(cmd[0].equals("/system/bin/pm"))return "package:com.google.android.gms uid:10255\n";
   if(cmd[0].equals("/system/bin/cat"))return tcp.replace(" 10255 "," 1 ");
   if(c.equals("/system/bin/dumpsys -t 5 connectivity --short"))return "NetworkProviders\nActive default network: none\n";
   if(c.contains("greezer"))return "";
   if(c.startsWith("/system/bin/dumpsys -t 10 activity service"))return gcm;
   writes.add(c);return "";
  };
  for(int i=0;i<3;i++)FcmGuard.step(q,st,i*30000L,"03:0"+i);
  String d=FcmGuard.describe(st,true);
  if(!writes.isEmpty() || st.socketMissing!=0 || st.noNetwork!=3 || st.reconnects!=0 || !d.contains("No network · 3 times, last 03:02"))
   throw new AssertionError("Senza rete: "+writes+"\n"+d);
 }
 {
  FcmHistory h=new FcmHistory();
  long t=java.time.LocalDate.of(2026,12,18).atTime(7,25).atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli();
  String offline="event="+(t-6*3600000L)+" OFFLINE \n";
  if(!h.morning().contains("No overnight"))throw new AssertionError(h.morning());
  h.restore(offline,t);
  if(!h.morning().contains("No return"))throw new AssertionError(h.morning());
  h.restore(offline+"event="+(t-5000)+" OFFLINE \nevent="+t+" ONLINE \nevent="+(t+1000)+" SENT a.b\nevent="+(t+2000)+" CONNECTED \nevent="+(t+3000)+" STOPPED x.y\nevent="+(t+900000)+" SENT x.y\n",t+900001);
  if(!h.morning().contains("01:25") || !h.morning().contains("Handoffs 1 · Failures 1") || !h.morning().contains("socket · 07:25"))throw new AssertionError(h.morning());
 }
 // Morning recovery: offline observed, then network confirmed with no socket -> one immediate reconnect, no duplicate.
 for(boolean fixRunning:new boolean[]{false,true})for(String online:new String[]{"Active default network: 138\n","unexpected output\n"}){
  java.util.List<String> writes=new java.util.ArrayList<>();
  String[] net={"Active default network: none\n"};
  boolean[] socket={false};
  FcmGuard.State st=new FcmGuard.State();
  FcmStatus.Query q=cmd->{
   String c=String.join(" ",cmd);
   if(cmd[0].equals("/system/bin/pidof"))return fixRunning?"4321\n":"";
   if(cmd[0].equals("/system/bin/settings"))return "a.b, com.google.android.gms\n";
   if(cmd[0].equals("/system/bin/pm"))return "package:com.google.android.gms uid:10255\n";
   if(cmd[0].equals("/system/bin/cat"))return socket[0]?tcp:tcp.replace(" 10255 "," 1 ");
   if(c.equals("/system/bin/dumpsys -t 5 connectivity --short"))return net[0];
   if(c.contains("greezer"))return "";
   if(c.startsWith("/system/bin/dumpsys -t 10 activity service"))return gcm;
   writes.add(c);return "";
  };
  FcmGuard.step(q,st,0,"05:00");FcmGuard.step(q,st,30000,"05:01");
  if(!writes.isEmpty())throw new AssertionError("Offline: "+writes);
  net[0]=online;
  FcmGuard.step(q,st,60000,"05:02");
  long first=writes.stream().filter(w->w.contains("GCM_RECONNECT")).count();
  FcmGuard.step(q,st,90000,"05:03");
  long second=writes.stream().filter(w->w.contains("GCM_RECONNECT")).count();
  boolean confirmed=online.contains("138");
  // Confirmed online + single writer: immediate request at the first sample and none at the second.
  // Unknown network state must not trigger either request.
  long expectFirst=!fixRunning&&confirmed?1:0, expectSecond=expectFirst;
  if(first!=expectFirst || second!=expectSecond || st.reconnects!=expectSecond)
   throw new AssertionError("Ritorno rete "+confirmed+" osservatore "+fixRunning+": "+first+"/"+second+" "+writes);
  if(!confirmed){
   net[0]="Active default network: 139\n";
   FcmGuard.step(q,st,120000,"05:04");
   if(st.reconnects!=(fixRunning?0:1))throw new AssertionError("Recovery after unknown network");
  }
  if(!fixRunning&&confirmed){
   // Prolonged attempts survive in Nighttime mode, and an already established socket sends nothing.
   st.night=true;
   for(int i=4;i<=40;i++)FcmGuard.step(q,st,i*30000L,"05:"+i);
   long all=writes.stream().filter(w->w.contains("GCM_RECONNECT")).count();
   if(all!=3)throw new AssertionError("Tentativi prolungati: "+all);
   writes.clear();socket[0]=true;FcmGuard.step(q,st,50*30000L,"06:00");
   if(!writes.isEmpty() || st.offlineSeen)throw new AssertionError("Socket presente: "+writes);
  }
 }
 // A message retried on each reconnect counts once.
 {
  FcmGuard.State st=new FcmGuard.State();
  FcmGuard.collect(gcm,st);
  String f="    12-16 00:0%d:00.000 net=1: Failed to broadcast to stopped app x.y (id=0:7%%SEGRETO time=1ms priority=NORMAL)\n";
  FcmGuard.collect(gcm+String.format(f,5)+String.format(f,6)+String.format(f,7).replace("0:7%","0:8%"),st);
  if(st.failed!=2)throw new AssertionError("Fallimenti ripetuti: "+st.failed);
  String r=FcmStatus.gcm(gcm+"    12-16 00:05:00.000 net=1: Disconnect since no networks are available\n"+String.format(f,6)+String.format(f,7)
    +"    12-16 07:08:27.592 net=-1: Active network is now GcmNetwork{137 Cell(0)}\n");
  if(!r.contains("Phone offline · 1 period\nLast offline · 12-16 00:05 → 07:08") || !r.contains("Failed · 2") || r.contains("SEGRETO"))
   throw new AssertionError("Registro senza rete: "+r);
 }
 // Auto unstop: only chosen apps that are stopped, only as the single writer.
 for(boolean fixRunning:new boolean[]{true,false}){
  java.util.List<String> unstopped=new java.util.ArrayList<>();
  FcmGuard.State st=new FcmGuard.State();
  st.started=1;
  st.unstop=FcmGuard.packages(" a.chosen, b.running ,bad name;rm,x, c.notstopped ,a.chosen");
  if(!st.unstop.equals(java.util.List.of("a.chosen","b.running","c.notstopped")))throw new AssertionError("Elenco app: "+st.unstop);
  FcmGuard.step(cmd->{
   String c=String.join(" ",cmd);
   if(cmd[0].equals("/system/bin/pidof"))return fixRunning?"1\n":"";
   if(cmd[0].equals("/system/bin/settings"))return "com.google.android.gms\n";
   if(c.equals("/system/bin/cmd package list packages -U --user 0 --show-stopped"))
    return "package:a.chosen stopped="+unstopped.isEmpty()+" uid:10001\npackage:z.other stopped=true uid:10002\npackage:c.notstopped stopped=false uid:10003\n";
   if(c.startsWith("/system/bin/cmd package unstop --user 0 ")){unstopped.add(cmd[5]);return "";}
   return "";
  },st,0,"09:00");
  if(fixRunning?!unstopped.isEmpty():!unstopped.equals(java.util.List.of("a.chosen")) || st.unstopped!=1 || !FcmGuard.describe(st,true).contains("WAKE CLOSED APPS\nApps chosen · 3\nWake-ups · 1, last 09:00"))
   throw new AssertionError("Auto unstop: "+unstopped);
  if(!fixRunning && FcmGuard.load(FcmGuard.save(st)).unstopped!=1)throw new AssertionError("Riattivazioni salvate");
 }
 {
  FcmGuard.State st=new FcmGuard.State();
  st.unstop=java.util.List.of("a.chosen");
  if(FcmGuard.recoverStopped(cmd->"Unknown option",st,"10:00")||!st.lastError.contains("Cannot read"))throw new AssertionError("Unreadable stopped status");
  FcmGuard.recoverStopped(cmd->"package:a.chosen uid:10001 stopped=true",st,"10:01");
  if(st.unstopped!=0||st.history.latest().get(0).kind!=FcmHistory.Kind.UNVERIFIED)throw new AssertionError("Unverified unstop");
 }
 // Counters survive a worker restart; GMS's connect counter may restart after a reboot.
 {
  FcmGuard.State st=new FcmGuard.State();
  st.started=1797400000000L;st.checks=26;st.noNetwork=5;st.lastNoNetwork="05:37";st.lastMilletEvent="01:00 · GMS assente · ripristinato";
  FcmGuard.collect(gcm,st);
  FcmGuard.State back=FcmGuard.load(FcmGuard.save(st));
  if(back==null || back.checks!=26 || back.noNetwork!=5 || !back.lastNoNetwork.equals("05:37") || back.started!=st.started
     || !back.lastMilletEvent.equals(st.lastMilletEvent) || !back.lastEvent.equals(st.lastEvent) || back.connectsLast!=7)
   throw new AssertionError("Storico salvato: "+FcmGuard.save(st));
  FcmGuard.collect(gcm.replace("connects=7","connects=3"),back);
  if(back.connectsNew!=3 || !FcmGuard.describe(back,true).contains("New GMS connections · 3") || FcmGuard.save(back).contains("SEGRETO"))
   throw new AssertionError("Contatore GMS azzerato");
  if(FcmGuard.load(null)!=null || FcmGuard.load("x=1")!=null || FcmGuard.load("v=1\nchecks=abc\nstarted=5\n")!=null)
   throw new AssertionError("Storico non valido");
 }
 // PowerKeeper rewrites between the two reads: no write.
 {
  String[] reads={"a.b\n","a.b, x.y\n"};int[] n={0};boolean[] put={false};
  FcmGuard.State st=new FcmGuard.State();
  FcmGuard.step(cmd->{
   if(cmd[0].equals("/system/bin/pidof"))return "";
   if(cmd[0].equals("/system/bin/settings"))
    {if(cmd[1].equals("put"))put[0]=true;return reads[Math.min(n[0]++,1)];}
   return "";
  },st,0,"02:00");
  if(put[0] || !st.lastMilletEvent.contains("retry later"))throw new AssertionError("Compare and set");
 }
 // Monet: the worker only writes values rebuilt from a validated spec.
 {
  String backup="{\"android.theme.customization.color_source\":\"preset\",\"android.theme.customization.theme_style\":\"TONAL_SPOT\",\"android.theme.customization.color_both\":\"0\",\"_applied_timestamp\":1704067200000,\"android.theme.customization.system_palette\":\"34846F\"}";
  String wall="{\"android.theme.customization.color_source\":\"home_wallpaper\",\"android.theme.customization.theme_style\":\"TONAL_SPOT\",\"android.theme.customization.color_both\":\"1\",\"_applied_timestamp\":1704067200001}";
  if(!"preset|TONAL_SPOT|34846F|0".equals(Monet.spec(backup)) || !"home_wallpaper|TONAL_SPOT||1".equals(Monet.spec(wall)) ||
     !"home_wallpaper|TONAL_SPOT||1".equals(Monet.spec("null")) || !Monet.describe(backup).equals("Fixed colour #34846F · style Tonal spot (default)"))
   throw new AssertionError("Lettura Monet");
  String j=Monet.json(Monet.spec(backup),5);
  if(!Monet.spec(backup).equals(Monet.spec(j)) || !j.endsWith("\"_applied_timestamp\":5}") || !j.contains("system_palette\":\"34846F"))
   throw new AssertionError("Ripristino Monet "+j);
  String w=Monet.json(Monet.with(Monet.spec(backup),"home_wallpaper",null,null),6);
  if(w.contains("system_palette") || !w.contains("home_wallpaper") || !w.contains("color_both\":\"0"))throw new AssertionError("Sfondo "+w);
  if(!"preset|VIBRANT|1E6FD9|1".equals(Monet.with(Monet.with(Monet.spec(wall),"preset",null,"1E6FD9"),null,"VIBRANT",null)))
   throw new AssertionError("Modifica Monet");
  for(String bad:new String[]{"preset|TONAL_SPOT|12345|1","preset|TONAL_SPOT|12345G|1","home_wallpaper|TONAL_SPOT|34846F|1",
     "home_wallpaper|NOPE||1","home_wallpaper|TONAL_SPOT||2","x\",\"y|TONAL_SPOT||1","preset|TONAL_SPOT|34846F\"}|1",null})
   if(Monet.json(bad,1)!=null)throw new AssertionError("Monet non valido "+bad);
  if(Monet.spec("{\"android.theme.customization.color_source\":\"preset\",\"android.theme.customization.system_palette\":\"zz\"}")!=null)
   throw new AssertionError("Valore sconosciuto");
 }
 // AI key actions: only known ids, valid package names and each key once.
 {
  KeyActions.Config d=KeyActions.parse(KeyActions.DEFAULT);
  if(d==null || !d.single.equals("circle") || !d.twice.equals("camera") || d.locked || d.vibrate || !d.format().equals(KeyActions.DEFAULT))
   throw new AssertionError("Azioni predefinite");
  KeyActions.Config c=KeyActions.parse("single=torch;double=app:com.android.chrome;locked=1;vibrate=1");
  if(c==null || !c.twice.equals("app:com.android.chrome") || !c.locked || !c.vibrate || KeyActions.parse(c.format())==null)
   throw new AssertionError("Azioni scelte");
  for(String bad:new String[]{null,"","single=rm","single=app","single=app:x;y","single=app:com.x y","single=app:noDots","single=torch;single=camera",
    "locked=2","vibrate=yes","extra=1","single=app:com.a;double=camera;locked=0;vibrate=0;x","single=app:"+"a.b".repeat(60)})
   if(KeyActions.parse(bad)!=null)throw new AssertionError("Azione non valida accettata: "+bad);
  if(!KeyActions.safe("torch") || !KeyActions.safe("camera") || KeyActions.safe("app:com.android.chrome") || KeyActions.safe("circle"))
   throw new AssertionError("Azioni a schermo bloccato");
  if(KeyActions.IDS.length!=KeyActions.NAMES.length || !KeyActions.name("none").equals("No action"))throw new AssertionError("Nomi azioni");
  Gestures q=new Gestures();q.doubleEnabled=false;q.down(0);
  if(q.up(100000,100000,100)!=Gestures.Action.SINGLE || q.expire(10000)!=Gestures.Action.NONE || q.up(1000000,600000,1000)!=Gestures.Action.LONG)
   throw new AssertionError("Pressione singola immediata");
 }
 String p="package:com.google.android.gms uid:10234\npackage:com.google.android.googlequicksearchbox uid:10432\npackage:other uid:10333\npackage:app.hyperfix.android uid:10333";
 if(!Report.brief("1d 14h 51m 14s 15ms (96.3%) realtime, 17h uptime",false).equals("1d 14h") || !Report.brief("15h 22m 12s 158ms (39.6%) 190x",true).equals("15h 22m (39.6%)")
    || !Report.brief("476ms",false).equals("476ms") || !Report.brief("",false).equals("—"))throw new AssertionError("Durate");
 String r=Report.parse(p,"Time on battery: 20h\n Estimated power use (mAh):\n Uid u0a234: 5.32 ( cpu=1 )\n Uid 10333: 12.3\n u0a234:\n TOTAL wake: 7s 345ms blamed partial, 1m 11s 84ms actual partial\n");
 System.out.println(r);
 for(String file:args){
  String report=Report.parse(p,java.nio.file.Files.readString(java.nio.file.Path.of(file)));
  if(!report.contains("Play Services · 4.3 mAh") ||
     !report.contains("Google · —") || report.contains("112.0 mAh"))
   throw new AssertionError(report);
 }
 if(!r.contains("TRACKED APPS\nHyperfix (shared UID) · 12.3 mAh\nPlay Services · 5.3 mAh\n  Partial wakelocks · 1m 11s\nGoogle · —")||!r.contains("TOP 10 APPS\nShared UID 10333 · 12.3 mAh\nPlay Services · 5.3 mAh")||!r.contains("On battery · 20h\nScreen on · —")||r.contains("package:")||!Report.parse(p,"").contains("No mAh"))throw new AssertionError();
 String shared=Report.share(r);
 if(!shared.contains("Hyperfix (shared UID) · 12.3 mAh") || shared.contains("10333") || shared.contains("Play Services") || shared.contains("TOP 10") || shared.contains("package:"))throw new AssertionError(shared);
 java.util.function.BiFunction<String,String,String> alarm=(head,rest)->"    "+head+"\n      tag="+rest.split("@")[0]+"\n      whenElapsed="+rest.split("@")[1]+" maxWhenElapsed=+1h\n      operation=PendingIntent{1: x}\n";
 String dump="Current Alarm Manager state:\n  Next alarm clock information: \n    user:0 time:1797490800000 = 2026-12-17 07:00:00 = +12h50m3s1ms\n  \n  5 pending alarms: \n"
  +alarm.apply("ELAPSED #1: Alarm{a type 3 origWhen 1 whenElapsed 2 android}","*alarm*:miui.intent.action.CHECK_TIME_UP@+3h2m")
  +alarm.apply("RTC #2: Alarm{b type 1 origWhen 1 whenElapsed 2 android}","*alarm*:android.intent.action.DATE_CHANGED@+5h1m")
  +alarm.apply("ELAPSED #3: Alarm{c type 3 origWhen 1 whenElapsed 2 android}","*alarm*:TIME_TICK@+20s")
  +alarm.apply("RTC_WAKEUP #4: Alarm{d type 0 origWhen 1 whenElapsed 2 com.example.notes}","*walarm*:com.example.notes.REMINDER@+2h")
  +alarm.apply("ELAPSED #5: Alarm{e type 3 origWhen 1 whenElapsed 2 com.android.nfc}","*alarm*:android.nfc.WATCHDOG@-34s974ms")
  +"  LazyAlarmStore stats:\n    tag=*alarm*:ignored\n";
 String strip="[^\n]*\n(      [^\n]*\n){3}";
 AlarmList before=AlarmList.parse(dump);
 AlarmList after=AlarmList.parse(dump.replace("+12h50m3s1ms","+12h50m1s7ms")
   .replaceAll("    ELAPSED #1:"+strip,"").replaceAll("    RTC #2:"+strip,"").replaceAll("    ELAPSED #5:"+strip,""));
 if(before.pending.size()!=5 || before.find(AlarmList.DRM)==null || before.find(AlarmList.DRM).in!=10920000L || after.find(AlarmList.DRM)!=null
    || !AlarmList.lost(before,after,true).equals(java.util.List.of("android.intent.action.DATE_CHANGED"))
    || !AlarmList.lost(before,after,false).isEmpty() || !before.clocks.equals(after.clocks) || before.count(true)!=3 || after.count(true)!=1
    || AlarmList.duration("--")!=Long.MAX_VALUE || AlarmList.duration("-1m5ms")!=-60005L)
  throw new AssertionError("Allarmi prima/dopo il blocco del controllo dei temi: "+AlarmList.lost(before,after,true)+" "+after.pending.size());
 AlarmList gone=AlarmList.parse(dump.replace("com.example.notes}","com.example.notes2}"));
 if(!AlarmList.lost(before,gone,false).equals(java.util.List.of("com.example.notes.REMINDER (com.example.notes)")))throw new AssertionError("Allarmi di altre app");
 }
 static void policyChecks()throws Exception{
  String pkg="org.example.chat",gms=FcmStatus.GOOGLE;
  String games="a.game_b.game";
  if(!FcmPolicy.night(games,true).equals(games+"_"+gms) ||
     !FcmPolicy.night(games+"_"+gms,true).equals(games+"_"+gms) ||
     !FcmPolicy.night(games+"_"+gms,false).equals(games))throw new AssertionError("Night entries");
  String raw="cpu:true;broadcastctrl:true#"+pkg+"/a.ACTION#other.app/ALL;";
  java.util.List<String> apps=java.util.List.of(pkg,"other.app");
  String merged=FcmPolicy.rules(raw,apps);
  if(!merged.startsWith(raw)||!merged.endsWith(pkg+"/a.ACTION,"+FcmPolicy.RECEIVE)||
     !merged.equals(FcmPolicy.rules(merged,apps))||
     !raw.equals(FcmPolicy.rules(merged,java.util.List.of()))||
     !"broadcastctrl:false".equals(FcmPolicy.rules("broadcastctrl:false",apps)))
    throw new AssertionError("Aurogon preservation");
  for(String invalid:new String[]{"","Permission denied","broadcastctrl:maybe","broadcastctrl:true#broken","x\ny"}){
   try{FcmPolicy.rules(invalid,apps);throw new AssertionError("Unsafe value");}
   catch(IllegalArgumentException expected){}
  }
  String[] value={"null"};int[] writes={0};
  FcmStatus.Query q=cmd->{
   if(cmd[3].equals("get"))return value[0]+"\n";
   writes[0]++;value[0]=cmd[3].equals("delete")?"null":cmd[6];return "";
  };
  FcmGuard.State st=new FcmGuard.State();st.repairPolicies(q);
  if(writes[0]!=0)throw new AssertionError("Default must not write");
  st.night=true;st.repairPolicies(q);st.repairPolicies(q);
  if(writes[0]!=1||!value[0].equals(gms))throw new AssertionError("Night idempotence");
  value[0]=games;st.repairPolicies(q);
  if(writes[0]!=2||!value[0].equals(games+"_"+gms))throw new AssertionError("Repair");
  int[] reads={0};
  st.repairPolicies(cmd->{if(!cmd[3].equals("get"))throw new AssertionError("Lost concurrent update");return ++reads[0]==1?games:"another.game";});
  if(st.policyError.isEmpty())throw new AssertionError("Missing warning");
  if(!"exempt".equals(FcmPolicy.powerStatus("user,"+pkg+",123",pkg))||
     !"optimised".equals(FcmPolicy.powerStatus("user,"+pkg+".other,123",pkg))||
     !"unknown".equals(FcmPolicy.powerStatus("Permission denied",pkg)))throw new AssertionError("Battery");
  for(String req:new String[]{"autoOn:android","powerOn:org.bad;cmd","write:"+pkg,"powerOff:"+gms})
   FcmPolicy.control(cmd->{throw new AssertionError("Unexpected command");},req);
  String observed=FcmPolicy.control(cmd->{
    if(cmd[0].endsWith("pidof"))return "999";
    if(cmd[1].equals("package"))return "package:"+pkg;
    throw new AssertionError("Observer must not change apps");
  },"autoOn:"+pkg);
  if(!observed.contains("Another"))throw new AssertionError("Observer");
  java.util.Map<String,String> ops=new java.util.HashMap<>();
  boolean[] refuse={true},exempt={false};
  FcmStatus.Query device=cmd->{
   if(cmd[0].endsWith("pidof"))return "";
   if(cmd[1].equals("package"))return "package:"+pkg+"\n";
   if(cmd[1].equals("deviceidle")){
    if(cmd.length==4)exempt[0]=cmd[3].equals("+"+pkg);
    return "system,android,1000\n"+(exempt[0]?"user,"+pkg+",10001\n":"");
   }
   if(!cmd[1].equals("appops")||!cmd[5].equals(pkg))throw new AssertionError("Unexpected target");
   String code=cmd[6];
   if(cmd[2].equals("set")&&(!refuse[0]||!code.equals("10053")))ops.put(code,cmd[7]);
   return "MIUIOP: "+ops.getOrDefault(code,"ignore");
  };
  if(!FcmPolicy.control(device,"autoOn:"+pkg).contains("unchanged")||!"ignore".equals(ops.get("10008")))
   throw new AssertionError("Autostart partial rollback");
  refuse[0]=false;
  if(!FcmPolicy.control(device,"autoOn:"+pkg).equals("OK|allow|optimised")||
     !FcmPolicy.control(device,"powerOn:"+pkg).equals("OK|allow|exempt")||
     !FcmPolicy.control(device,"autoOff:"+pkg).equals("OK|ignore|exempt")||
     !FcmPolicy.control(device,"powerOff:"+pkg).equals("OK|ignore|optimised"))
   throw new AssertionError("App control readback");
 }
 static void insightsChecks(){
  long now=java.time.LocalDateTime.of(2026,1,1,1,0).atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli();
  String events="12-30 23:00:00.000 net=1: Received stale.app token\n"+
   "12-31 23:59:59.000 net=2: Received x.y secret1\n"+
   "12-31 23:59:59.000 net=2: Received x.y secret2\n"+
   "01-01 00:01:00.000 net=3: Failed to broadcast to stopped app x.y (id=SECRET)\n"+
   "01-01 00:02:00.000 net=3: Client Entering doze\n";
  FcmHistory h=new FcmHistory();h.ingest(events,now);h.ingest(events,now);
  String encoded=h.encode(now);
  if(h.latest().size()!=4||encoded.contains("stale")||encoded.toLowerCase().contains("secret")||
     h.latest().get(1).kind!=FcmHistory.Kind.STOPPED)throw new AssertionError("24h history");
  FcmHistory restored=new FcmHistory();restored.restore(encoded,now);restored.ingest(events,now);
  if(!restored.encode(now).equals(encoded)||restored.encode(now+FcmHistory.DAY).contains("event="))throw new AssertionError("History retention");
  FcmHistory erase=new FcmHistory();erase.clear();
  String recent=java.time.LocalDateTime.now().minusSeconds(10).format(java.time.format.DateTimeFormatter.ofPattern("MM-dd HH:mm:ss.SSS"));
  erase.ingest(recent+" net=1: Received a.b secret",System.currentTimeMillis());
  if(!erase.latest().isEmpty())throw new AssertionError("History clear");
  String raw="Discharge: 200 mAh\nScreen on discharge: 120 mAh\nScreen off discharge: 80 mAh\n"+
    "Device full idling: 12m 10s (10%) 2x\nScreen on: 10m (10%) 4x\nAmount discharged while screen on: 4\n"+
    "Estimated power use (mAh):\n UID u0a201: 8.00 fg: 3.2 (20m) bg: 1.1 (10m)\n UID u0a204: 100\n"+
    "Per-app mobile ms per packet:\n UID u0a201: 108\n";
  String packages="package:a.chat uid:10201\npackage:b.game uid:10204\n";
  String a=SessionStats.capture("S|test|0|w|82|3600000|1800000","temperature: 245\n  Charge counter: 4200000",raw,packages,now);
  String b=SessionStats.capture("S|test|3600000|w|77|7200000|4500000","temperature: 256\n  Charge counter: 3955000",
   raw.replace("200 mAh","450 mAh").replace("120 mAh","220 mAh").replace("8.00","12.50").replace("3.2 (20m)","5.2 (25m)").replace("4x","7x").replace("on: 4","on: 6"),packages,now+3600000);
  String report=SessionStats.report(a,b);
  SessionStats.Live live=SessionStats.preview(a,b);
  if(live.on!=900000 || live.off!=2700000 || live.from!=82 || live.to!=77 ||
     !live.rate.equals("5.00 pts/h") || !live.total.equals("250.00 mAh") ||
     !live.temperature.equals("25.6 °C") || !live.display.contains("Screen on") ||
     !live.standby.contains("Deep Doze") || !live.apps[1].startsWith("a.chat|4.5|") ||
     SessionStats.preview(a,a)!=null || SessionStats.preview(a,b.replace("|w|","|reset|"))!=null ||
     SessionStats.preview(a,b.replace("|77|","|76|")).to!=76 || !report.equals(SessionStats.report(a,b)))
     throw new AssertionError("Live measurement isolation");
  for(String match:new String[]{"Charge counter drop · 245.00 mAh","250.00 mAh","Screen on · 15m","Screen off · 45m","2 pts","400.0 mAh/h","Screen activations · 3","a.chat|4.5|2.0|300000","24.5 → 25.6"})
   if(!report.contains(match))throw new AssertionError(match+" missing in "+report);
  if(report.contains("b.game")||SessionStats.report(a,b.replace("|w|","|reset|"))!=null||
    SessionStats.report(a,b.replace("a.chat","other.pkg")).contains("other.pkg"))throw new AssertionError("Session isolation");
 }
 static void checkPower()throws Exception{
  class Fake implements FcmStatus.Query{
   String value="null";int writes;boolean enabled=true;
   public String read(String... c){
    if(c[0].endsWith("/pm"))return enabled?"package:com.google.android.apps.walletnfcrel":"";
    if(!c[1].equals("--user") || !c[2].equals("0"))throw new AssertionError();
    if(c[4].equals("secure")){
     if(!c[3].equals("get"))throw new AssertionError();
     if(c[5].equals("voice_recognition_service"))return enabled?"com.google.android.tts/Test":"null";
     if(c[5].startsWith("nfc"))return "null";
     return "com.google.android.googlequicksearchbox/com.google.android.voiceinteraction.GsaVoiceInteractionService";
    }
    if(!c[5].equals("long_press_power_key")&&!c[5].equals("double_click_power_key"))throw new AssertionError();
    if(c[3].equals("get"))return value;
    writes++;value=c[3].equals("delete")?"null":c[6];return "";
   }
  }
  for(PowerShortcut s:PowerShortcut.values()){
   Fake f=new Fake();
   f.value=s.target;
   f.enabled=false;
   if(!"OK".equals(PowerShortcut.handle(f,s+":disable")) || !f.value.equals("none"))throw new AssertionError();
   PowerShortcut.handle(f,s+":disable");
   PowerShortcut.handle(f,s+":apply:none");
   PowerShortcut.handle(f,s+":disable:launch_camera");
   if(f.writes!=1)throw new AssertionError();
   f.enabled=true;
   if(!"OK".equals(PowerShortcut.handle(f,s+":apply:none")) || !s.target.equals(f.value))throw new AssertionError();
   f.value="launch_camera";
   PowerShortcut.handle(f,s+":disable");
   if(f.writes!=2 || !f.value.equals("launch_camera"))throw new AssertionError();
   f=new Fake();
   if(!PowerShortcut.handle(f,s.name()).equals(s==PowerShortcut.GEMINI?"null:11":"null:10"))throw new AssertionError();
   f.enabled=false;
   PowerShortcut.handle(f,s+":apply:null");
   f.enabled=true;
   PowerShortcut.handle(f,s+":apply:none");
   PowerShortcut.handle(f,s+":restore:none;id");
   if(f.writes!=0 || !"OK".equals(PowerShortcut.handle(f,s+":apply:null")) || !s.target.equals(f.value))throw new AssertionError();
   PowerShortcut.handle(f,s+":apply:null");
   if(f.writes!=1 || !"OK".equals(PowerShortcut.handle(f,s+":restore:null")) || !f.value.equals("null"))throw new AssertionError();
  }
 }
 // Moving screenshots out of DCIM, on real files in a temporary folder.
 static void checkShots()throws Exception{
  for(String n:new String[]{"Screenshot_1.png","a.JPG","b.jpeg","c.webp"})if(!Shots.image(n))throw new AssertionError(n);
  for(String n:new String[]{".pending-1798669038-S.png",".trashed-1-S.png","S.pending.png","S.png.tmp","S.mp4",".nomedia",".png"})if(Shots.image(n))throw new AssertionError(n);
  java.io.File root=java.nio.file.Files.createTempDirectory("shots").toFile();
  java.io.File from=new java.io.File(root,"DCIM/Screenshots"),to=new java.io.File(root,"Pictures/Screenshots");
  long t=1798064000000L;
  Shots none=new Shots(from,to,t);
  if(none.pass(t)!=-1 || none.waiting()!=0 || to.exists())throw new AssertionError("Missing folder");
  from.mkdirs();to.mkdirs();
  shot(from,"old.png","old",t-60000);shot(from,"new.png","new",t+500);shot(from,".pending-1-p.png","p",t+500);shot(from,"clip.mp4","v",t+500);
  shot(to,"new.png","kept",t-90000);
  Shots s=new Shots(from,to,t+700); // Same second as the switch: the file date has no milliseconds on some systems.
  if(s.pass(t+1000)!=Shots.SETTLE_MS || s.moved!=0)throw new AssertionError("Moved too early");
  if(s.pass(t+2000)!=Shots.SETTLE_MS-1000)throw new AssertionError("Wait");
  // Still being written: the wait starts again.
  shot(from,"new.png","new, longer",t+2000);
  if(s.pass(t+4000)!=Shots.SETTLE_MS || s.moved!=0)throw new AssertionError("Moved while changing");
  if(s.pass(t+7000)!=-1 || s.moved!=1 || s.last!=t+7000 || !s.error.isEmpty())throw new AssertionError("Not moved");
  if(!text(to,"new.png").equals("kept") || !text(to,"new (1).png").equals("new, longer") || new java.io.File(to,"new (1).png").lastModified()!=t+2000)
   throw new AssertionError("Name or date");
  if(s.waiting()!=1 || !new java.io.File(from,"old.png").exists() || !new java.io.File(from,".pending-1-p.png").exists() || !new java.io.File(from,"clip.mp4").exists())
   throw new AssertionError("Touched other files");
  // Empty files wait; existing ones move only on request.
  shot(from,"empty.png","",t+8000);
  s.pass(t+9000);
  if(s.pass(t+20000)!=Shots.SETTLE_MS || s.moved!=1)throw new AssertionError("Empty file");
  new java.io.File(from,"empty.png").delete();
  if(new Shots(from,to,0).all(t+30000)!=1 || !text(to,"old.png").equals("old") || s.waiting()!=0)throw new AssertionError("Existing files");
  // The target cannot be created: the file stays and the reason is shown.
  shot(from,"x.png","x",t+40000);
  Shots bad=new Shots(from,new java.io.File(from,"clip.mp4/no"),t);
  bad.pass(t+41000);
  if(bad.pass(t+45000)!=-1 || bad.moved!=0 || bad.error.isEmpty() || !new java.io.File(from,"x.png").exists())throw new AssertionError("Failure");
  try(java.util.stream.Stream<java.nio.file.Path> w=java.nio.file.Files.walk(root.toPath())){w.sorted(java.util.Comparator.reverseOrder()).forEach(p->p.toFile().delete());}
 }
 static void shot(java.io.File dir,String name,String text,long date)throws Exception{
  java.io.File f=new java.io.File(dir,name);
  java.nio.file.Files.write(f.toPath(),text.getBytes());
  if(!f.setLastModified(date))throw new AssertionError();
 }
 static String text(java.io.File dir,String name)throws Exception{return new String(java.nio.file.Files.readAllBytes(new java.io.File(dir,name).toPath()));}
 static void checkAiMapping()throws Exception{
  String[] value={"zen_mode"};int[] changes={0};
  FcmStatus.Query q=cmd->{
   if(cmd[0].equals("/system/bin/am")&&cmd[1].equals("get-current-user"))return "0";
   if(!cmd[0].equals("/system/bin/settings")||!cmd[1].equals("--user")||!cmd[2].equals("0")
     || !cmd[4].equals("system")||!cmd[5].equals("long_press_mi_ai_key"))throw new AssertionError();
   if(cmd[3].equals("get"))return value[0];
   if(!cmd[3].equals("put")||cmd.length!=7)throw new AssertionError();
   changes[0]++;value[0]=cmd[6];return "";
  };
  if(!AiMapping.handle(q,"release").equals("none")||!AiMapping.handle(q,"restore").equals("zen_mode"))throw new AssertionError();
  value[0]="unrecognized";
  for(String op:new String[]{"restore","release","release;id","none"})AiMapping.handle(q,op);
  if(changes[0]!=2)throw new AssertionError("Unexpected AI assignment");
  KeyActions.Config c=KeyActions.parse("single=circle;double=camera;locked=1;vibrate=1");
  if(!"system".equals(c.hold)||!c.locked||!c.vibrate)throw new AssertionError("Legacy config");
  c.single="circle";c.twice="camera";c.hold="torch";
  if(!KeyActions.parse(c.format()).format().equals(c.format()))throw new AssertionError("Round trip");
  for(String id:KeyActions.IDS)if(!id.equals("app") && KeyActions.parse("hold="+id)==null)throw new AssertionError(id);
  for(String id:new String[]{"circle","system"})if(KeyActions.safe(id))throw new AssertionError();
  for(String raw:new String[]{"single=voice","double=system","hold=1","hold=voice;hold=none","hold=app:com.bad x","hold=stop"})
   if(KeyActions.parse(raw)!=null)throw new AssertionError(raw);
 }
}
