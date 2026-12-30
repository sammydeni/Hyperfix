package app.hyperfix.android;

import java.util.*;
import static app.hyperfix.android.ProfileRules.*;

final class ProfileTest {
 static void check(boolean ok){if(!ok)throw new AssertionError("Profile rules");}
 static void run()throws Exception{
  String pkg="org.example.messaging";
  Candidate app=new Candidate(pkg,"Messaging",100,110);
  String stamp=app.stamp(AURO,"os1");
  Candidate update=new Candidate(pkg,"Messaging",100,120);
  for(int f=0;f<=7;f++){
   check(due(app,null,f,50,ALL,"os1",false)==((f&NEW)!=0?ALL:0));
   check(due(app,null,f,100,ALL,"os1",false)==0);
   check(due(app,null,f,0,ALL,"os1",false)==0);
   check(due(app,stamp,f,50,ALL,"os1",false)==0);
   check(due(update,stamp,f,50,ALL,"os1",false)==((f&UPDATE)!=0?AURO:0));
   check(due(app,stamp,f,50,ALL,"os2",false)==((f&OTA)!=0?AURO:0));
   check(due(update,stamp,f,50,ALL,"os2",true)==0);
   check(due(new Candidate(pkg,"",119,120),stamp,f,50,ALL,"os2",false)==0);
  }
  check(due(update,"broken",7,50,ALL,"os2",false)==0);
  check(due(new Candidate(FcmStatus.GOOGLE,"",100,100),null,7,50,ALL,"os2",false)==0);
  List<String> list=new ArrayList<>();
  for(int n=0;n<50;n++)list.add("org.example.app"+n);
  check(fits(list,list)&&!fits(list,List.of(pkg)));
  List<String> calls=new ArrayList<>();
  Control fake=op->{
   calls.add(op);
   if(op.equals("read:"+pkg))return "OK|ignore|optimised";
   if(op.equals("autoOn:"+pkg))return "OK|allow|optimised";
   if(op.equals("powerOn:"+pkg))return "OK|allow|exempt";
   throw new AssertionError(op);
  };
  check(system(pkg,WAKE|AURO,fake)&&calls.isEmpty());
  check(!system("bad;cmd",AUTO,fake)&&calls.isEmpty());
  check(system(pkg,ALL,fake)&&calls.equals(List.of("read:"+pkg,"autoOn:"+pkg,"powerOn:"+pkg)));
  calls.clear();
  check(system(pkg,ALL,o->{calls.add(o);return "OK|allow|system";})&&calls.size()==1);
  check(!system(pkg,ALL,o->"OK|unknown|unknown"));
  check(!system(pkg,POWER,o->"OK|allow|optimised"));
  check(!system(pkg,AUTO,o->"OK|mixed|exempt"));
  check(!system(pkg,POWER,o->"Denied"));
 }
}
