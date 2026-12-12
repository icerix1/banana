package com.bananalab.lite;

import ai.onnxruntime.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.*;

/** XLM-R Unigram vocabulary and multilingual-e5-small on CPU. */
public final class E5Runtime {
 private final Map<String,Integer> ids = new HashMap<>(350000);
 private final float[] weights;
 private int maxLength;

 private E5Runtime(InputStream stream)throws IOException {
  try(DataInputStream in=new DataInputStream(new BufferedInputStream(stream,131072))){
   int n=in.readInt();
   if(n<200000||n>300000)throw new IOException("Vocabulario E5 incorrecto.");
   weights=new float[n];
   for(int i=0;i<n;i++){
    byte[] text=new byte[in.readUnsignedShort()];
    in.readFully(text);
    String piece=new String(text,StandardCharsets.UTF_8);
    ids.put(piece,i);
    weights[i]=in.readFloat();
    maxLength=Math.max(maxLength,piece.length());
   }
  }
 }
 private static volatile E5Runtime tokenizer;
 private static synchronized E5Runtime load(InputStream stream)throws IOException {
  if(tokenizer==null)tokenizer=new E5Runtime(stream);
  return tokenizer;
 }
 private long[] tokenize(String text) {
  String s="▁"+Normalizer.normalize(text,Normalizer.Form.NFKC).trim().replaceAll("[\\s\\p{Z}]+","▁");
  int n=s.length();
  int[] prev=new int[n+1],piece=new int[n+1];
  double[] scores=new double[n+1];
  Arrays.fill(scores,Double.NEGATIVE_INFINITY);
  scores[0]=0;
  for(int start=0;start<n;){
   int next=start+Character.charCount(s.codePointAt(start));
   for(int end=next;end<=n && end<=start+maxLength;end++){
    if(end<n&&Character.isLowSurrogate(s.charAt(end)))continue;
    Integer token=ids.get(s.substring(start,end));
    if(token==null&&end!=next)continue;
    double value=scores[start]+(token==null?-40:weights[token]);
    if(value>scores[end]){
     scores[end]=value;prev[end]=start;piece[end]=token==null?3:token;
    }
   }
   start=next;
  }
  int[] backwards=new int[n+1];int count=0;
  for(int end=n;end>0;end=prev[end]){
   if(piece[end]!=3||count==0||backwards[count-1]!=3)backwards[count++]=piece[end];
  }
  long[] result=new long[Math.min(190,count)+2];
  for(int i=1;i<result.length-1;i++)result[i]=backwards[count-i];
  result[result.length-1]=2;
  return result;
 }
 public static float[][] encode(String file,InputStream vocabulary,String[] texts)throws Exception{
  E5Runtime codec=load(vocabulary);
  float[][] output=new float[texts.length][];
  OrtEnvironment env=OrtEnvironment.getEnvironment();
  try(OrtSession.SessionOptions opt=new OrtSession.SessionOptions()){
   opt.setIntraOpNumThreads(2);
   opt.setInterOpNumThreads(1);
   try(OrtSession session=env.createSession(file,opt)){
    for(int i=0;i<texts.length;i++){
     if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
     long[] tokens=codec.tokenize(texts[i]);
     long[] mask=new long[tokens.length];Arrays.fill(mask,1);
     try(OnnxTensor input=OnnxTensor.createTensor(env,new long[][]{tokens});
         OnnxTensor attention=OnnxTensor.createTensor(env,new long[][]{mask});
         OnnxTensor types=OnnxTensor.createTensor(env,new long[1][tokens.length])){
      Map<String,OnnxTensor> args=new HashMap<>();
      args.put("input_ids",input);args.put("attention_mask",attention);
      if(session.getInputNames().contains("token_type_ids"))args.put("token_type_ids",types);
      try(OrtSession.Result res=session.run(args)){
       float[][] rows=((float[][][])res.get(0).getValue())[0];
       float[] v=new float[384];
       for(float[] row:rows)for(int k=0;k<v.length;k++)v[k]+=row[k];
       double sum=0;
       for(float x:v)sum+=x*x;
       if(!(sum>0))throw new IOException("Vector de memoria inválido.");
       double norm=Math.sqrt(sum);
       for(int k=0;k<v.length;k++)v[k]/=norm;
       output[i]=v;
      }
     }
    }
   }
  }
  return output;
 }
}
