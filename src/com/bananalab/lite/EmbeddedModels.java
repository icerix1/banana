package com.bananalab.lite;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/** Optional weights shipped in signed asset splits. No download is needed. */
final class EmbeddedModels {
 static final long CHUNK=512L*1024*1024;
 private static String root(OfflineModels.Pack p){return "embedded-models/"+p.id+"/";}
 private static String part(OfflineModels.Pack p,int index){return root(p)+String.format(java.util.Locale.ROOT,"part%03d.bin",index);}
 private static boolean compressed(Context c,OfflineModels.Pack p,int i,long expected)throws IOException{
  try(AssetFileDescriptor fd=c.getAssets().openFd(part(p,i))){
   if(fd.getLength()!=expected)throw new IOException("Parte GGUF inválida.");
   return false;
  }catch(FileNotFoundException missing){
   try(AssetFileDescriptor fd=c.getAssets().openFd(part(p,i)+".xz")){
    if(fd.getLength()<=0||fd.getLength()>=expected)throw new IOException("Parte XZ inválida.");
    return true;
   }
  }
 }
 private static long size(Context c,OfflineModels.Pack p)throws Exception{
  try(InputStream stream=c.getAssets().open(root(p)+"index.txt");
      BufferedReader r=new BufferedReader(new InputStreamReader(stream,StandardCharsets.UTF_8))){
   if(!p.sha.equals(r.readLine()))throw new IOException("Hash del modelo incorporado inválido.");
   long n=Long.parseLong(r.readLine());
   if(n<4||Math.abs(n-p.bytes)>100000000L)throw new IOException("Tamaño del modelo incorporado inválido.");
   return n;
  }
 }
 static boolean has(Context c,OfflineModels.Pack p){
  try{
   long n=size(c,p);
   for(int i=0;n>0;i++){
    long expected=Math.min(CHUNK,n);
    compressed(c,p,i,expected);
    n-=expected;
   }
   return true;
  }catch(Exception e){return false;}
 }
 static void restore(Context c,OfflineModels.Pack p,OutputStream out)throws Exception{
  long n=size(c,p),total=0;
  MessageDigest sha=MessageDigest.getInstance("SHA-256");
  byte[] buffer=new byte[1024*1024];
  for(int i=0;n>0;i++){
   long remain=Math.min(CHUNK,n);
   boolean xz=compressed(c,p,i,remain);
   String asset=part(p,i)+(xz?".xz":"");
   try(InputStream in=xz?Packed.xz(c.getAssets().open(asset,android.content.res.AssetManager.ACCESS_STREAMING)):c.getAssets().open(asset,android.content.res.AssetManager.ACCESS_STREAMING)){
    while(remain>0){
     if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
     int read=in.read(buffer,0,(int)Math.min(buffer.length,remain));
     if(read<0)throw new EOFException("Modelo incorporado incompleto.");
     sha.update(buffer,0,read);out.write(buffer,0,read);remain-=read;total+=read;
    }
    if(in.read()!=-1)throw new IOException("Parte del modelo demasiado grande.");
   }
   n-=Math.min(CHUNK,n);
  }
  if(!NeuralArchive.hex(sha.digest()).equals(p.sha))throw new IOException("SHA-256 del modelo incorporado incorrecto.");
 }
}
