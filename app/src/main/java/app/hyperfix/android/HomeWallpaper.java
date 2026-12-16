package app.hyperfix.android;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;
import java.io.InputStream;

// Sets an image as the home screen wallpaper only (FLAG_SYSTEM): the lock screen wallpaper and the
// theme's lock screen style stay as they are. Reached from the share sheet or from Appearance.
public class HomeWallpaper extends Activity {
 @Override protected void onCreate(Bundle b){
  super.onCreate(b);
  Intent i=getIntent();
  Uri uri=i.getData();
  if(uri==null && Intent.ACTION_SEND.equals(i.getAction()))uri=i.getParcelableExtra(Intent.EXTRA_STREAM,Uri.class);
  if(uri==null){Toast.makeText(this,"No image received",Toast.LENGTH_SHORT).show();finish();return;}
  apply(this,uri,false);
  finish();
 }

 static void apply(Context c,Uri uri,boolean lock){
  Context a=c.getApplicationContext();
  Handler h=new Handler(Looper.getMainLooper());
  // Open now, while the sender's read grant is still valid; the copy runs in the background.
  InputStream opened;
  try{opened=c.getContentResolver().openInputStream(uri);}catch(Exception e){Toast.makeText(a,"Cannot read the image · "+e.getClass().getSimpleName(),Toast.LENGTH_LONG).show();return;}
  Toast.makeText(a,lock?"Setting the lock screen wallpaper…":"Setting the home screen wallpaper…",Toast.LENGTH_SHORT).show();
  new Thread(()->{
   String msg;
   try(InputStream in=opened){
    if(in==null)throw new java.io.IOException("empty");
    // Hyperfix keeps a private copy, to set it again after a theme reset (Walls).
    Walls.choose(a,in,lock,"chosen image");
    msg=lock?"Lock screen wallpaper set. Home screen unchanged.":"Home screen wallpaper set. Lock screen unchanged.";
   }catch(Exception e){msg="Wallpaper not set · "+e.getClass().getSimpleName();}
   final String m=msg;
   h.post(()->Toast.makeText(a,m,Toast.LENGTH_LONG).show());
  },"Hyperfix-wallpaper").start();
 }
}
