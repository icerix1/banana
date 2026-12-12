package com.bananalab.lite;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.*;
import android.net.Uri;
import android.os.Build;
import java.io.*;
import java.nio.*;
import java.util.Arrays;

/** Local input only. Never writes recordings, photos or decoded PCM to disk. */
final class LocalMedia {
 static final int RATE=16000,MAX_SECONDS=120,MAX_SAMPLES=RATE*MAX_SECONDS;
 static Bitmap load(Context c,Uri uri)throws Exception{
  BitmapFactory.Options opt=new BitmapFactory.Options();
  opt.inJustDecodeBounds=true;
  try(InputStream in=c.getContentResolver().openInputStream(uri)){BitmapFactory.decodeStream(in,null,opt);}
  if(opt.outWidth<=0||opt.outHeight<=0)throw new IOException("No pude abrir esa imagen.");
  opt.inJustDecodeBounds=false;opt.inSampleSize=1;
  while(Math.max(opt.outWidth,opt.outHeight)/opt.inSampleSize>1024)opt.inSampleSize*=2;
  Bitmap bitmap;
  try(InputStream in=c.getContentResolver().openInputStream(uri)){bitmap=BitmapFactory.decodeStream(in,null,opt);}
  if(bitmap==null)throw new IOException("Formato de imagen no compatible.");
  if(Build.VERSION.SDK_INT>=24){
   int degrees=0;
   try(InputStream in=c.getContentResolver().openInputStream(uri)){
    int orientation=new ExifInterface(in).getAttributeInt(ExifInterface.TAG_ORIENTATION,1);
    degrees=orientation==6?90:orientation==3?180:orientation==8?270:0;
   }catch(IOException ignored){}
   if(degrees!=0){
    Matrix m=new Matrix();m.postRotate(degrees);
    Bitmap rotated=Bitmap.createBitmap(bitmap,0,0,bitmap.getWidth(),bitmap.getHeight(),m,true);
    if(rotated!=bitmap)bitmap.recycle();
    bitmap=rotated;
   }
  }
  return bitmap;
 }
 static String describe(Context c,Bitmap source,String query)throws Exception{
  int width=source.getWidth(),height=source.getHeight();
  double ratio=Math.min(1.0,640.0/Math.max(width,height));
  int w=Math.max(1,(int)(width*ratio)),h=Math.max(1,(int)(height*ratio));
  Bitmap bitmap=Bitmap.createScaledBitmap(source,w,h,true);
  int[] colors=new int[w*h];bitmap.getPixels(colors,0,w,0,0,w,h);
  if(bitmap!=source)bitmap.recycle();
  byte[] rgb=new byte[colors.length*3];
  int i=0;
  for(int col:colors){rgb[i++]=(byte)(col>>16);rgb[i++]=(byte)(col>>8);rgb[i++]=(byte)col;}
  return OfflineSkills.see(c,rgb,w,h,query);
 }
 static final class Microphone {
  volatile boolean stopped;
  float[] record()throws IOException{
   int buffer=Math.max(6400,AudioRecord.getMinBufferSize(RATE,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT));
   AudioRecord recorder=new AudioRecord(MediaRecorder.AudioSource.MIC,RATE,AudioFormat.CHANNEL_IN_MONO,
       AudioFormat.ENCODING_PCM_16BIT,buffer);
   float[] samples=new float[MAX_SAMPLES];int total=0;
   try{
    if(recorder.getState()!=AudioRecord.STATE_INITIALIZED)throw new IOException("Micrófono no disponible.");
    short[] frame=new short[1600];
    recorder.startRecording();
    if(recorder.getRecordingState()!=AudioRecord.RECORDSTATE_RECORDING)throw new IOException("No se pudo iniciar la grabación.");
    while(total<samples.length&&!stopped){
     if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
     int n=recorder.read(frame,0,Math.min(samples.length-total,frame.length));
     if(n<=0)throw new IOException("Falló la grabación.");
     for(int i=0;i<n;i++)samples[total++]=frame[i]/32768f;
    }
   }finally{
    if(recorder.getRecordingState()==AudioRecord.RECORDSTATE_RECORDING)recorder.stop();
    recorder.release();
   }
   return Arrays.copyOf(samples,total);
  }
 }
 static final class Mono {
  final float[] values=new float[MAX_SAMPLES];
  int used,phase;
  void read(ByteBuffer block,int channels,int rate,int encoding)throws IOException{
   if(channels<=0||channels>16||rate<8000||rate>384000)throw new IOException("Formato de audio no válido.");
   boolean floating=encoding==AudioFormat.ENCODING_PCM_FLOAT;
   if(!floating&&encoding!=AudioFormat.ENCODING_PCM_16BIT)throw new IOException("Audio no compatible. Probá con WAV o MP3.");
   block.order(ByteOrder.LITTLE_ENDIAN);
   while(block.remaining()>=(floating?4:2)*channels){
    float sum=0;
    for(int i=0;i<channels;i++)sum+=floating?block.getFloat():block.getShort()/32768f;
    phase+=RATE;
    while(phase>=rate){
     if(used==values.length)throw new IOException("Elegí un audio de hasta dos minutos.");
     values[used++]=sum/channels;
     phase-=rate;
    }
   }
  }
 }
 static float[] audio(Context c,Uri uri)throws Exception{
  MediaExtractor ex=new MediaExtractor();MediaCodec codec=null;
  try{
   ex.setDataSource(c,uri,null);
   MediaFormat src=null;
   for(int i=0;i<ex.getTrackCount();i++){
    MediaFormat format=ex.getTrackFormat(i);
    if(format.getString(MediaFormat.KEY_MIME).startsWith("audio/")){src=format;ex.selectTrack(i);break;}
   }
   if(src==null)throw new IOException("Sin pista de audio compatible.");
   if(src.containsKey(MediaFormat.KEY_DURATION)&&src.getLong(MediaFormat.KEY_DURATION)>120000000L)
    throw new IOException("El audio supera los dos minutos.");
   codec=MediaCodec.createDecoderByType(src.getString(MediaFormat.KEY_MIME));codec.configure(src,null,null,0);codec.start();
   MediaCodec.BufferInfo info=new MediaCodec.BufferInfo();
   boolean done=false;Mono mono=new Mono();MediaFormat out=src;
   long deadline=android.os.SystemClock.elapsedRealtime()+90000L;
   while(true){
    if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
    if(android.os.SystemClock.elapsedRealtime()>deadline)throw new IOException("El audio tardó demasiado en abrirse.");
    if(!done){
     int idx=codec.dequeueInputBuffer(10000);
     if(idx>=0){
      ByteBuffer b=codec.getInputBuffer(idx);b.clear();
      int n=ex.readSampleData(b,0);
      if(n<0){codec.queueInputBuffer(idx,0,0,0,MediaCodec.BUFFER_FLAG_END_OF_STREAM);done=true;}
      else{codec.queueInputBuffer(idx,0,n,Math.max(0,ex.getSampleTime()),0);ex.advance();}
     }
    }
    int i=codec.dequeueOutputBuffer(info,10000);
    if(i==MediaCodec.INFO_OUTPUT_FORMAT_CHANGED)out=codec.getOutputFormat();
    else if(i>=0){
     if(info.size>0){
      ByteBuffer b=codec.getOutputBuffer(i);b.position(info.offset);b.limit(info.offset+info.size);
      mono.read(b,out.getInteger(MediaFormat.KEY_CHANNEL_COUNT),out.getInteger(MediaFormat.KEY_SAMPLE_RATE),
          out.containsKey("pcm-encoding")?out.getInteger("pcm-encoding"):AudioFormat.ENCODING_PCM_16BIT);
     }
     codec.releaseOutputBuffer(i,false);
     if((info.flags&MediaCodec.BUFFER_FLAG_END_OF_STREAM)!=0)break;
    }
   }
   return Arrays.copyOf(mono.values,mono.used);
  }finally{if(codec!=null)codec.release();ex.release();}
 }
}
