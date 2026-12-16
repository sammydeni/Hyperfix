package app.hyperfix.android;

import java.io.*;
import java.nio.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.*;

// Private staging only. Never use a ZIP entry or provider-supplied name as a path.
final class ApkSet implements Closeable {
 static final int MAX_PARTS=128;
 static final long LIMIT=4L*1024*1024*1024;
 private final File dir;
 final List<File> files=new ArrayList<>();
 private final Set<String> splits=new HashSet<>();
 File base;
 String pkg;
 long size;
 ApkSet(File cache) throws IOException {
  dir=new File(cache,"install-"+UUID.randomUUID());
  if(!dir.mkdir())throw new IOException("Cannot create temporary storage.");
 }
 @Override public void close(){
  File[] contents=dir.listFiles();
  if(contents!=null)for(File f:contents)f.delete();
  dir.delete();
 }
 private File copy(InputStream in,long available)throws IOException{
  File file=File.createTempFile("part-", ".apk", dir);
  try(OutputStream out=new FileOutputStream(file)){
   byte[] buffer=new byte[128*1024];
   for(int n;(n=in.read(buffer))!=-1;){
    if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
    if((available-=n)<0)throw new IOException("Package exceeds the 4 GB limit.");
    out.write(buffer,0,n);
   }
  }
  return file;
 }
 void add(InputStream in,boolean allowArchive)throws IOException{
  if(in==null)throw new IOException("Cannot read the selected file.");
  File source=copy(in,LIMIT-size);
  try(ZipFile zip=new ZipFile(source)){
   if(zip.getEntry("AndroidManifest.xml")!=null){part(source,zip);return;}
   if(!allowArchive)throw new IOException("Select a single archive or a set of APK files.");
   List<ZipEntry> apks=new ArrayList<>();
   Enumeration<? extends ZipEntry> it=zip.entries();
   int entries=0;
   while(it.hasMoreElements()){
    if(++entries>8192)throw new IOException("Too many archive entries.");
    ZipEntry e=it.nextElement();
    String name=e.getName().toLowerCase(Locale.ROOT);
    if(name.endsWith(".obb"))throw new IOException("This archive needs separate OBB data.");
    if(name.endsWith(".apk") && !e.isDirectory()){
     if(apks.size()>=MAX_PARTS)throw new IOException("Too many APKs in the archive.");
     apks.add(e);
    }
   }
   if(apks.isEmpty())throw new IOException("No APK found in this file.");
   for(ZipEntry e:apks){
    File f;
    try(InputStream entry=zip.getInputStream(e)){f=copy(entry,LIMIT-size);}
    try(ZipFile apk=new ZipFile(f)){part(f,apk);}
   }
  }
  source.delete();
 }
 void check()throws IOException{
  if(base==null)throw new IOException("Select the base APK together with its splits.");
  if(files.remove(base))files.add(0,base);
 }
 private void part(File file,ZipFile apk)throws IOException{
  if(files.size()>=MAX_PARTS)throw new IOException("Too many APKs.");
  ZipEntry entry=apk.getEntry("AndroidManifest.xml");
  if(entry==null || entry.getSize()<8 || entry.getSize()>4*1024*1024)
   throw new IOException("Missing or invalid Android manifest.");
  byte[] bytes=new byte[(int)entry.getSize()];
  try(DataInputStream data=new DataInputStream(apk.getInputStream(entry))){data.readFully(bytes);}
  String[] ids=manifest(bytes);
  if(pkg!=null && !pkg.equals(ids[0]))throw new IOException("The APKs belong to different apps.");
  pkg=ids[0];
  if(ids[1].isEmpty()){
   if(base!=null)throw new IOException("Multiple base APKs. Choose one app or one device variant.");
   base=file;
  }else if(!splits.add(ids[1]))throw new IOException("Duplicate split. Choose one device variant.");
  size+=file.length();
  files.add(file);
 }

 // Read only the root package and split attributes. Android verifies the signed set at commit.
 private static String[] manifest(byte[] bytes)throws IOException{
  ByteBuffer b=ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
  try{
   if(b.getShort(0)!=3)throw new IllegalArgumentException();
   int pool=-1;
   for(int p=Short.toUnsignedInt(b.getShort(2));p<=bytes.length-8;){
    int type=b.getShort(p)&65535, length=b.getInt(p+4);
    if(length<8 || length>bytes.length-p)throw new IllegalArgumentException();
    if(type==1)pool=p;
    if(type==0x102 && pool>=0){
     int ext=p+(b.getShort(p+2)&65535);
     if(!"manifest".equals(string(b,pool,b.getInt(ext+4))))break;
     int start=ext+(b.getShort(ext+8)&65535), stride=b.getShort(ext+10)&65535;
     int count=b.getShort(ext+12)&65535;
     if(stride<20 || count>1024 || start+(long)count*stride>p+length)break;
     String pkg=null,split="";
     for(int i=0;i<count;i++){
      int at=start+i*stride;
      if(b.getInt(at)!=-1)continue;
      String name=string(b,pool,b.getInt(at+4));
      if(!name.equals("package") && !name.equals("split"))continue;
      if(b.get(at+15)!=3)throw new IllegalArgumentException();
      String value=string(b,pool,b.getInt(at+16));
      if(name.equals("package"))pkg=value;else split=value;
     }
     if(pkg!=null && !pkg.isEmpty())return new String[]{pkg,split};
     break;
    }
    p+=length;
   }
  }catch(IllegalArgumentException|IndexOutOfBoundsException|BufferUnderflowException ignored){}
  throw new IOException("Invalid APK manifest.");
 }
 private static String string(ByteBuffer b,int pool,int index){
  if(index<0 || index>=b.getInt(pool+8))throw new IllegalArgumentException();
  int table=pool+(b.getShort(pool+2)&65535);
  int pos=pool+b.getInt(pool+20)+b.getInt(table+4*index);
  boolean utf8=(b.getInt(pool+16)&256)!=0;
  b.position(pos);
  int n;
  if(utf8){
   if(b.get()<0)b.get();
   n=b.get()&255;
   if(n>=128)n=((n&127)<<8)|(b.get()&255);
  }else{
   n=b.getShort()&65535;
   if(n>=32768)throw new IllegalArgumentException();
   n*=2;
  }
  if(n>4096 || n>b.remaining())throw new IllegalArgumentException();
  return new String(b.array(),b.position(),n,utf8?StandardCharsets.UTF_8:StandardCharsets.UTF_16LE);
 }
}
