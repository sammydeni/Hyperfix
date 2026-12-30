package app.hyperfix.android;
import java.util.*;
import java.util.regex.Pattern;

// AI key actions chosen in the app. The worker receives only a validated configuration
// ("single=…;double=…;hold=…;locked=0|1;vibrate=0|1") and runs fixed commands for each action id.
final class KeyActions {
 static final String[] IDS={"none","circle","camera","torch","playpause","next","screenshot","dnd","ringer","notifications","controls","recents","assistant","lens","scanner","app"};
 static final String[] NAMES={"No action","Circle to Search","Camera","Flashlight","Play / pause","Next track","Screenshot","Do Not Disturb","Silent / vibrate","Notification shade","Control Center","Recent apps","Gemini","Google Lens","Xiaomi Scanner","Open an app…"};
 // Actions that are harmless with the keyguard showing: they never open or reveal content.
 static final Set<String> LOCK_SAFE=new HashSet<>(Arrays.asList("torch","camera","playpause","next","dnd","ringer"));
 static final String DEFAULT="single=circle;double=camera;hold=system;locked=0;vibrate=0";
 private static final Pattern PACKAGE=Pattern.compile("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z0-9_]+)+");

 static final class Config {
  String single="circle",twice="camera",hold="system";
  boolean locked,vibrate;
  String format(){return "single="+single+";double="+twice+";hold="+hold+";locked="+(locked?1:0)+";vibrate="+(vibrate?1:0);}
 }

 static boolean valid(String action){
  if(action==null)return false;
  if(action.startsWith("app:"))return action.length()<=120 && PACKAGE.matcher(action.substring(4)).matches();
  return !action.equals("app") && Arrays.asList(IDS).contains(action);
 }
 static boolean safe(String action){return LOCK_SAFE.contains(action);}

 // Null when anything is unknown or malformed.
 static Config parse(String raw){
  if(raw==null || raw.length()>420)return null;
  Config c=new Config();
  Set<String> seen=new HashSet<>();
  for(String part:raw.split(";")){
   int eq=part.indexOf('=');
   if(eq<1)return null;
   String k=part.substring(0,eq),v=part.substring(eq+1);
   if(!seen.add(k))return null;
   switch(k){
    case "single": if(!valid(v))return null; c.single=v; break;
    case "double": if(!valid(v))return null; c.twice=v; break;
    case "hold": if(!valid(v)&&!v.equals("system"))return null; c.hold=v; break;
    case "locked": if(!v.equals("0")&&!v.equals("1"))return null; c.locked=v.equals("1"); break;
    case "vibrate": if(!v.equals("0")&&!v.equals("1"))return null; c.vibrate=v.equals("1"); break;
    default: return null;
   }
  }
  return c;
 }

 static String name(String action){
  if(action==null)return "";
  switch(action){
   case "system":return "System default";
  }
  if(action.startsWith("app:"))return "Open "+action.substring(4);
  int i=Arrays.asList(IDS).indexOf(action);
  return i<0?action:NAMES[i];
 }
}
