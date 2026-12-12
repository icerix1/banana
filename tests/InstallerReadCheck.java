package com.bananalab.setup12;
import java.io.*;

public class InstallerReadCheck {
 public static void main(String[] args)throws Exception{
  BundleReader r=new BundleReader(new FileInputStream(args[0]));
  if(r.parts.size()<14||r.total>5500000000L)throw new AssertionError("Part count or size mismatch");
  try(InputStream in=new FileInputStream(args[1])){
   r.copy(in,new BundleReader.Writer(){
    long finished=0;
    public OutputStream open(String name,long size){
     return new OutputStream(){
      public void write(int b){}
      public void write(byte[] bytes,int off,int len){}
     };
    }
    public void sync(OutputStream out){}
    public void progress(long n,long total){
     if(n<=finished||n>total)throw new AssertionError("Invalid progress");
     finished=n;
    }
   });
  }
  System.out.println("Verified installer stream: "+r.parts.size()+" signed APKs / "+r.total+" bytes");
 }
}
