package app.hyperfix.android;

final class SessionTest {
 private static void test(boolean ok){if(!ok)throw new AssertionError("Session admission");}
 static void run(){
  SessionRules r=new SessionRules();
  test(!r.admit(100,2000,false,false,true));
  r.open(100);
  test(!r.admit(99,2000,false,false,true));
  test(!r.admit(101,0,false,false,true));
  test(!r.admit(101,10021,false,false,true));
  test(!r.admit(101,2000,true,false,true));
  test(!r.admit(101,2000,false,true,true));
  test(!r.admit(101,2000,false,false,false));
  test(r.admit(101,2000,false,false,true));
  test(!r.admit(102,2000,false,false,true));
  r.open(100);r.cancel();
  test(!r.admit(101,2000,false,false,true));
  r.open(100);
  test(!r.admit(100+SessionRules.LIMIT_MS,2000,false,false,true));
  test(SessionRules.owner(10023,10023));
  test(!SessionRules.owner(10023,10025));
  test(!SessionRules.owner(2000,2000));
  test(!SessionRules.owner(110023,110023));
 }
}
