package app.hyperfix.android;

import java.io.File;
import java.util.*;

// Moves finished screenshots from DCIM/Screenshots to Pictures/Screenshots. HyperOS saves them
// under DCIM, which Google Photos treats as the camera folder: they are backed up with the photos
// and cannot be switched off on their own. Plain files only, so it can be tested on a computer.
final class Shots {
 // A file is moved once it has kept the same size and date for this long: the capture is complete
 // and the HyperOS preview has had time to open it.
 static final long SETTLE_MS=3000;
 final File from,to;
 // Older screenshots stay where they are until the user asks to move them.
 private final long since;
 private final Set<String> old=new HashSet<>();
 private final Map<String,long[]> seen=new HashMap<>();
 int moved;
 long last;
 String error="";

 Shots(File from,File to,long since){this.from=from;this.to=to;this.since=since/1000*1000;}

 // Hidden names are files Android has not published yet (.pending-…) or has moved to the bin (.trashed-…).
 static boolean image(String name){
  return !name.startsWith(".") && !name.contains(".pending") && name.toLowerCase(Locale.ROOT).matches(".+\\.(png|jpe?g|webp|heic|heif)");
 }
 private static List<String> images(File dir){
  List<String> out=new ArrayList<>();
  String[] names=dir.list();
  if(names!=null)for(String n:names)if(image(n))out.add(n);
  Collections.sort(out);
  return out;
 }
 synchronized int waiting(){return images(from).size();}

 // One look at the folder. Returns the wait before the next one in ms, or -1 when nothing is pending.
 synchronized long pass(long now){
  List<String> names=images(from);
  old.retainAll(names);seen.keySet().retainAll(names);
  long next=-1;
  for(String n:names){
   if(old.contains(n))continue;
   File f=new File(from,n);
   long size=f.length(),date=f.lastModified();
   if(date<since){old.add(n);continue;}
   long[] s=seen.get(n);
   if(s==null || s[0]!=size || s[1]!=date){seen.put(n,s=new long[]{size,date,now});}
   long left=size==0?SETTLE_MS:s[2]+SETTLE_MS-now;
   if(left>0){next=next<0?left:Math.min(next,left);continue;}
   // After a failure it is tried again at the next change or periodic look, not in a tight loop.
   seen.remove(n);
   move(f,now);
  }
  return next;
 }
 // Everything already in the folder, on request. Returns the number of files moved.
 synchronized int all(long now){
  int n=0;
  for(String name:images(from)){
   File f=new File(from,name);
   if(f.length()>0 && now-f.lastModified()>=SETTLE_MS && move(f,now))n++;
  }
  return n;
 }
 // A rename on shared storage: Android's media index follows it and keeps the same entry, date included.
 private boolean move(File f,long now){
  if(!to.isDirectory() && !to.mkdirs()){error="Cannot create "+to.getName();return false;}
  if(!f.renameTo(free(to,f.getName()))){error="Cannot move a screenshot";return false;}
  moved++;last=now;error="";
  return true;
 }
 // Never replaces a file with the same name.
 static File free(File dir,String name){
  File f=new File(dir,name);
  int dot=name.lastIndexOf('.');
  for(int i=1;f.exists();i++)f=new File(dir,name.substring(0,dot)+" ("+i+")"+name.substring(dot));
  return f;
 }
}
