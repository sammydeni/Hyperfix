package app.hyperfix.android;

import android.app.WallpaperManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;

final class Walls {
 private static final long WINDOW_MS=10*60000L;
 private static final int MAX_RESTORES=3;

 // Two kept wallpapers: home (FLAG_SYSTEM) and lock screen (FLAG_LOCK). Preference keys start
 // with "home" or "lockWall"; the switches are keepHome and keepLock.
 static String prefix(boolean lock){return lock?"lockWall":"home";}
 static String keepKey(boolean lock){return lock?"keepLock":"keepHome";}
 static int flag(boolean lock){return lock?WallpaperManager.FLAG_LOCK:WallpaperManager.FLAG_SYSTEM;}
 static File file(Context c,boolean lock){return new File(c.getFilesDir(),lock?"lock_wallpaper":"home_wallpaper");}
 static boolean keep(Context c,boolean lock){return Bridge.prefs(c).getBoolean(keepKey(lock),false) && file(c,lock).isFile();}
 static String now(){return new SimpleDateFormat("dd/MM HH:mm",Locale.UK).format(new Date());}

 private static void save(Context a,InputStream in,boolean lock)throws IOException{
  File tmp=new File(a.getFilesDir(),"wallpaper.tmp");
  try(OutputStream out=new FileOutputStream(tmp)){
   byte[] b=new byte[65536];
   for(int n;(n=in.read(b))>0;)out.write(b,0,n);
  }
  if(tmp.length()==0){tmp.delete();throw new IOException("empty image");}
  if(!tmp.renameTo(file(a,lock)))throw new IOException("cannot save the copy");
 }

 // Saves the image as the kept copy, then sets it on that screen only.
 static synchronized void choose(Context c,InputStream in,boolean lock,String source)throws IOException{
  Context a=c.getApplicationContext();
  save(a,in,lock);
  Bridge.prefs(a).edit().putString(prefix(lock)+"Saved",now()+" · "+source).apply();
  set(a,lock);
 }

 private static void set(Context a,boolean lock)throws IOException{
  try(InputStream in=new FileInputStream(file(a,lock))){
   int id=WallpaperManager.getInstance(a).setStream(in,null,true,flag(lock));
   Bridge.prefs(a).edit().putInt(prefix(lock)+"Id",id).apply();
  }
 }

 // Copies the wallpaper now on that screen (read by the Shizuku worker) and keeps it.
 static String keepCurrent(Context c,boolean lock){
  Context a=c.getApplicationContext();
  try{
   Object r=Bridge.wallpaper(a,lock);
   if(!(r instanceof ParcelFileDescriptor))return ""+r;
   int id=WallpaperManager.getInstance(a).getWallpaperId(flag(lock));
   try(InputStream in=new ParcelFileDescriptor.AutoCloseInputStream((ParcelFileDescriptor)r)){save(a,in,lock);}
   // Same wallpaper as now: no need to set it again.
   Bridge.prefs(a).edit().putInt(prefix(lock)+"Id",id).putString(prefix(lock)+"Saved",now()+" · current wallpaper").apply();
   return "";
  }catch(Exception e){return "Cannot copy the wallpaper · "+e.getClass().getSimpleName();}
 }

 // Called a few seconds after any wallpaper change, by the periodic check and when the app opens.
 static void check(Context c){check(c,false);check(c,true);}
 static synchronized void check(Context c,boolean lock){
  Context a=c.getApplicationContext();
  if(!keep(a,lock))return;
  SharedPreferences p=Bridge.prefs(a);
  String k=prefix(lock);
  int id=WallpaperManager.getInstance(a).getWallpaperId(flag(lock));
  if(id==p.getInt(k+"Id",-1))return;
  // Guard against a loop with an app that keeps replacing it: at most 3 restores in 10 minutes.
  long t=System.currentTimeMillis();
  List<String> recent=new ArrayList<>();
  for(String s:p.getString(k+"Times","").split(","))if(!s.isEmpty() && t-Long.parseLong(s)<WINDOW_MS)recent.add(s);
  if(recent.size()>=MAX_RESTORES){
   if(!p.getBoolean(k+"Paused",false))p.edit().putBoolean(k+"Paused",true).putString(k+"Last",now()+" · paused, the wallpaper keeps changing").apply();
   return;
  }
  recent.add(""+t);
  try{
   set(a,lock);
   p.edit().putString(k+"Times",String.join(",",recent)).putBoolean(k+"Paused",false)
     .putInt(k+"Count",p.getInt(k+"Count",0)+1).putString(k+"Last",now()).apply();
  }catch(Exception e){p.edit().putString(k+"Last",now()+" · failed · "+e.getClass().getSimpleName()).apply();}
 }

 static boolean wanted(Context c){
  SharedPreferences p=Bridge.prefs(c);
  return p.getBoolean("keepHome",false) || p.getBoolean("keepLock",false);
 }
 // Both checks, off the main thread.
 static void run(Context c){
  Context a=c.getApplicationContext();
  if(!wanted(a))return;
  new Thread(()->{try{check(a);}catch(Throwable ignored){}},"Hyperfix-walls").start();
 }

 // Wallpaper changes reach the app (kept alive by the accessibility service) as colour changes.
 // Waits a few seconds: a theme sets several things in a row.
 private static WallpaperManager.OnColorsChangedListener listener;
 static void listen(Context c){
  Context a=c.getApplicationContext();
  if(listener!=null)return;
  Handler h=new Handler(Looper.getMainLooper());
  Runnable later=()->run(a);
  listener=(colors,which)->{h.removeCallbacks(later);h.postDelayed(later,4000);};
  WallpaperManager.getInstance(a).addOnColorsChangedListener(listener,h);
 }
}
