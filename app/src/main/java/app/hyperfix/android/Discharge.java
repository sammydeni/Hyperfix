package app.hyperfix.android;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// First line is also compatible with samples taken before version 1.43.
final class Discharge {
 private static String field(String dump,String name){
  Matcher m=Pattern.compile("(?m)^[ \\t]*"+Pattern.quote(name)+":[ \\t]*([^\\r\\n]+)").matcher(dump);
  if(!m.find())throw new IllegalArgumentException(name);
  return m.group(1).trim();
 }
 private static long duration(String field){
  Matcher m=Pattern.compile("\\G\\s*(\\d+)(ms|[dhms])").matcher(field);
  long total=0;
  int end=0;
  while(m.find()){
   long factor=switch(m.group(2)){
    case "d" -> 86400000L;
    case "h" -> 3600000L;
    case "m" -> 60000L;
    case "s" -> 1000L;
    default -> 1L;
   };
   total+=Long.parseLong(m.group(1))*factor;
   end=m.end();
  }
  if(end==0 || !field.substring(end).trim().startsWith("("))throw new IllegalArgumentException("duration");
  return total;
 }
 static boolean powered(String battery){
  return Pattern.compile("(?im)^\\s*\\w+ powered:\\s*true\\s*$").matcher(battery).find();
 }
 static boolean plugged(String battery){
  return powered(battery) || !field(battery,"status").equals("3");
 }
 static String snapshot(String battery,String stats,String mode,long elapsed){
  return snapshot(battery,stats,mode,elapsed,false);
 }
 static String snapshot(String battery,String stats,String mode,long elapsed,boolean atConnection){
  if(atConnection && !powered(battery))return "Power disconnected before the reading.";
  if(!atConnection && plugged(battery))return "Unplug the charger and wait for discharge to start.";
  int level=Integer.parseInt(field(battery,"level"));
  if(!field(battery,"scale").equals("100") || level<0 || level>100)throw new IllegalArgumentException("level");
  return "S|"+mode+"|"+elapsed+"|"+field(stats,"Start clock time")+"|"+level+"|"+
    duration(field(stats,"Time on battery"))+"|"+duration(field(stats,"Time on battery screen off"));
 }
 static String compare(String first,String second){
  String[] a=first.split("\n",2)[0].split("[|]"),b=second.split("\n",2)[0].split("[|]");
  if(a.length!=7 || b.length!=7 || !a[1].equals(b[1]) || !a[3].equals(b[3]))return null;
  long elapsed=Long.parseLong(b[2])-Long.parseLong(a[2]);
  long discharge=Long.parseLong(b[5])-Long.parseLong(a[5]);
  long off=Long.parseLong(b[6])-Long.parseLong(a[6]);
  int loss=Integer.parseInt(a[4])-Integer.parseInt(b[4]);
  if(elapsed<=0 || discharge<=0 || Math.abs(elapsed-discharge)>5000 || off<0 || off>discharge+1000 || loss<0)return null;
  return String.format(Locale.UK,"%d min · %d points lost · %.2f points/h · %.0f%% screen off",
     elapsed/60000,loss,loss*3600000d/elapsed,Math.min(100,off*100d/discharge));
 }
}
