package app.hyperfix.android;

import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.provider.Settings;
import java.io.*;
import java.util.*;

final class Setup {
 static void show(Main a){
  List<String> titles=new ArrayList<>(),bodies=new ArrayList<>();
  try(BufferedReader r=new BufferedReader(new InputStreamReader(a.getAssets().open("SETUP.md"),"UTF-8"))){
   StringBuilder body=new StringBuilder();
   for(String line;(line=r.readLine())!=null;){
    if(line.startsWith("## ")){
     if(!titles.isEmpty())bodies.add(body.toString().trim());
     titles.add(line.substring(3));body.setLength(0);
    }else if(!titles.isEmpty())body.append(line).append('\n');
   }
   bodies.add(body.toString().trim());
  }catch(IOException e){a.toast("Setup guide unavailable");return;}
  new AlertDialog.Builder(a).setTitle("Setup guide")
   .setItems(titles.toArray(new String[0]),(d,n)->{
    AlertDialog.Builder guide=new AlertDialog.Builder(a).setTitle(titles.get(n)).setMessage(bodies.get(n))
     .setNegativeButton("Back",(dialog,which)->show(a)).setPositiveButton("Done",null);
    if(n<4)guide.setNeutralButton(n==1?"App info":"Settings",(dialog,which)->{
     Intent i=n==1?new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+a.getPackageName())):new Intent(Settings.ACTION_SETTINGS);
     try{a.startActivity(i);}catch(android.content.ActivityNotFoundException e){a.toast("Open Settings manually");}
    });
    guide.show();
   }).setNegativeButton("Close",null).show();
 }
}
