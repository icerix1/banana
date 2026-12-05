package com.bananalab.lite;
import java.io.*;import java.util.*;
/** Decoder causal propio. Inferencia incremental con cache K/V en Java. */
final class BananaTransformer {
 BytePairs bytePairs;String tokenizerJson="";
 final int vocabSize,d,heads,layers,context,ff;final List<String> vocab=new ArrayList<>();final Map<String,Integer> ids=new HashMap<>();
 final float[][] embedding,position,head;final float[] normWeight,normBias,headBias;final Block[] blocks;
 static final class Block{float[] n1w,n1b,qkvb,ob,n2w,n2b,f1b,f2b;float[][] qkv,o,f1,f2;}
 static final class Result{final String text;final int count;final boolean limited;Result(String t,int n,boolean l){text=t;count=n;limited=l;}}
 BananaTransformer(InputStream weights,InputStream words)throws IOException{
  try(BufferedReader r=new BufferedReader(new InputStreamReader(words,"UTF-8"))){String s;while((s=r.readLine())!=null){ids.put(s,vocab.size());vocab.add(s);}}
  try(DataInputStream in=new DataInputStream(new BufferedInputStream(weights))){
   if(in.readInt()!=0x42544631)throw new IOException("Transformer incompatible");vocabSize=in.readInt();d=in.readInt();heads=in.readInt();layers=in.readInt();context=in.readInt();ff=in.readInt();
   boolean general=vocabSize>=262&&d>=32&&d<=512&&heads>=1&&heads<=16&&d%heads==0&&layers>=1&&layers<=16&&context>=64&&context<=1024&&ff>=d&&ff<=4096;if(vocabSize!=vocab.size()||vocabSize<6||vocabSize>16384||!(general||(d==48&&heads==4&&layers==2&&context==96&&ff==192)||(d==64&&heads==4&&layers==2&&(context==128||context==192)&&ff==256)||((d==96&&ff==384||d==128&&ff==512)&&heads==4&&layers==3&&context==384)))throw new IOException("Dimensiones del Transformer invalidas");
   embedding=matrix(in,vocabSize,d);position=matrix(in,context,d);blocks=new Block[layers];
   for(int l=0;l<layers;l++){Block b=new Block();b.n1w=vector(in,d);b.n1b=vector(in,d);b.qkv=matrix(in,d,3*d);b.qkvb=vector(in,3*d);b.o=matrix(in,d,d);b.ob=vector(in,d);b.n2w=vector(in,d);b.n2b=vector(in,d);b.f1=matrix(in,d,ff);b.f1b=vector(in,ff);b.f2=matrix(in,ff,d);b.f2b=vector(in,d);blocks[l]=b;}
   normWeight=vector(in,d);normBias=vector(in,d);head=matrix(in,d,vocabSize);headBias=vector(in,vocabSize);
  }
 }
 BananaTransformer(InputStream weights,InputStream vocab,InputStream tokenizer)throws Exception{this(weights,vocab);tokenizerJson=BytePairs.text(tokenizer);bytePairs=new BytePairs(tokenizerJson,this.vocab);}
 static byte[] part(DataInputStream in,int limit)throws IOException{int n=in.readInt();if(n<0||n>limit)throw new IOException("Modelo lector inválido");byte[] b=new byte[n];in.readFully(b);return b;}
 /** Reader checkpoint: weights, vocabulary and tokenizer in one immutable file, because they grow together. */
 static BananaTransformer container(InputStream source)throws Exception{try(DataInputStream in=new DataInputStream(new BufferedInputStream(source,65536))){int magic=in.readInt();if(magic!=0x42524431&&magic!=0x42525131)throw new IOException("Modelo lector incompatible");byte[] weights=part(in,96000000),words=part(in,2000000),tokenizer=part(in,4000000);if(magic==0x42525131)weights=expand(weights);return new BananaTransformer(new ByteArrayInputStream(weights),new ByteArrayInputStream(words),new ByteArrayInputStream(tokenizer));}}
 /** Compact weights (one byte per number, with one scale per row; the output layer is the word table turned) back to ordinary ones.
  *  A file a quarter of the size; the numbers lose a little precision, measured before shipping. */
 static byte[] expand(byte[] packed)throws IOException{DataInputStream in=new DataInputStream(new ByteArrayInputStream(packed));int vocab=in.readInt(),d=in.readInt(),heads=in.readInt(),layers=in.readInt(),context=in.readInt(),ff=in.readInt();if(vocab<6||vocab>16384||d<32||d>512||layers<1||layers>16||context<64||context>1024||ff<d||ff>4096)throw new IOException("Dimensiones del Transformer invalidas");
  long floats=(long)vocab*d*2+(long)context*d+(long)layers*(4L*d+3L*d*d+3*d+(long)d*d+d+2L*d*ff+ff+d)+2*d+vocab;if(floats>24000000)throw new IOException("Modelo lector inválido");java.nio.ByteBuffer out=java.nio.ByteBuffer.allocate((int)(28+floats*4));out.putInt(0x42544631).putInt(vocab).putInt(d).putInt(heads).putInt(layers).putInt(context).putInt(ff);
  float[][] table=rows(in,out,vocab,d,true);rows(in,out,context,d,false);for(int l=0;l<layers;l++){plain(in,out,2*d);rows(in,out,d,3*d,false);plain(in,out,3*d);rows(in,out,d,d,false);plain(in,out,3*d);rows(in,out,d,ff,false);plain(in,out,ff);rows(in,out,ff,d,false);plain(in,out,d);}plain(in,out,2*d);for(int j=0;j<d;j++)for(int i=0;i<vocab;i++)out.putFloat(table[i][j]);plain(in,out,vocab);if(in.read()!=-1||out.remaining()!=0)throw new IOException("Modelo lector inválido");return out.array();}
 private static void plain(DataInputStream in,java.nio.ByteBuffer out,int n)throws IOException{for(int i=0;i<n;i++)out.putFloat(in.readFloat());}
 private static float[][] rows(DataInputStream in,java.nio.ByteBuffer out,int n,int m,boolean keep)throws IOException{float[][] kept=keep?new float[n][m]:null;byte[] row=new byte[m];for(int i=0;i<n;i++){float scale=in.readFloat();in.readFully(row);for(int j=0;j<m;j++){float v=scale*(float)row[j];out.putFloat(v);if(keep)kept[i][j]=v;}}return kept;}
 byte[] container()throws IOException{ByteArrayOutputStream weights=new ByteArrayOutputStream();save(weights);StringBuilder words=new StringBuilder();for(String w:vocab)words.append(w).append('\n');ByteArrayOutputStream out=new ByteArrayOutputStream(weights.size()+200000);DataOutputStream data=new DataOutputStream(out);data.writeInt(0x42524431);for(byte[] b:new byte[][]{weights.toByteArray(),words.toString().getBytes("UTF-8"),tokenizerJson.getBytes("UTF-8")}){data.writeInt(b.length);data.write(b);}data.flush();return out.toByteArray();}
 long parameters(){long n=0;for(float[] p:TransformerTraining.parameters(this))n+=p.length;return n;}
 private static float[] vector(DataInputStream in,int n)throws IOException{float[] a=new float[n];for(int i=0;i<n;i++){a[i]=in.readFloat();if(Float.isNaN(a[i])||Float.isInfinite(a[i]))throw new IOException("Pesos invalidos");}return a;}
 private static float[][] matrix(DataInputStream in,int n,int m)throws IOException{float[][] a=new float[n][];for(int i=0;i<n;i++)a[i]=vector(in,m);return a;}
 /** Native sums when the library loaded and proved itself (Fast); the same loop in Java otherwise. Small products are not worth the call. */
 static boolean fast=Fast.ready;
 private static float[] linear(float[] x,float[][] w,float[] b){float[] y=b.clone();if(fast&&(long)x.length*y.length>=8192&&Fast.linear(x,w,y)==0)return y;for(int i=0;i<x.length;i++)for(int j=0;j<y.length;j++)y[j]+=x[i]*w[i][j];return y;}
 private static float[] norm(float[] x,float[] weight,float[] bias){float mean=0,var=0;for(float z:x)mean+=z;mean/=x.length;for(float z:x)var+=(z-mean)*(z-mean);float scale=1f/(float)Math.sqrt(var/x.length+1e-5f);float[] y=new float[x.length];for(int i=0;i<x.length;i++)y[i]=(x[i]-mean)*scale*weight[i]+bias[i];return y;}
 final class Session{
  final float[][][] keys=new float[layers][context][d],values=new float[layers][context][d];int used=0;float[] features;
  float[] step(int token){advance(token);return linear(features,head,headBias);}
  /** Reads a prompt token without computing the output distribution. */
  void advance(int token){
   if(token<0||token>=vocabSize||used>=context)throw new IllegalArgumentException("Contexto excedido");
   float[] x=embedding[token].clone();for(int i=0;i<d;i++)x[i]+=position[used][i];
   for(int l=0;l<layers;l++){
    Block b=blocks[l];float[] qkv=linear(norm(x,b.n1w,b.n1b),b.qkv,b.qkvb);System.arraycopy(qkv,d,keys[l][used],0,d);System.arraycopy(qkv,2*d,values[l][used],0,d);float[] att=new float[d];int width=d/heads;
    for(int h=0;h<heads;h++){
     float[] scores=new float[used+1];float max=-Float.MAX_VALUE,sum=0;
     for(int p=0;p<=used;p++){float score=0;for(int j=0;j<width;j++)score+=qkv[h*width+j]*keys[l][p][h*width+j];scores[p]=score/(float)Math.sqrt(width);max=Math.max(max,scores[p]);}
     for(int p=0;p<=used;p++){scores[p]=(float)Math.exp(scores[p]-max);sum+=scores[p];}
     for(int p=0;p<=used;p++)for(int j=0;j<width;j++)att[h*width+j]+=scores[p]/sum*values[l][p][h*width+j];
    }
    float[] residual=linear(att,b.o,b.ob);for(int j=0;j<d;j++)x[j]+=residual[j];float[] hidden=linear(norm(x,b.n2w,b.n2b),b.f1,b.f1b);for(int j=0;j<ff;j++)hidden[j]=Math.max(0,hidden[j]);residual=linear(hidden,b.f2,b.f2b);for(int j=0;j<d;j++)x[j]+=residual[j];
   }
   used++;features=norm(x,normWeight,normBias);
  }
 }
 void save(OutputStream stream)throws IOException{DataOutputStream out=new DataOutputStream(new BufferedOutputStream(stream));out.writeInt(0x42544631);for(int n:new int[]{vocabSize,d,heads,layers,context,ff})out.writeInt(n);write(out,embedding);write(out,position);for(Block b:blocks){write(out,b.n1w);write(out,b.n1b);write(out,b.qkv);write(out,b.qkvb);write(out,b.o);write(out,b.ob);write(out,b.n2w);write(out,b.n2b);write(out,b.f1);write(out,b.f1b);write(out,b.f2);write(out,b.f2b);}write(out,normWeight);write(out,normBias);write(out,head);write(out,headBias);out.flush();}
 static void write(DataOutputStream out,float[] a)throws IOException{for(float v:a){if(Float.isNaN(v)||Float.isInfinite(v))throw new IOException("Peso inválido.");out.writeFloat(v);}}
 static void write(DataOutputStream out,float[][] a)throws IOException{for(float[] row:a)write(out,row);}
 Session session(){return new Session();}
 List<Integer> encode(String text,int maximum){if(bytePairs!=null)try{return bytePairs.encode(text.toLowerCase(java.util.Locale.ROOT),maximum);}catch(java.io.UnsupportedEncodingException e){throw new IllegalArgumentException(e);}List<String> words=new ArrayList<>();java.util.regex.Matcher matcher=java.util.regex.Pattern.compile("[a-z]+|[0-9]+|[.,!?;:]").matcher(Knowledge.normalize(text));while(matcher.find()&&words.size()<160)words.add(matcher.group());List<Integer> tokens=new ArrayList<>();for(int i=0;i<Math.min(words.size(),maximum);i++){Integer n=ids.get(words.get(i));tokens.add(n==null?1:n);}return tokens;}
 Result generate(String request,String previousUser,String previousReply)throws IOException{
  List<String[]> history=new ArrayList<>();if(!previousUser.isEmpty()&&!previousReply.isEmpty())history.add(new String[]{previousUser,previousReply});return generate(request,history);
 }
 Result generate(String request,List<String[]> history)throws IOException{
  List<Integer> user=encode(request,bytePairs!=null?96:32);if(user.isEmpty())return new Result("Escribi un mensaje para generar texto.",0,false);int unknown=0;for(int n:user)if(n==1)unknown++;
  if(unknown>user.size()/2)return new Result("No conozco suficientes palabras de ese pedido. Proba una frase mas sencilla o usa el chat con fuentes.",0,false);
  List<Integer> prompt=new ArrayList<>();prompt.add(2);
  List<List<Integer>> pairs=new ArrayList<>();int budget=context-(bytePairs!=null?116:52)-user.size()-3;
  for(int i=history.size()-1;i>=0&&pairs.size()<3;i--){String[] pair=history.get(i);List<Integer> tokens=new ArrayList<>();tokens.add(3);tokens.addAll(encode(pair[0],bytePairs!=null?24:16));tokens.add(4);tokens.addAll(encode(pair[1],bytePairs!=null?40:20));tokens.add(5);if(tokens.size()>budget)break;pairs.add(0,tokens);budget-=tokens.size();}
  for(List<Integer> pair:pairs)prompt.addAll(pair);
  prompt.add(3);prompt.addAll(user);prompt.add(4);Session session=session();float[] logits=null;long deadline=System.nanoTime()+(bytePairs!=null?60L:30L)*1000*1000*1000;
  for(int n:prompt){if(Thread.currentThread().isInterrupted())throw new IOException("Generacion cancelada");logits=session.step(n);}
  StringBuilder answer=new StringBuilder();List<Integer> answerIds=new ArrayList<>();int count=0;boolean stopped=false;
  while(count<(bytePairs!=null?112:48)&&session.used<context){
   if(Thread.currentThread().isInterrupted()||System.nanoTime()>deadline)throw new IOException("Generacion interrumpida o tiempo agotado");
   int best=5;for(int i=6;i<vocabSize;i++)if(logits[i]>logits[best])best=i;
   if(best==5){stopped=true;break;}
   answerIds.add(best);String word=vocab.get(best);if(answer.length()>0&&!word.matches("[.,!?;:]"))answer.append(' ');answer.append(word);count++;logits=session.step(best);
  }
  String text=(bytePairs!=null?bytePairs.decode(answerIds):answer.toString()).trim();if(text.isEmpty())text="El modelo no produjo una respuesta. Proba otra frase.";
  return new Result(text,count,!stopped);
 }
}
