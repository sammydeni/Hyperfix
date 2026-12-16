package app.hyperfix.android;

import java.io.*;
import java.util.zip.*;

final class ApkCheck {
 static void load(ApkSet set, File f,boolean archive)throws Exception{
  try(InputStream in=new FileInputStream(f)){set.add(in,archive);}
 }
 static void reject(File cache,String reason,File... files)throws Exception{
  try(ApkSet set=new ApkSet(cache)){
   for(File f:files)load(set,f,files.length==1);
   set.check();
   throw new AssertionError("Accettato "+reason);
  }catch(IOException expected){
   if(!expected.getMessage().contains(reason))throw expected;
  }
 }
 public static void main(String[] args)throws Exception{
  File cache=new File(args[0]);
  File base=new File(cache,"base.apk"),split=new File(cache,"split.apk"),other=new File(cache,"other.apk");
  File archive=new File(cache,"test.apks");
  try(ZipOutputStream zip=new ZipOutputStream(new FileOutputStream(archive))){
   for(File apk:new File[]{split,base}){
    zip.putNextEntry(new ZipEntry("nested/"+apk.getName()));
    java.nio.file.Files.copy(apk.toPath(),zip);
    zip.closeEntry();
   }
  }
  try(ApkSet set=new ApkSet(cache)){
   load(set,archive,true);
   set.check();
   if(set.files.size()!=2 || set.files.get(0)!=set.base || !set.pkg.equals("app.hyperfix.fixture") ||
      set.size!=base.length()+split.length())throw new AssertionError();
  }
  try(ApkSet set=new ApkSet(cache)){
   load(set,base,true);
   set.check();
   if(set.files.size()!=1 || set.size!=base.length())throw new AssertionError("APK singolo");
  }
  File obb=new File(cache,"expansion.xapk");
  try(ZipOutputStream zip=new ZipOutputStream(new FileOutputStream(obb))){
   zip.putNextEntry(new ZipEntry("main.1.app.hyperfix.fixture.obb"));
   zip.write(1);
   zip.closeEntry();
  }
  reject(cache,"OBB data",obb);
  File invalid=new File(cache,"damaged.apk");
  try(ZipOutputStream zip=new ZipOutputStream(new FileOutputStream(invalid))){
   zip.putNextEntry(new ZipEntry("AndroidManifest.xml"));
   zip.write(new byte[24]);
   zip.closeEntry();
  }
  reject(cache,"Invalid APK manifest",invalid);
  reject(cache,"base APK together",split);
  reject(cache,"Multiple base",base,base);
  reject(cache,"different apps",base,other);
  reject(cache,"Duplicate split",base,split,split);
  if(cache.listFiles(f->f.getName().startsWith("install-")).length!=0)throw new AssertionError("Temporary files");
  System.out.println("Installer · test APK e split superati.");
 }
}
