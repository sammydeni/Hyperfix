package app.hyperfix.android;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.security.MessageDigest;
import java.util.*;

public final class Installer extends Activity {
 private static final int PICK=20;
 private LinearLayout body;
 private Job job;


 @Override protected void onCreate(Bundle state){
  super.onCreate(state);
  ScrollView scroll=new ScrollView(this);
  body=new LinearLayout(this);
  body.setOrientation(LinearLayout.VERTICAL);
  scroll.addView(body);
  setContentView(scroll);
  scroll.setBackgroundColor(Main.BG);
  scroll.setOnApplyWindowInsetsListener((v,in)->{
   v.setPadding(0,in.getSystemWindowInsetTop(),0,in.getSystemWindowInsetBottom());
   return in;
  });
  body.setPadding(dp(20),dp(16),dp(20),dp(24));
  job=(Job)getLastNonConfigurationInstance();
  if(job==null){
   job=new Job(getApplicationContext());
   if(state==null && getIntent().getAction()!=null)receive(getIntent());
  }
  job.screen=this;
  render();
 }
 @Override public Object onRetainNonConfigurationInstance(){return job;}
 @Override protected void onResume(){super.onResume();render();}
 @Override protected void onDestroy(){
  if(job.screen==this)job.screen=null;
  if(!isChangingConfigurations())job.dispose();
  super.onDestroy();
 }
 private void pick(){
  Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
    .setType("*/*").putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true);
  try{startActivityForResult(intent,PICK);}
  catch(ActivityNotFoundException e){job.error="No file picker available.";render();}
 }
 @Override protected void onActivityResult(int request,int result,Intent data){
  super.onActivityResult(request,result,data);
  if(request==PICK && result==RESULT_OK && data!=null)receive(data);
 }
 private void receive(Intent data){
  try{readUris(data);}
  catch(BadParcelableException|ClassCastException e){job.error="Invalid file selection.";}
 }
 private void readUris(Intent data){
  LinkedHashSet<Uri> uris=new LinkedHashSet<>();
  if(data.getData()!=null)uris.add(data.getData());
  ClipData clips=data.getClipData();
  if(clips!=null)for(int i=0;i<clips.getItemCount() && uris.size()<=ApkSet.MAX_PARTS;i++)
   uris.add(clips.getItemAt(i).getUri());
  if(Intent.ACTION_SEND.equals(data.getAction())){
   Uri single=data.getParcelableExtra(Intent.EXTRA_STREAM);
   if(single!=null)uris.add(single);
  }
  if(Intent.ACTION_SEND_MULTIPLE.equals(data.getAction())){
   ArrayList<Uri> list=data.getParcelableArrayListExtra(Intent.EXTRA_STREAM);
   if(list!=null)uris.addAll(list);
  }
  uris.remove(null);
  if(uris.isEmpty() || uris.size()>ApkSet.MAX_PARTS){
   job.error="Choose one APK, a split set or a supported archive.";return;
  }
  for(Uri uri:uris)if(!"content".equals(uri.getScheme())){
   job.error="Choose a local file with the system file picker.";return;
  }
  job.load(uris);
 }
 private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 private TextView text(LinearLayout parent,String value,int size,int color){
  TextView t=new TextView(this);
  t.setText(value);t.setTextColor(color);t.setTextSize(size);t.setPadding(0,dp(4),0,dp(5));
  parent.addView(t);
  return t;
 }
 private LinearLayout card(){
  LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);
  GradientDrawable bg=new GradientDrawable();bg.setColor(Main.CARD);bg.setCornerRadius(dp(28));
  box.setBackground(bg);box.setPadding(dp(18),dp(14),dp(18),dp(14));
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,dp(8),0,dp(12));
  body.addView(box,lp);return box;
 }
 private void button(String value,boolean primary,Runnable action){
  Button b=new Button(this);
  Expressive.weight(b,620);b.setText(value);b.setAllCaps(false);b.setTextSize(16);b.setMinHeight(dp(52));
  b.setTextColor(primary?Main.BG:Main.MINT);
  GradientDrawable shape=new GradientDrawable();
  shape.setColor(primary?Main.MINT:Main.CARD);shape.setCornerRadius(dp(24));
  b.setBackground(new android.graphics.drawable.RippleDrawable(
    android.content.res.ColorStateList.valueOf(0x33ffffff),shape,null));
  b.setOnClickListener(v->action.run());
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,dp(5),0,dp(5));
  body.addView(b,lp);
 }
 private void render(){
  if(isDestroyed() || isFinishing())return;
  body.removeAllViews();
  text(body,"HYPERFIX",12,Main.MINT).setLetterSpacing(.12f);
  Expressive.weight(text(body,"APK installer",34,Main.WHITE),700);
  LinearLayout panel=card();
  if(job.busy!=null){
   text(panel,job.busy,17,Main.WHITE);
   panel.addView(new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal));
   ((ProgressBar)panel.getChildAt(1)).setIndeterminate(true);
   if(!job.installing)button("Cancel",false,this::finish);
   return;
  }
  if(job.error!=null){
   text(panel,"Could not install",19,Main.WARN);
   text(panel,job.error,15,Main.SOFT);
   button("Choose another file",true,this::pick);
  }else if(job.success){
   setResult(RESULT_OK);
   text(panel,"Installation complete",20,Main.OK);
   text(panel,job.label,16,Main.WHITE);
   Intent launch=getPackageManager().getLaunchIntentForPackage(job.info.packageName);
   if(launch!=null)button("Open app",true,()->startActivity(launch));
  }else if(job.info==null){
   text(panel,"Choose an app to install",20,Main.WHITE);
   text(panel,"Select an APK, a base APK with its splits, or one APKS, APKM or XAPK archive.",15,Main.SOFT);
   button("Choose files",true,this::pick);
  }else{
   ImageView icon=new ImageView(this);
   icon.setImageDrawable(job.info.applicationInfo.loadIcon(getPackageManager()));
   panel.addView(icon,new LinearLayout.LayoutParams(dp(54),dp(54)));
   text(panel,job.label,22,Main.WHITE).setMaxLines(2);
   text(panel,job.info.packageName,14,Main.MINT).setTextIsSelectable(true);
   text(panel,(job.previous==null?"Version  ":version(job.previous)+"  →  ")+version(job.info),15,Main.WHITE);
   int n=job.set.files.size();
   text(panel,n+" APK"+(n==1?"":"s")+"   ·   "+android.text.format.Formatter.formatFileSize(this,job.set.size)
     +"   ·   Minimum API "+job.info.applicationInfo.minSdkVersion,14,Main.SOFT);
   LinearLayout details=card();
   text(details,"Signing certificate · SHA-256",14,Main.MINT);
   TextView fingerprint=text(details,job.fingerprint,13,Main.SOFT);
   fingerprint.setTypeface(android.graphics.Typeface.MONOSPACE);
   fingerprint.setTextIsSelectable(true);
   if(job.warning!=null)text(details,job.warning,15,Main.WARN);
   if(!job.blocked){
    String action=job.previous==null?"Install":job.previous.getLongVersionCode()==job.info.getLongVersionCode()?"Reinstall":"Update";
    button(action+" with Shizuku",true,()->confirm(action));
   }
  }
  button(job.success || job.error!=null || job.info==null?"Done":"Cancel",false,this::finish);
 }
 private void confirm(String action){
  if(job.busy!=null || job.blocked || !hasWindowFocus())return;
  try{
   if(!Bridge.ready()){Toast.makeText(this,"Start Shizuku and authorise Hyperfix.",Toast.LENGTH_LONG).show();return;}
  }catch(Exception e){Toast.makeText(this,"Shizuku is not connected.",Toast.LENGTH_LONG).show();return;}
  new AlertDialog.Builder(this)
   .setTitle(action+" this app?")
   .setMessage(job.label+"\n"+job.info.packageName+"\n"+version(job.info)
       +"\n\nHyperfix will use Shizuku to "+action.toLowerCase(Locale.ROOT)+" this package. Continue only if you trust its source.")
   .setNegativeButton("Cancel",null)
   .setPositiveButton(action,(dialog,which)->{
    if(!isFinishing() && !getSystemService(KeyguardManager.class).isKeyguardLocked())job.install();
   }).show();
 }
 private static String version(PackageInfo info){
  return (info.versionName==null?"":info.versionName+" ")+"("+info.getLongVersionCode()+")";
 }

 static final class Job {
  final Context app;
  final Handler main=new Handler(Looper.getMainLooper());
  Installer screen;
  ApkSet set;
  PackageInfo info,previous;
  String error,label,fingerprint,warning,busy;
  boolean blocked,success;
  volatile boolean closed;
  boolean installing;
  Thread task;
  Job(Context app){this.app=app;}
  void update(){if(screen!=null)screen.render();}
  void dispose(){
   closed=true;
   if(installing)return;
   if(task!=null && task.isAlive())task.interrupt();
   else if(set!=null)set.close();
  }
  void load(Set<Uri> uris){
   if(busy!=null)return;
   if(set!=null)set.close();
   info=previous=null;
   error=warning=null;
   blocked=false;
   busy="Reading package…";update();
   task=new Thread(()->{
    try{
     set=new ApkSet(app.getCacheDir());
     for(Uri uri:uris)try(InputStream in=app.getContentResolver().openInputStream(uri)){
      set.add(in,uris.size()==1);
     }
     set.check();
     PackageManager pm=app.getPackageManager();
     String path=set.base.getAbsolutePath();
     info=pm.getPackageArchiveInfo(path,PackageManager.GET_SIGNING_CERTIFICATES);
     if(info==null || info.applicationInfo==null || info.signingInfo==null || !info.packageName.equals(set.pkg))
      throw new IOException("Android could not verify the base APK.");
     info.applicationInfo.sourceDir=info.applicationInfo.publicSourceDir=path;
     label=info.applicationInfo.loadLabel(pm).toString().replaceAll("[\\p{Cntrl}\\p{Cf}]"," ").trim();
     if(label.isEmpty())label=info.packageName;
     StringJoiner hashes=new StringJoiner("\n");
     for(Signature cert:info.signingInfo.getApkContentsSigners()){
      StringBuilder hash=new StringBuilder();
      for(byte b:MessageDigest.getInstance("SHA-256").digest(cert.toByteArray()))
       hash.append(String.format(Locale.ROOT,"%02X",b&255));
      hashes.add(hash.toString());
     }
     fingerprint=hashes.toString();
     try{previous=pm.getPackageInfo(set.pkg,PackageManager.GET_SIGNING_CERTIFICATES);}
     catch(PackageManager.NameNotFoundException ignored){}
     if(previous!=null && previous.getLongVersionCode()>info.getLongVersionCode()){
      blocked=true;warning="A newer version is already installed.";
     }else if(previous!=null && previous.signingInfo!=null &&
          !Arrays.equals(previous.signingInfo.getApkContentsSigners(),info.signingInfo.getApkContentsSigners())){
      warning="Signing certificate changed. Android will check whether this update is allowed.";
     }
     if(info.applicationInfo.minSdkVersion>Build.VERSION.SDK_INT){
      blocked=true;warning="This app requires a newer Android version.";
     }
    }catch(Exception e){
     error=e instanceof IOException && !(e instanceof FileNotFoundException) && !(e instanceof java.util.zip.ZipException)
       ?e.getMessage():"Unable to read this package. Check the file and available storage.";
     if(error==null)error="Invalid package.";
     if(set!=null)set.close();
    }finally{
     main.post(()->{busy=null;task=null;if(closed){if(set!=null)set.close();}else update();});
    }
   },"Hyperfix-read-apk");
   task.start();
  }

  void install(){
   if(closed || busy!=null || info==null || blocked)return;
   installing=true;
   busy="Installing with Shizuku…";update();
   task=new Thread(()->{
    String response;
    try{response=Bridge.install(app,set);}
    catch(Exception e){response="Installation interrupted. Check Shizuku and the installed version.";}
    finally{set.close();}
    String outcome=response;
    main.post(()->{
     installing=false;
     task=null;
     busy=null;
     success="OK".equals(outcome);
     error=success?null:outcome;
     update();
    });
   },"Hyperfix-install");
   task.start();
  }
 }
}
