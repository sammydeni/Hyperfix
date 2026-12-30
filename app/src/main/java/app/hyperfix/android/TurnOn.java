package app.hyperfix.android;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

// "Turn on" in the notification shown while everything is off. Not exported.
public final class TurnOn extends BroadcastReceiver {
 @Override public void onReceive(Context c,Intent i){OffSwitch.flip(c,true);}
}
