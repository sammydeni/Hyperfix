package app.hyperfix.android;

import java.util.ArrayList;
import java.util.List;

// Pure rules of the manual pause (no Android types, tested by tests/PauseTest.java).
// The pause covers only Hyperfix's own listeners: AI key, FCM protection, screenshot moving.
// The "want" preferences are never changed by a pause: they stay the user's choice, so a
// listener that was off before the pause stays off after it.
final class PauseRules {
 static final int KEY=1,FCM=2,SHOTS=4,ALL=KEY|FCM|SHOTS;
 private PauseRules(){}

 // Locale condition satisfied (16) or unsatisfied (17), corroborated by the server connection.
 static boolean plusConfirmed(boolean start,int condition,boolean connected,boolean authorised){
  return start?condition==16&&connected&&authorised:condition==17&&!connected&&!authorised;
 }
 static int mask(boolean key,boolean fcm,boolean shots){return (key?KEY:0)|(fcm?FCM:0)|(shots?SHOTS:0);}
 // Listeners Resume may start: wanted, not running, and only when not paused.
 static int toStart(boolean paused,int wanted,int running){return paused?0:wanted&~running&ALL;}
 // Listeners the pause must stop: whatever is running, wanted or not.
 static int toStop(boolean paused,int running){return paused?running&ALL:0;}
 // Listeners the status notification and the periodic job should care about.
 static int watched(boolean paused,int wanted){return paused?0:wanted&ALL;}

 static String name(int one){
  switch(one){
   case KEY:return "AI key listening";
   case FCM:return "FCM protection";
   case SHOTS:return "screenshot moving";
   default:return "";
  }
 }
 static List<String> names(int mask){
  List<String> out=new ArrayList<>();
  for(int one:new int[]{KEY,FCM,SHOTS})if((mask&one)!=0)out.add(name(one));
  return out;
 }
 // "AI key listening, FCM protection and screenshot moving", or the given text when empty.
 static String list(int mask,String none){
  List<String> n=names(mask);
  if(n.isEmpty())return none;
  if(n.size()==1)return n.get(0);
  return String.join(", ",n.subList(0,n.size()-1))+" and "+n.get(n.size()-1);
 }
 static String capital(String s){return s.isEmpty()?s:Character.toUpperCase(s.charAt(0))+s.substring(1);}
}
