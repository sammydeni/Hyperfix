package app.hyperfix.android;

import java.util.ArrayList;
import java.util.List;

// AI key gestures with hold, on simulated input events (no device). Sim follows KeyReader.read:
// all pending events of a batch first, then expire() until NONE.
class GestureCheck {
 static final int SYN=Gestures.Key.EV_SYN,KEY=Gestures.Key.EV_KEY,AI=Gestures.Key.CODE;

 static final class Sim {
  final Gestures g=new Gestures();
  final Gestures.Key k=new Gestures.Key();
  final List<String> out=new ArrayList<>();
  Gestures.Hold mode=Gestures.Hold.SYSTEM;
  boolean refuse;  // AiPolicy.free() false or phone locked when the voice start is due
  void add(Gestures.Action a){
   if(a==Gestures.Action.NONE)return;
   if(a==Gestures.Action.HOLD_START && refuse){g.notStarted();out.add("REFUSED");return;}
   out.add(a.name());
  }
  Sim ev(int type,int code,int value,long us,long now){
   int r=k.feed(type,code,value,us);
   if(r==Gestures.Key.DROPPED){if(g.cancel())out.add("STOP");}
   else if(r==Gestures.Key.PRESS)add(g.press(us,now,mode));
   else if(r==Gestures.Key.RELEASE)add(g.up(us,k.durationUs(),now));
   return this;
  }
  Sim down(long ms){return down(ms,ms);}
  Sim down(long ms,long now){return ev(KEY,AI,1,ms*1000,now);}
  Sim up(long ms){return up(ms,ms);}
  Sim up(long ms,long now){return ev(KEY,AI,0,ms*1000,now);}
  Sim tick(long now){for(Gestures.Action a;(a=g.expire(now))!=Gestures.Action.NONE;)add(a);return this;}
  Sim batchDown(long ms){down(ms);return tick(ms);}
  Sim batchUp(long ms){up(ms);return tick(ms);}
  String log(){return String.join(",",out);}
  int timeout(long now){return g.pollTimeout(now,Long.MAX_VALUE);}
 }
 static Sim sim(Gestures.Hold m){Sim s=new Sim();s.mode=m;return s;}
 static void is(String want,Sim s,String what){
  if(!want.equals(s.log()))throw new AssertionError(what+": atteso ["+want+"], ottenuto ["+s.log()+"]");
 }
 static void ok(boolean c,String what){if(!c)throw new AssertionError(what);}

