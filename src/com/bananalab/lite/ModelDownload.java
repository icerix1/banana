package com.bananalab.lite;

import android.content.Context;
import java.io.*;
import java.net.*;
import javax.net.ssl.HttpsURLConnection;

/** Fetch only catalog weights; no prompts, API keys or user files leave the device. */
final class ModelDownload {
 interface Progress { void update(OfflineModels.Pack pack,long bytes,int index,int count); }

 private static URL validated(URL url)throws IOException{
  if(!"https".equalsIgnoreCase(url.getProtocol())||url.getUserInfo()!=null)
   throw new IOException("Redirección no segura.");
  String h=url.getHost().toLowerCase(java.util.Locale.ROOT);
  if(!(h.equals("huggingface.co")||h.endsWith(".huggingface.co")
    ||h.equals("hf.co")||h.endsWith(".hf.co")
    ||h.equals("xethub.hf.co")||h.endsWith(".xethub.hf.co")
    ||h.equals("huggingface.cloud")||h.endsWith(".huggingface.cloud")))
   throw new IOException("Servidor de descarga inesperado.");
  return url;
 }

 private static void fetch(Context c,OfflineModels.Pack p,OfflineModels.Progress progress)throws Exception{
  URL url=validated(new URL(p.download()));
  for(int i=0;i<12;i++){
   if(Thread.currentThread().isInterrupted())throw new InterruptedIOException("Descarga cancelada.");
   HttpsURLConnection conn=(HttpsURLConnection)url.openConnection();
   try{
    conn.setInstanceFollowRedirects(false);
    conn.setConnectTimeout(20000);conn.setReadTimeout(45000);
    conn.setRequestProperty("Accept-Encoding","identity");
    conn.setRequestProperty("User-Agent","Banana-Android-ModelInstaller/1.0");
    int code=conn.getResponseCode();
    if(code==301||code==302||code==303||code==307||code==308){
     String location=conn.getHeaderField("Location");
     if(location==null)throw new IOException("Redirección incompleta.");
     url=validated(new URL(url,location));continue;
    }
    if(code!=200)throw new IOException("Descarga HTTP "+code+" de "+p.name+".");
    String length=conn.getHeaderField("Content-Length");
    if(length!=null){long n=Long.parseLong(length);if(Math.abs(n-p.bytes)>100000000L)throw new IOException("Tamaño remoto inesperado.");}
    // The shared importer streams straight to private storage and verifies the pinned SHA-256.
    OfflineModels.install(c,p,conn.getInputStream(),progress);
    return;
   }finally{conn.disconnect();}
  }
  throw new IOException("Demasiadas redirecciones.");
 }

 static synchronized void all(Context c,Progress progress)throws Exception{
  long missing=OfflineModels.missingBytes(c);
  if(missing==0)return;
  if(OfflineModels.folder(c).getUsableSpace()<missing+400000000L)
   throw new IOException("Espacio insuficiente. Se necesitan aproximadamente "+((missing+400000000L)/1000000)+" MB libres.");
  int index=0,count=OfflineModels.PACKS.length;
  for(OfflineModels.Pack p:OfflineModels.PACKS){
   int n=++index;
   if(Thread.currentThread().isInterrupted())throw new InterruptedIOException("Descarga cancelada.");
   if(OfflineModels.installed(c,p))continue;
   if(progress!=null)progress.update(p,0,n,count);
   fetch(c,p,bytes->{if(progress!=null)progress.update(p,bytes,n,count);});
  }
 }
}
