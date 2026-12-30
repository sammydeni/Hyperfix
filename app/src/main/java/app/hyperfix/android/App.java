package app.hyperfix.android;

import android.app.Application;
import rikka.shizuku.Shizuku;

// Shizuku+ hands its binder only to running processes (it does not start stopped apps).
// Whenever this process runs (app opened, boot, periodic Watch job) and the binder arrives,
// Resume restarts what the user left on.
public final class App extends Application {
 @Override public void onCreate(){
  super.onCreate();
  Bridge.app=this;
  ProfileSync.listen(this);
  ChargeCycle.listen(this);
  Watch.sync(this);
  Walls.listen(this);
  getSystemService(android.app.NotificationManager.class).cancel(8); // Retired theme reset alert.
  Walls.run(this);
  Shizuku.addBinderReceivedListenerSticky(()->new Thread(()->Resume.run(this,"Shizuku start"),"Hyperfix-resume").start());
  // Shizuku stopped: warn if it does not come back within a minute.
  Shizuku.addBinderDeadListener(()->Alert.later(this,60000));
 }
}
