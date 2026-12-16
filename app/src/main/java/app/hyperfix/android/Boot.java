package app.hyperfix.android;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

// After a reboot or an update: starting the process lets App receive Shizuku's binder when
// Shizuku+ comes up (it starts on boot), and keeps the periodic check scheduled.
public final class Boot extends BroadcastReceiver {
 @Override public void onReceive(Context c,Intent i){Watch.sync(c);}
}
