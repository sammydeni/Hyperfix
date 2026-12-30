package app.hyperfix.android;

import java.io.*;

final class Setup {
 static void show(Main ui){
  ui.open("Setup guide",()->{
   try(BufferedReader r=new BufferedReader(new InputStreamReader(ui.getAssets().open("SETUP.md"),"UTF-8"))){
    String title=null;
    StringBuilder body=new StringBuilder();
    for(String line;;){
     line=r.readLine();
     if(line==null||line.startsWith("## ")){
      if(title!=null){ui.section(title,false);ui.label(body.toString().trim(),15,Main.SOFT);}
      if(line==null)return;
      title=line.substring(3);body.setLength(0);
     }else if(title!=null)body.append(line.replaceFirst("^#+ ","")).append('\n');
    }
   }catch(IOException e){ui.label("Setup guide unavailable",15,Main.WARN);}
  });
 }
}