 static void run() throws Exception {
  final Gestures.Hold SYS=Gestures.Hold.SYSTEM,NONE=Gestures.Hold.NONE,VOICE=Gestures.Hold.VOICE,ACT=Gestures.Hold.ACTION;
  // Settings mapping: anything but "system" only with the long press free.
  ok(Gestures.Hold.of(null,true)==SYS && Gestures.Hold.of("system",true)==SYS && Gestures.Hold.of("none",true)==NONE &&
     Gestures.Hold.of("voice",true)==VOICE && Gestures.Hold.of("torch",true)==ACT && Gestures.Hold.of("circle",true)==ACT &&
     Gestures.Hold.of("camera",true)==ACT && Gestures.Hold.of("app:com.android.chrome",true)==ACT &&
     Gestures.Hold.of("voice",false)==SYS && Gestures.Hold.of("torch",false)==SYS && Gestures.Hold.of("none",false)==SYS,"Mappatura hold");
  ok(Gestures.HOLD_MS==300 && Gestures.HOLD_US==300000 && Gestures.LONG_US==280000,"Soglie");

  // system (default): unchanged, no timer while held, long press left to HyperOS from 280 ms.
  Sim s=sim(SYS).down(0);
  ok(s.timeout(0)==-1,"System senza timer");
  is("LONG",s.batchUp(280),"System lunga");
  is("SINGLE",sim(SYS).batchDown(0).batchUp(279).tick(578).tick(579),"System 279 ms");
  ok(new Gestures().mode()==SYS,"Predefinito system");

  // Hold action: fires at 300 ms while still down, the release adds nothing, then no timer (idle).
  s=sim(ACT).batchDown(1000);
  ok(s.timeout(1000)==300 && s.timeout(1200)==100,"Timer hold");
  is("",s.tick(1299),"Prima della soglia");
  is("HOLD",s.tick(1300),"Hold a 300 ms senza rilascio");
  ok(s.timeout(1300)==-1 && s.timeout(99999)==-1,"Nessun timer dopo hold");
  is("HOLD",s.batchUp(5000).tick(9000),"Rilascio dopo hold");
  ok(s.timeout(9000)==-1,"Inattivo dopo rilascio");

  // Voice: START at 300 ms, STOP on release, exactly once.
  s=sim(VOICE).batchDown(0).tick(300);
  ok(s.g.voiceActive(),"Voce attiva");
  is("HOLD_START,HOLD_STOP",s.batchUp(2000).tick(5000),"Voce");
  ok(!s.g.voiceActive() && !s.g.cancel(),"Voce chiusa");

  // Release read late (reader busy): the kernel duration decides, not the timer.
  is("SINGLE",sim(VOICE).down(0).up(200,450).tick(450).tick(749).tick(750),"Rilascio breve letto tardi");
  is("HOLD",sim(ACT).down(0).up(350,500).tick(500),"Hold letto tardi");
  is("LONG",sim(VOICE).down(0).up(350,500).tick(500),"Voce letta tardi: niente START+STOP");

  // Thresholds: 280-299 ms is a short press when Hyperfix owns the long press.
  is("SINGLE",sim(ACT).batchDown(0).batchUp(290).tick(590),"Hold 290 ms");
  is("LONG",sim(SYS).batchDown(0).batchUp(290),"System 290 ms");
  is("SINGLE",sim(NONE).batchDown(0).batchUp(299).tick(599),"None 299 ms");
  s=sim(NONE).batchDown(0);
  ok(s.timeout(0)==-1,"None senza timer");
  is("LONG",s.batchUp(300).tick(9000),"None 300 ms");

  // Double with the second press held: becomes the hold, no single and no double.
  is("HOLD_START,HOLD_STOP",sim(VOICE).batchDown(0).batchUp(100).batchDown(250).tick(549).tick(550).batchUp(1500).tick(9000),"Doppia tenuta voce");
  is("HOLD",sim(ACT).batchDown(0).batchUp(100).batchDown(250).tick(550).batchUp(900).tick(9000),"Doppia tenuta azione");
  // Plain double with hold on: no hold, no timer left.
  s=sim(VOICE).batchDown(0).batchUp(100).batchDown(200).batchUp(300);
  is("DOUBLE",s.tick(9000),"Doppia con hold");
  ok(s.timeout(300)==-1,"Doppia senza timer");

  // Rapid taps: double, then a new single; four taps make two doubles.
  is("DOUBLE,SINGLE",sim(ACT).batchDown(0).batchUp(50).batchDown(100).batchUp(150).batchDown(200).batchUp(250).tick(550),"Tre tocchi");
  is("DOUBLE,DOUBLE",sim(ACT).batchDown(0).batchUp(50).batchDown(100).batchUp(150).batchDown(200).batchUp(250).batchDown(300).batchUp(350).tick(9000),"Quattro tocchi");
  // A press after the double window (kernel time) runs the pending single first, even if the
  // reader is late, then the new press works on its own.
  is("SINGLE,HOLD",sim(ACT).down(0,0).up(100,100).down(500,350).tick(350).tick(650),"Singola prima dell'hold");

  // doubleEnabled false: single at release, hold still on time.
  s=sim(ACT);s.g.doubleEnabled=false;
  is("SINGLE,HOLD",s.batchDown(0).batchUp(100).batchDown(1000).tick(1300),"Singola immediata con hold");

  // Raw input: repeats, duplicate DOWN, other keys and a release without a press are ignored.
  s=sim(VOICE);
  s.ev(KEY,AI,0,10_000,10).ev(KEY,115,1,20_000,20).ev(KEY,115,0,30_000,30);
  is("",s.tick(1000),"Rilascio all'avvio e altri tasti");
  ok(s.timeout(1000)==-1,"Altri tasti senza timer");
  s.down(2000).ev(KEY,AI,2,2100_000,2100).ev(KEY,AI,1,2150_000,2150).tick(2150);
  ok(s.timeout(2150)==150,"Ripetizioni non riarmano il timer");
  // Events keep coming while held (repeats, other keys): the timer still fires on time.
  for(long t=2200;t<2300;t+=50){s.ev(KEY,AI,2,t*1000,t).ev(KEY,115,1,t*1000,t).tick(t);}
  is("HOLD_START",s.tick(2300),"Timer con eventi continui");
  is("HOLD_START,HOLD_STOP",s.batchUp(2600),"Fine con ripetizioni");

  // SYN_DROPPED: a running voice stops once, everything up to SYN_REPORT is ignored, the
  // release of a press held across the drop is ignored, the next press is fresh.
  s=sim(VOICE).batchDown(0).tick(300);
  s.ev(SYN,Gestures.Key.SYN_DROPPED,0,400_000,400).ev(KEY,AI,1,450_000,450).ev(KEY,AI,0,460_000,460).tick(500);
  is("HOLD_START,STOP",s,"SYN_DROPPED durante la voce");
  ok(!s.k.isDown() && s.timeout(500)==-1,"Stato perso azzerato");
  s.ev(SYN,Gestures.Key.SYN_REPORT,0,470_000,470).up(700).tick(9000);
  is("HOLD_START,STOP",s,"Rilascio dopo SYN_DROPPED ignorato");
  is("HOLD_START,STOP,HOLD_START,HOLD_STOP",s.batchDown(10000).tick(10300).batchUp(11000),"Pressione dopo SYN_DROPPED");
  // A drop also forgets a pending single and an armed timer.
  is("",sim(ACT).batchDown(0).batchUp(100).ev(SYN,Gestures.Key.SYN_DROPPED,0,150_000,150).tick(9000),"SYN_DROPPED singola in attesa");
  is("",sim(ACT).batchDown(0).ev(SYN,Gestures.Key.SYN_DROPPED,0,100_000,100).tick(9000),"SYN_DROPPED timer armato");

  // Listener stopped, timeout or exception (KeyReader finally): STOP owed only after a START, once.
  s=sim(VOICE).batchDown(0);
  ok(!s.g.cancel() && s.timeout(100)==-1,"Annullamento prima della soglia");
  is("",s.tick(9000),"Nessun hold dopo annullamento");
  s=sim(VOICE).batchDown(0).tick(300);
  ok(s.g.cancel() && !s.g.cancel() && !s.g.voiceActive(),"Annullamento voce");

  // Start refused (AiPolicy.free() false, phone locked, listener stopping): no STOP on release.
  s=sim(VOICE);s.refuse=true;
  is("REFUSED",s.batchDown(0).tick(300).batchUp(900).tick(9000),"Voce rifiutata");
  ok(!s.g.cancel(),"Rifiuto senza STOP");

  // Settings changed mid press: the press keeps the mode read at DOWN; the next press uses the new one.
  s=sim(VOICE).batchDown(0).tick(300);
  s.mode=SYS;
  is("HOLD_START,HOLD_STOP",s.batchUp(1000),"Cambio impostazioni durante voce");
  ok(s.g.mode()==VOICE,"Modo fissato al DOWN");
  is("HOLD_START,HOLD_STOP,LONG",s.batchDown(2000).tick(2400).batchUp(2400),"Impostazioni nuove alla pressione dopo");
  s=sim(SYS).batchDown(0);
  s.mode=ACT;
  is("LONG",s.tick(400).batchUp(400),"Passaggio a hold durante pressione system");

  // Ignored press (locked, nothing allowed): reset drops the pending single and the timer.
  s=sim(ACT).batchDown(0).batchUp(100);
  s.g.reset();
  is("",s.tick(9000),"Pressione ignorata");
  s=sim(ACT);s.g.press(0,0,ACT);s.g.reset();
  ok(s.g.expire(9000)==Gestures.Action.NONE && s.timeout(0)==-1,"Reset del timer");

  // Listening end bounds the poll while a hold is armed.
  s=sim(ACT).batchDown(0);
  ok(s.g.pollTimeout(0,120)==120 && s.g.pollTimeout(0,500)==300 && s.g.pollTimeout(400,500)==0,"Fine ascolto");

  // Key durations as the one-shot tests use them.
  Gestures.Key k=new Gestures.Key();
  k.feed(KEY,AI,1,0);k.feed(KEY,AI,0,279_999);
  ok(k.shortPress() && k.durationUs()==279_999,"Pressione breve");
  k.feed(KEY,AI,1,1_000_000);k.feed(KEY,AI,0,1_280_000);
  ok(!k.shortPress(),"Pressione lunga");
  ok(k.feed(SYN,Gestures.Key.SYN_DROPPED,0,0)==Gestures.Key.DROPPED && !k.shortPress(),"Durata persa");
 }
}
