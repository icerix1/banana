package com.bananalab.lite;
import android.app.Service;import android.content.Intent;import android.os.*;
import java.util.*;
/** Runs code learned from pages in an isolated process: no permissions, no access to the app's files, no network. The code arrives
 *  as bytes and is loaded in memory. If it does not finish in time, the process ends itself. */
public final class SandboxService extends Service{
 final Messenger messenger=new Messenger(new Handler(Looper.getMainLooper()){@Override public void handleMessage(Message message){final Bundle in=message.getData();final Messenger reply=message.replyTo;final int limit=Math.max(500,Math.min(20000,in.getInt("timeout",5000)));
  Thread watchdog=new Thread(new Runnable(){public void run(){try{Thread.sleep(limit);}catch(InterruptedException e){return;}android.os.Process.killProcess(android.os.Process.myPid());}},"banana-sandbox-watchdog");watchdog.setDaemon(true);watchdog.start();
  new Thread(new Runnable(){public void run(){Bundle out=new Bundle();try{if(Build.VERSION.SDK_INT<26)throw new UnsupportedOperationException("Ejecutar código aislado necesita Android 8 o posterior.");byte[] dex=in.getByteArray("dex");if(dex==null){ParcelFileDescriptor file=in.getParcelable("dexFile");int size=in.getInt("dexSize");if(file==null||size<=0||size>12000000)throw new IllegalArgumentException("No llegó el código a ejecutar.");dex=new byte[size];try(java.io.DataInputStream data=new java.io.DataInputStream(new ParcelFileDescriptor.AutoCloseInputStream(file))){data.readFully(dex);}}ClassLoader loader=new dalvik.system.InMemoryDexClassLoader(java.nio.ByteBuffer.wrap(dex),SandboxService.class.getClassLoader());String cls=in.getString("class"),method=in.getString("method");String[] types=in.getStringArray("types");ArrayList<String> inputs=in.getStringArrayList("inputs"),results=new ArrayList<>();
    for(String row:inputs){try{results.add(LearnedCall.invoke(loader,cls,method,types,types.length==0?new String[0]:row.split("\u0001",-1)));}catch(Throwable e){results.add("\u0000"+(e.getMessage()==null?e.getClass().getSimpleName():e.getMessage()));}}out.putStringArrayList("results",results);out.putBoolean("ok",true);out.putInt("pid",android.os.Process.myPid());out.putInt("uid",android.os.Process.myUid());}catch(Throwable e){out.putString("error",e.getClass().getSimpleName()+": "+e.getMessage());}
   try{Message response=Message.obtain();response.setData(out);reply.send(response);}catch(Exception ignored){}}},"banana-sandbox-run").start();}});
 @Override public IBinder onBind(Intent intent){return messenger.getBinder();}
}
