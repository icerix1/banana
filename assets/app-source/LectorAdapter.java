package com.bananalab.lite;
import java.util.*;
/** Small adapters for studying: instead of moving every number of the reader's last layers, each large table of those layers gets
 *  two thin ones (A and B) and only they learn; the table used is the original plus A·B. What was learned fits in a few thousand
 *  numbers, can be removed exactly, and cannot wander far from the original reader. */
final class LectorAdapter{
 static final int RANK=4;static final int[] TABLES={2,4,8,10};/* qkv, o, f1, f2 among the twelve parameters of a layer */
 final int frozen;final float[][][] table,base,a,b;
 LectorAdapter(BananaTransformer m,int layers,long seed){frozen=Math.max(0,m.layers-layers);int n=(m.layers-frozen)*TABLES.length;table=new float[n][][];base=new float[n][][];a=new float[n][][];b=new float[n][][];Random random=new Random(seed);int k=0;for(int l=frozen;l<m.layers;l++){BananaTransformer.Block x=m.blocks[l];for(float[][] w:new float[][][]{x.qkv,x.o,x.f1,x.f2}){table[k]=w;base[k]=new float[w.length][];for(int i=0;i<w.length;i++)base[k][i]=w[i].clone();a[k]=new float[w.length][RANK];for(float[] row:a[k])for(int j=0;j<RANK;j++)row[j]=(float)(random.nextGaussian()*.1);b[k]=new float[RANK][w[0].length];k++;}}}
 /** How many numbers the adapter holds. */
 int size(){int n=0;for(int k=0;k<a.length;k++)n+=a[k].length*RANK+RANK*b[k][0].length;return n;}
 /** One study step: same reading and same error signal as the full method, but only A and B change. */
 void step(BananaTransformer m,TransformerTraining.Sequence s,float rate,Map<TransformerTraining.Sequence,float[][]> cache){int from=LectorTraining.first(s.labels);float[][] hidden=cache.get(s);if(hidden==null){hidden=TransformerTraining.lower(m,s.input,frozen);cache.put(s,hidden);}TransformerTraining.Tape tape=new TransformerTraining.Tape();TransformerTraining.Tensor logits=TransformerTraining.forwardTop(m,tape,hidden,from,frozen);TransformerTraining.loss(logits,Arrays.copyOfRange(s.labels,from,s.labels.length),true);tape.backward();
  float[][][] ga=new float[a.length][][],gb=new float[a.length][][];double norm=0;for(int k=0;k<a.length;k++){float[][] g=tape.params.get((k/TABLES.length)*12+TABLES[k%TABLES.length]).g;int in=g.length,out=g[0].length;ga[k]=new float[in][RANK];gb[k]=new float[RANK][out];for(int i=0;i<in;i++)for(int r=0;r<RANK;r++){float sum=0,ar=a[k][i][r];float[] br=b[k][r],gi=g[i],gbr=gb[k][r];for(int j=0;j<out;j++){sum+=gi[j]*br[j];gbr[j]+=ar*gi[j];}ga[k][i][r]=sum;}for(float[] row:ga[k])for(float v:row)norm+=(double)v*v;for(float[] row:gb[k])for(float v:row)norm+=(double)v*v;}
  float scale=rate*(norm>1?(float)(1/Math.sqrt(norm)):1);for(int k=0;k<a.length;k++){for(int i=0;i<a[k].length;i++)for(int r=0;r<RANK;r++)a[k][i][r]-=scale*ga[k][i][r];for(int r=0;r<RANK;r++)for(int j=0;j<b[k][r].length;j++)b[k][r][j]-=scale*gb[k][r][j];}apply();}
 /** Rewrites the reader's tables as original + A·B. */
 void apply(){for(int k=0;k<a.length;k++)for(int i=0;i<table[k].length;i++){float[] row=table[k][i],from=base[k][i];System.arraycopy(from,0,row,0,row.length);for(int r=0;r<RANK;r++){float ar=a[k][i][r];if(ar==0)continue;float[] br=b[k][r];for(int j=0;j<row.length;j++)row[j]+=ar*br[j];}}}
 /** Takes the adapter off: the reader is exactly the one it was. */
 void remove(){for(int k=0;k<a.length;k++)for(int i=0;i<table[k].length;i++)System.arraycopy(base[k][i],0,table[k][i],0,table[k][i].length);}
}
