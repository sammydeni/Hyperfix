package app.hyperfix.android;

import android.app.KeyguardManager;
import android.content.Context;
import android.os.*;

// The Shizuku process has no Activity. Ask the app about the screen before acting.
final class TrialGuard extends Binder {
 private final Context app;
 TrialGuard(Context c){app=c.getApplicationContext();}
 @Override protected boolean onTransact(int code,Parcel data,Parcel reply,int flags){
  if(code!=1 && code!=2)return false;
  data.enforceInterface("app.hyperfix.android.guard");
  if(code==2)return true;
  if(reply==null)return false;
  long token=Binder.clearCallingIdentity();
  try{
   boolean unlocked=app.getSystemService(PowerManager.class).isInteractive()
     && !app.getSystemService(KeyguardManager.class).isKeyguardLocked();
   reply.writeNoException();
   reply.writeInt(unlocked?1:0);
   return true;
  }finally{Binder.restoreCallingIdentity(token);}
 }
 static void notifyService(IBinder guard,String message,boolean ended){
  Parcel d=Parcel.obtain();
  try{
   d.writeInterfaceToken("app.hyperfix.android.guard");
   d.writeString(message);
   d.writeInt(ended?1:0);
   guard.transact(2,d,null,IBinder.FLAG_ONEWAY);
  }catch(RemoteException ignored){}finally{d.recycle();}
 }
 static boolean unlocked(IBinder guard)throws RemoteException{
  Parcel d=Parcel.obtain(),r=Parcel.obtain();
  try{
   d.writeInterfaceToken("app.hyperfix.android.guard");
   if(guard==null || !guard.transact(1,d,r,0))return false;
   r.readException();
   return r.readInt()==1;
  }finally{d.recycle();r.recycle();}
 }
}
