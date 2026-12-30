package app.hyperfix.android;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

// Quick Settings tile for OffSwitch: lit while everything is on.
public final class OffTile extends TileService {
 private static final String ADDED="tileAdded";
 private static volatile OffTile visible;
 static boolean added(Context c){return Bridge.prefs(c).getBoolean(ADDED,false);}
 static void refresh(Context c){new Handler(Looper.getMainLooper()).post(()->{OffTile t=visible;if(t!=null)t.show();});}
 @Override public void onTileAdded(){Bridge.prefs(this).edit().putBoolean(ADDED,true).apply();}
 @Override public void onTileRemoved(){Bridge.prefs(this).edit().putBoolean(ADDED,false).apply();}
 @Override public void onStartListening(){
  visible=this;
  if(!added(this))onTileAdded();
  show();
 }
 @Override public void onStopListening(){visible=null;}
 @Override public void onClick(){
  if(isLocked())unlockAndRun(this::flip);else flip();
 }
 private void flip(){OffSwitch.flip(this,PauseControl.paused(this));}
 private void show(){
  Tile t=getQsTile();
  if(t==null)return;
  boolean off=PauseControl.paused(this);
  String app=AutoStop.active(this),busy=OffSwitch.busy();
  t.setLabel("Hyperfix");
  t.setState(off?Tile.STATE_INACTIVE:Tile.STATE_ACTIVE);
  t.setSubtitle(!busy.isEmpty()?busy:!off?"On":app.isEmpty()?"Off":"Off for "+AutoStop.label(this,app));
  t.updateTile();
 }
}
