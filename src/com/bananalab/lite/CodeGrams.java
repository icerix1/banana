package com.bananalab.lite;
import java.io.*;import java.util.*;
/** What ordinary Java code looks like letter by letter: how often each run of up to four characters appears. With it the reader
 *  can tell that after «Str» comes «i» and not «j», or that a line more likely ends in «;» than in «:». It is counted from the
 *  sources of the compiler that ships with the project, not learned by any network. */
final class CodeGrams{
 final Map<String,Integer> count=new HashMap<>();int total;static final double PRIOR=4,UNIFORM=1/96.0;
 static CodeGrams load(InputStream source)throws IOException{CodeGrams g=new CodeGrams();try(BufferedReader in=new BufferedReader(new InputStreamReader(source,"UTF-8"),65536)){String line;while((line=in.readLine())!=null){int tab=line.lastIndexOf('\t');if(tab<=0)continue;String key=line.substring(0,tab).replace("\\n","\n").replace("\\\\","\\");int n=Integer.parseInt(line.substring(tab+1));g.count.put(key,n);if(key.length()==1)g.total+=n;}}if(g.count.size()<1000||g.total<10000)throw new IOException("Tabla de secuencias de código inválida");return g;}
 /** Natural logarithm of how expected a character is after the given ones (the last three count). Longer runs seen in code weigh more; unseen ones fall back on shorter runs. */
 double log(String history,char c){if(c<32||c>126)return Math.log(UNIFORM/8);double p=UNIFORM;for(int k=0;k<=3&&k<=history.length();k++){String h=history.substring(history.length()-k);Integer base=k==0?Integer.valueOf(total):count.get(h);if(base==null||base==0)break;Integer with=count.get(h+c);p=((with==null?0:with)+PRIOR*p)/(base+PRIOR);}return Math.log(p);}
 /** Chooses, for every cell of a line, among its candidate characters: the reading that is likeliest for the eye and for code together. */
 void decode(CodeWords.Cell[] line,double weight,int beam){int first=0;while(first<line.length&&line[first].chars.length==0)first++;if(first==line.length)return;List<Object[]> paths=new ArrayList<>();paths.add(new Object[]{first>0?"\n ":"\n",new StringBuilder(),0.0});
  for(int i=first;i<line.length;i++){CodeWords.Cell cell=line[i];List<Object[]> next=new ArrayList<>();for(Object[] path:paths){String history=(String)path[0];StringBuilder text=(StringBuilder)path[1];double score=(Double)path[2];if(cell.chars.length==0){String h=history.endsWith(" ")?history:tail(history+" ");next.add(new Object[]{h,new StringBuilder(text).append(' '),history.endsWith(" ")?score:score+weight*log(history,' ')});continue;}for(int k=0;k<cell.chars.length;k++){if(cell.probs[k]<1e-4f)continue;char ch=cell.chars[k];next.add(new Object[]{tail(history+ch),new StringBuilder(text).append(ch),score+Math.log(cell.probs[k])+weight*log(history,ch)});}}
   Collections.sort(next,new Comparator<Object[]>(){public int compare(Object[] a,Object[] b){return Double.compare((Double)b[2],(Double)a[2]);}});paths=next.size()>beam?new ArrayList<>(next.subList(0,beam)):next;}
  String best=((StringBuilder)paths.get(0)[1]).toString();for(int i=first;i<line.length;i++)if(line[i].chars.length>0)line[i].chosen=best.charAt(i-first);}
 static String tail(String s){return s.length()>3?s.substring(s.length()-3):s;}
}
