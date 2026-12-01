package com.bananalab.lite;
import java.util.*;
/** Memory instead of training: every judged pair seen while studying (a sentence, a question, and whether the sentence answered it)
 *  leaves the model's internal state and the verdict. When a new decision resembles remembered ones, their verdicts weigh in.
 *  Reading more fills the memory at once; nothing here changes the weights. */
final class LectorMemory{
 static final int NEIGHBOURS=8;
 /** How alike a remembered decision must be to count: .9 while studying, stricter for the user's own verdicts. */
 double close=.9;final int width,capacity;final float[] keys;final boolean[] verdicts;int size,next;
 LectorMemory(int width,int capacity){this.width=width;this.capacity=capacity;keys=new float[width*capacity];verdicts=new boolean[capacity];}
 /** The oldest entry is overwritten when full. */
 void add(float[] state,boolean yes){System.arraycopy(state,0,keys,next*width,width);verdicts[next]=yes;next=(next+1)%capacity;if(size<capacity)size++;}
 /** {share of «si» among the nearest remembered decisions weighted by likeness, likeness of the nearest one}; null when empty. */
 double[] recall(float[] state){if(size==0)return null;double[] best=new double[NEIGHBOURS];boolean[] label=new boolean[NEIGHBOURS];int kept=0;for(int e=0;e<size;e++){double dot=0;int at=e*width;for(int i=0;i<width;i++)dot+=keys[at+i]*state[i];if(kept<NEIGHBOURS){best[kept]=dot;label[kept]=verdicts[e];kept++;}else{int low=0;for(int k=1;k<NEIGHBOURS;k++)if(best[k]<best[low])low=k;if(dot>best[low]){best[low]=dot;label[low]=verdicts[e];}}}
  double yes=0,all=0,top=-1;for(int k=0;k<kept;k++){top=Math.max(top,best[k]);if(best[k]<close)continue;double w=Math.exp((best[k]-1)*40);all+=w;if(label[k])yes+=w;}return all==0?new double[]{-1,top}:new double[]{yes/all,top};}
 /** The model's own probability moved towards what memory says, only when memory holds something very similar. */
 double blend(double p,float[] state,double weight){double[] r=recall(state);if(r==null||r[0]<0)return p;return (1-weight)*p+weight*r[0];}
 /** Remembers the study examples of a block: each «si» with its sentence and each «no» with a neighbouring one. */
 void study(BananaTransformer m,String title,List<LectorTraining.Probe> probes)throws Exception{for(LectorTraining.Probe p:probes){int n=p.sentences.size();if(n<2)continue;for(String q:new String[]{p.study,p.question}){String asked=Lector.plainQuestion(q);int[] yes=Lector.pair(m,title,p.target>0?p.sentences.get(p.target-1):null,p.sentences.get(p.target),asked);int other=(p.target+1)%n;int[] no=Lector.pair(m,title,other>0?p.sentences.get(other-1):null,p.sentences.get(other),asked);if(yes!=null)add(Lector.state(m,yes),true);if(no!=null)add(Lector.state(m,no),false);if(p.study.equals(p.question))break;}}}
}
