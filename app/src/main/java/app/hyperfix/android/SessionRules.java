package app.hyperfix.android;

// One foreground approval per launch. No settings or approval tokens survive app death.
final class SessionRules {
 static final int SHELL=2000;
 static final long LIMIT_MS=120_000L;
 private long opened=-1;
 synchronized void open(long now){opened=now;}
 synchronized void cancel(){opened=-1;}
 synchronized boolean admit(long now,int caller,boolean manager,boolean connected,boolean valid){
  if(caller!=SHELL||opened<0||now<opened||now-opened>=LIMIT_MS||manager||connected||!valid)return false;
  cancel();
  return true;
 }
 static boolean owner(int uid,int caller){return uid>=10000&&uid<100000&&caller==uid;}
}
