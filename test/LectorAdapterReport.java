package com.bananalab.lite;
import org.json.*;import java.io.*;import java.nio.file.*;import java.util.*;
/** Host comparison of two ways of studying a block on the device: moving every number of the last layers, or only small adapters.
 *  For each article: loss on other wordings of the same sentences (should go down) and on fixed control questions (should not go up).
 *  Usage: LectorAdapterReport modelo.bin ejemplos-dificiles.json salida.json articulos */
public final class LectorAdapterReport{
 public static void main(String[] a)throws Exception{byte[] file=Files.readAllBytes(Paths.get(a[0]));JSONArray examples=new JSONArray(new String(Files.readAllBytes(Paths.get(a[1])),"UTF-8"));int limit=Integer.parseInt(a[3]);
  String[] names={"completo","adaptador-0.05","adaptador-0.2","adaptador-0.8"};float[] rates={LectorTraining.RATE,.05f,.2f,.8f};int n=0;double[] gain=new double[names.length],drift=new double[names.length];int[] accepted=new int[names.length];long[] time=new long[names.length];Set<String> seen=new HashSet<>();int size=0;
  for(int e=0;e<examples.length()&&n<limit;e++){JSONArray row=examples.getJSONArray(e);String title=row.getString(0);if(!seen.add(title))continue;JSONArray c=row.getJSONArray(1);StringBuilder text=new StringBuilder();for(int k=0;k<c.length()&&k<8;k++)text.append(c.getString(k)).append(' ');
   BananaTransformer probe=BananaTransformer.container(new ByteArrayInputStream(file));LectorTraining.Batch b=LectorTraining.batch(probe,title,text.toString(),null,false);if(b.train.size()<4||b.eval.isEmpty())continue;n++;StringBuilder line=new StringBuilder("art "+n+" train "+b.train.size());
   for(int v=0;v<names.length;v++){BananaTransformer m=BananaTransformer.container(new ByteArrayInputStream(file));List<TransformerTraining.Sequence> controls=LectorTraining.controls(m);double before=LectorTraining.loss(m,b.eval,null),controlBefore=LectorTraining.loss(m,controls,null);long t=System.nanoTime();Map<TransformerTraining.Sequence,float[][]> cache=new IdentityHashMap<>();
    if(v==0){float[][] snapshot=TransformerTraining.snapshot(m);for(int epoch=0;epoch<LectorTraining.EPOCHS;epoch++)for(TransformerTraining.Sequence s:b.train){LectorTraining.stepTop(m,s,rates[v],cache);TransformerTraining.project(m,snapshot,LectorTraining.RADIUS);}}
    else{LectorAdapter adapter=new LectorAdapter(m,LectorTraining.TRAIN_LAYERS,7);size=adapter.size();for(int epoch=0;epoch<LectorTraining.EPOCHS;epoch++)for(TransformerTraining.Sequence s:b.train)adapter.step(m,s,rates[v],cache);}
    time[v]+=System.nanoTime()-t;double after=LectorTraining.loss(m,b.eval,null),controlAfter=LectorTraining.loss(m,controls,null);gain[v]+=before-after;drift[v]+=controlAfter-controlBefore;if(after<before-1e-4&&controlAfter<=controlBefore+LectorTraining.CONTROL_SLACK)accepted[v]++;line.append(String.format(Locale.ROOT," | %s %.4f→%.4f ctrl %+.4f",names[v],before,after,controlAfter-controlBefore));}
   System.out.println(line);}
  JSONObject out=new JSONObject().put("articles",n).put("adapterNumbers",size).put("rank",LectorAdapter.RANK);for(int v=0;v<names.length;v++)out.put(names[v],new JSONObject().put("rate",rates[v]).put("meanGainOnOtherWordings",gain[v]/n).put("meanControlDrift",drift[v]/n).put("acceptedByGate",accepted[v]).put("secondsPerBlockHostJvm",time[v]/1e9/n));
  out.put("note","Ganancia: baja de la pérdida en otras formulaciones de las mismas oraciones (más es mejor). Deriva: suba de la pérdida en preguntas de control fijas (menos es mejor).");Files.write(Paths.get(a[2]),out.toString(1).getBytes("UTF-8"));System.out.println(out.toString(1));}
}
