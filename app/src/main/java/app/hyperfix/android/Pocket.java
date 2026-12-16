package app.hyperfix.android;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Handler;
import android.os.HandlerThread;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

// Runs in the Shizuku worker. With the screen off a press may come from a pocket or a bag:
// the front proximity sensor is read once (on-change sensors report their state on registration).
final class Pocket {
 private static Handler handler;

 // True when covered, or when the sensor gives no answer in time (no action is the safe default).
 static boolean covered(Context c){
  if(c==null)return true;
  SensorManager m=c.getSystemService(SensorManager.class);
  if(m==null)return true;
  Sensor s=m.getDefaultSensor(Sensor.TYPE_PROXIMITY,true);
  if(s==null)s=m.getDefaultSensor(Sensor.TYPE_PROXIMITY);
  if(s==null)return true;
  synchronized(Pocket.class){
   if(handler==null){HandlerThread t=new HandlerThread("Hyperfix-pocket");t.start();handler=new Handler(t.getLooper());}
  }
  float[] value={-1};
  CountDownLatch got=new CountDownLatch(1);
  SensorEventListener l=new SensorEventListener(){
   @Override public void onSensorChanged(SensorEvent e){value[0]=e.values[0];got.countDown();}
   @Override public void onAccuracyChanged(Sensor x,int a){}
  };
  final Sensor sensor=s;
  try{
   if(!m.registerListener(l,sensor,SensorManager.SENSOR_DELAY_FASTEST,handler))return true;
   if(!got.await(400,TimeUnit.MILLISECONDS))return true;
   return value[0]<Math.min(sensor.getMaximumRange(),5f);
  }catch(InterruptedException e){return true;}
  finally{m.unregisterListener(l);}
 }
}
