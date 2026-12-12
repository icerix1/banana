package com.bananalab.lite;

import java.io.*;
import java.util.*;
import java.nio.file.*;
import java.nio.*;

public class LocalEngineCheck {
 private static double dot(float[] a,float[] b){
  double total=0;for(int i=0;i<a.length;i++)total+=a[i]*b[i];
  return total;
 }
 public static void main(String[] args)throws Exception{
  File root=new File(args[0]);
  System.loadLibrary("bananallm");
  System.loadLibrary("bananaspeech");
  String[] ids={"whisper","e5","vision","projector","function"};
  Map<String,byte[]> paths=new HashMap<>();
  for(int i=0;i<ids.length;i++)paths.put(ids[i],LocalEngines.bytes(new File(root,args[i+2]).getAbsolutePath()));
  try(InputStream stream=new FileInputStream(new File(root,"e5.vocab"))){
   float[][] vectors=E5Runtime.encode(new File(root,args[3]).getAbsolutePath(),stream,
     new String[]{"query: ¿Cómo se llama el juego que programo?","passage: Estoy programando un juego llamado Spinout Arena.",
        "passage: Hoy compré verduras para una ensalada."});
   double game=dot(vectors[0],vectors[1]),food=dot(vectors[0],vectors[2]);
   System.out.println("E5 scores: "+game+" and "+food);
   if(!(game>food))throw new AssertionError("E5 did not rank the game first");
  }
  byte[] audio=Files.readAllBytes(Paths.get(args[1]));
  ShortBuffer sb=ByteBuffer.wrap(audio,44,audio.length-44).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer();
  float[] pcm=new float[sb.remaining()];
  for(int i=0;i<pcm.length;i++)pcm[i]=sb.get()/32768f;
  String speech=LocalEngines.decoded(LocalEngines.speech(paths.get("whisper"),pcm,false));
  System.out.println("Whisper: "+speech.substring(0,Math.min(48,speech.length())));
  if(!speech.toLowerCase(Locale.ROOT).contains("country"))throw new AssertionError("Whisper audio mismatch");
  byte[] rgb=new byte[300*300*3];
  for(int i=0;i<rgb.length;i+=3)rgb[i]=(byte)245;
  String answer=LocalEngines.decoded(LocalEngines.infer(paths.get("vision"),paths.get("projector"),
      LocalEngines.bytes("What is the main color of this image?"),rgb,300,300));
  System.out.println("Vision: "+answer.substring(0,Math.min(96,answer.length())));
  if(!answer.toLowerCase(Locale.ROOT).contains("red"))throw new AssertionError("Vision color mismatch");
  int calls=0;
  String[] expected={"models","calculate","recall"};
  for(String q:new String[]{"List the installed AI models","Calculate 45 + 56","Buscá en mis recuerdos sobre mi juego"}){
   String text=LocalEngines.decoded(LocalEngines.infer(paths.get("function"),null,LocalEngines.bytes(LocalEngines.format(q)),null,0,0));
   System.out.println("FunctionGemma: "+text.substring(0,Math.min(150,text.length())));
   if(!expected[calls++].equals(LocalEngines.tool(text)))throw new AssertionError("Wrong function: "+text);
  }
  if(calls!=3||!LocalEngines.tool("call:models{action:delete}").isEmpty()||!LocalEngines.tool("call:delete{}").isEmpty())throw new AssertionError("Invalid function selection");
  System.out.println("Four specialist engines checked");
 }
}
