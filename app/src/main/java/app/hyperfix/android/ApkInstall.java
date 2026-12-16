package app.hyperfix.android;

import android.os.Binder;
import android.os.Parcel;
import android.os.ParcelFileDescriptor;
import android.system.Os;
import android.system.OsConstants;
import java.io.*;
import java.util.ArrayList;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.*;

// One user-confirmed package, one atomic Android session. No caller-supplied paths or flags.
final class ApkInstall {
 private static final AtomicBoolean running=new AtomicBoolean();
 private static final Pattern SESSION=Pattern.compile("Success: created install session \\[(\\d+)\\]");
 private static final String PM="/system/bin/pm";

 static String handle(Parcel data)throws Exception {
  int caller=Binder.getCallingUid();
  long token=Binder.clearCallingIdentity();
  try{
   if(KeyRunner.context==null || caller!=KeyRunner.context.getPackageManager()
        .getPackageUid("app.hyperfix.android",0))return "Could not verify Hyperfix as the caller.";
   if(!running.compareAndSet(false,true))return "Another installation is in progress.";
   try{return install(data);}finally{running.set(false);}
  }finally{Binder.restoreCallingIdentity(token);}
 }

 private static String install(Parcel data)throws Exception{
  String pkg=data.readString();
  int count=data.readInt();
  if(pkg==null || !pkg.matches("[A-Za-z][A-Za-z0-9_]*(?:[.][A-Za-z][A-Za-z0-9_]*)+")
    || pkg.length()>255 || count<1 || count>ApkSet.MAX_PARTS)return "Invalid package selection.";
  ArrayList<ParcelFileDescriptor> parts=new ArrayList<>();
  String session=null;
  try{
   long total=0;
   for(int i=0;i<count;i++){
    ParcelFileDescriptor fd=ParcelFileDescriptor.CREATOR.createFromParcel(data);
    parts.add(fd);
    long size=fd.getStatSize();
    if(!OsConstants.S_ISREG(Os.fstat(fd.getFileDescriptor()).st_mode) || size<=0 || size>ApkSet.LIMIT-total)
     return "Invalid APK size.";
    total+=size;
   }
   String response=run(null,PM,"install-create","--user","current","-r","--pkg",pkg,"-S",Long.toString(total));
   Matcher match=SESSION.matcher(response);
   if(!match.matches())return error(response);
   session=match.group(1);
   for(int i=0;i<count;i++){
    ParcelFileDescriptor part=parts.get(i);
    String name=i==0?"base.apk":"part"+i+".apk";
    response=run(part,PM,"install-write","-S",Long.toString(part.getStatSize()),session,name,"-");
    if(!response.startsWith("Success"))return error(response);
   }
   response=run(null,PM,"install-commit",session);
   if(!response.equals("Success"))return error(response);
   session=null;
   return "OK";
  }finally{
   for(ParcelFileDescriptor part:parts)try{part.close();}catch(IOException ignored){}
   if(session!=null)try{run(null,PM,"install-abandon",session);}catch(Exception ignored){}
  }
 }
 static String error(String output){
  if(output.contains("UPDATE_INCOMPATIBLE"))return "The signing certificate does not match the installed app.";
  if(output.contains("VERSION_DOWNGRADE"))return "A newer version is already installed.";
  if(output.contains("INSUFFICIENT_STORAGE"))return "Not enough storage.";
  if(output.contains("NO_MATCHING_ABIS"))return "The selected build does not support this processor.";
  if(output.contains("MISSING_SPLIT"))return "A required split is missing.";
  if(output.contains("USER_RESTRICTED"))return "Installation was restricted by the device.";
  Matcher m=Pattern.compile("INSTALL_(?:FAILED|PARSE_FAILED)_[A-Z0-9_]+").matcher(output);
  return m.find()?"Android refused this package · "+m.group():"Android could not install this package.";
 }
 private static String run(ParcelFileDescriptor fd,String... args)throws Exception{
  ProcessBuilder builder=new ProcessBuilder(args).redirectErrorStream(true);
  builder.environment().remove("CLASSPATH");
  Process process=builder.start();
  try{
   try(OutputStream out=process.getOutputStream()){
    if(fd!=null)try(InputStream in=new ParcelFileDescriptor.AutoCloseInputStream(fd)){
     byte[] buffer=new byte[128*1024];
     for(int n;(n=in.read(buffer))!=-1;)out.write(buffer,0,n);
    }
   }
   if(!process.waitFor(120,TimeUnit.SECONDS))throw new IOException("Timeout");
   try(BufferedReader br=new BufferedReader(new InputStreamReader(process.getInputStream()))){
    String line=br.readLine();
    if(line==null)return "";
    return process.exitValue()==0?line.trim():"Failure "+line;
   }
  }finally{if(process.isAlive())process.destroyForcibly();}
 }
}
