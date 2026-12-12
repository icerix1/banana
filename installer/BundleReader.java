package com.bananalab.setup12;

import java.io.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.zip.*;

/** Read only the ordered parts pinned inside the signed installer. Never extract to a path. */
final class BundleReader {
 interface Writer {
  OutputStream open(String name,long size)throws IOException;
  void sync(OutputStream out)throws IOException;
  void progress(long copied,long total)throws IOException;
 }
 static final class Part {
  final String name,sha;final long size;
  Part(String line)throws IOException{
   String[] fields=line.split("\t");
   if(fields.length!=3||!fields[0].matches("base\\.apk|config\\.banana_[a-z0-9_]+\\.apk")
       ||!fields[2].matches("[a-f0-9]{64}"))throw new IOException("Índice corrupto");
   name=fields[0];size=Long.parseLong(fields[1]);sha=fields[2];
  }
 }
 final List<Part> parts=new ArrayList<>();long total;
 BundleReader(InputStream manifest)throws IOException{
  try(BufferedReader reader=new BufferedReader(new InputStreamReader(manifest,"UTF-8"))){
   String row;
   while((row=reader.readLine())!=null){Part p=new Part(row);parts.add(p);total+=p.size;}
  }
  if(parts.size()<2||!parts.get(0).name.equals("base.apk"))throw new IOException("Índice incompleto.");
 }
 void copy(InputStream bundle,Writer writer)throws Exception{
  byte[] buffer=new byte[1024*1024];long copied=0;
  MessageDigest digest=MessageDigest.getInstance("SHA-256");
  try(ZipInputStream in=new ZipInputStream(new BufferedInputStream(bundle,131072))){
   for(Part part:parts){
    ZipEntry entry=in.getNextEntry();
    if(entry==null||!part.name.equals(entry.getName())||entry.getSize()!=part.size||entry.getMethod()!=ZipEntry.STORED)
     throw new IOException("Elegí Banana-Full-12.apks de la misma descarga que el instalador.");
    digest.reset();long remaining=part.size;
    try(OutputStream out=writer.open(part.name,part.size)){
     while(remaining>0){
      if(Thread.currentThread().isInterrupted())throw new InterruptedIOException("Cancelado");
      int n=in.read(buffer,0,(int)Math.min(remaining,buffer.length));
      if(n==-1)throw new IOException("Descarga incompleta.");
      out.write(buffer,0,n);digest.update(buffer,0,n);remaining-=n;copied+=n;
      writer.progress(copied,total);
     }
     if(in.read()!=-1)throw new IOException("Parte demasiado grande.");
     StringBuilder hash=new StringBuilder();
     for(byte b:digest.digest())hash.append(String.format(Locale.ROOT,"%02x",b&255));
     if(!part.sha.contentEquals(hash))throw new IOException("La verificación falló en "+part.name+".");
     writer.sync(out);
    }
    in.closeEntry();
   }
  }
 }
}
