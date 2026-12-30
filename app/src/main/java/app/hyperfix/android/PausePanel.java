package app.hyperfix.android;

import android.content.Context;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

// How the app shows that everything is off (see PauseControl and OffSwitch).
final class PausePanel {
 static final String NOTE="Off · turn Hyperfix on from Home";
 private PausePanel(){}
 static boolean paused(Context c){return PauseControl.paused(c);}
 // For switches: true (with a toast) when a listener must not change now.
 static boolean guard(Main ui){
  if(!paused(ui))return false;
  ui.toast("Hyperfix is off. Turn it on from Home first.");
  return true;
 }
 static String summary(Context c){
  String app=AutoStop.active(c);
  if(!app.isEmpty())return "Off for "+AutoStop.label(c,app);
  long t=PauseControl.since(c);
  return t==0?"Off":"Off since "+new SimpleDateFormat("dd/MM HH:mm",Locale.UK).format(new Date(t));
 }
}
