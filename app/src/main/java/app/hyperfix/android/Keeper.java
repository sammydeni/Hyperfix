package app.hyperfix.android;

import android.accessibilityservice.AccessibilityService;
import android.content.ComponentName;
import android.content.Context;
import android.provider.Settings;
import android.view.accessibility.AccessibilityEvent;

// Keeps Hyperfix alive the way Magic Rear does: the system binds enabled accessibility services
// at boot and binds them again after the process dies, so the periodic check and the Shizuku
// binder delivery keep working even after the app is swiped away from Recents.
// It does not filter keys and cannot read window content (xml/keeper.xml). It receives no events
// unless the user chose apps in AutoStop: then only the name of the window that comes to the front.
public final class Keeper extends AccessibilityService {
 private static volatile Keeper running;
 // Any thread: starts or stops listening after a change in AutoStop.
 static void refresh(){
  Keeper k=running;
  if(k!=null)k.getMainExecutor().execute(k::listen);
 }
 private void listen(){
  if(running!=this)return;
  android.accessibilityservice.AccessibilityServiceInfo info=getServiceInfo();
  if(info==null)return;
  info.eventTypes=AutoStop.needed(this)?AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED:0;
  setServiceInfo(info);
 }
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
  running=this;
  listen();
 }
 @Override public boolean onUnbind(android.content.Intent i){running=null;return super.onUnbind(i);}
 @Override public void onAccessibilityEvent(AccessibilityEvent e){
  if(e.getEventType()!=AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED||e.getPackageName()==null)return;
  AutoStop.seen(this,e.getPackageName().toString(),e.getClassName()==null?null:e.getClassName().toString());
 }
 @Override public void onInterrupt(){}
}
