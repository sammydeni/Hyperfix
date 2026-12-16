package app.hyperfix.android;

import android.accessibilityservice.AccessibilityService;
import android.content.ComponentName;
import android.content.Context;
import android.provider.Settings;
import android.view.accessibility.AccessibilityEvent;

// Keeps Hyperfix alive the way Magic Rear does: the system binds enabled accessibility services
// at boot and binds them again after the process dies, so the periodic check and the Shizuku
// binder delivery keep working even after the app is swiped away from Recents.
// It receives no events, does not filter keys and cannot read window content (xml/keeper.xml).
public final class Keeper extends AccessibilityService {
 static boolean enabled(Context c){
  String list=Settings.Secure.getString(c.getContentResolver(),Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
  if(list==null)return false;
  ComponentName me=new ComponentName(c,Keeper.class);
  for(String s:list.split(":")){
   ComponentName n=ComponentName.unflattenFromString(s);
   if(me.equals(n))return true;
  }
  return false;
 }

 @Override protected void onServiceConnected(){
  // A swipe from Recents cancels jobs: schedule the check again. App.onCreate already waits for Shizuku.
  Watch.sync(this);
 }
 @Override public void onAccessibilityEvent(AccessibilityEvent e){}
 @Override public void onInterrupt(){}
}
