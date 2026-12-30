package app.hyperfix.android;

// What to do when another app comes to the front (no Android types, tested by tests/PauseTest.java).
final class AutoRules {
 static final int NONE=0,STOP=1,KEEP=2,LEAVE=3;
 private AutoRules(){}
 // The HyperOS 4 Home screen itself is not reported to accessibility services (checked on
 // OS4.0.37). Its two side panels are, every time Home or Recents appears.
 static boolean homePanel(String pkg,String window){
  return "android.widget.FrameLayout".equals(window)&&
   ("com.miui.personalassistant".equals(pkg)||"com.android.quicksearchbox".equals(pkg));
 }
 // selected: the user chose this app. active: everything is off because of a chosen app.
 // A pause made by hand is never touched, neither on opening nor on leaving.
 static int next(boolean selected,boolean paused,boolean active){
  if(selected)return active?KEEP:paused?NONE:STOP;
  return active?LEAVE:NONE;
 }
}
