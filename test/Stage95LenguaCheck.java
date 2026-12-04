package com.bananalab.lite;
import java.io.*;import java.nio.file.*;import java.util.*;import java.util.regex.*;
import org.json.*;
/** Lengua 1, the own model trained on free text written by people: the phone computes what the training code computed, it predicts
 *  everyday sentences it never saw better than the tale model does, and what the chat offers is a labelled sentence that uses the word. */
public final class Stage95LenguaCheck {
 static int checks;
 static void check(boolean ok,String what){checks++;if(!ok)throw new AssertionError(what);}
 /** Bits needed to write the sentence after the prompt, end mark included. */
 static double bits(BananaTransformer m,String prompt,String sentence)throws Exception{List<Integer> ids=m.encode(sentence,m.context-70);ids.add(5);BananaTransformer.Session s=m.session();s.advance(2);s.advance(3);for(int v:m.encode(prompt,60))s.advance(v);float[] logits=s.step(4);double sum=0;for(int token:ids){sum-=Math.log(Math.max(1e-12,HeadTrainer.probabilities(logits)[token]));if(token!=5)logits=s.step(token);}return sum/Math.log(2);}
 static String topic(String sentence){Matcher w=Pattern.compile("[a-záéíóúüñ]+").matcher(sentence.toLowerCase(Locale.ROOT));String best="";while(w.find())if(w.group().length()>best.length())best=w.group();return best;}
 public static void main(String[] args)throws Exception{
  Path root=Paths.get(args.length>0?args[0]:".");byte[] file=Files.readAllBytes(root.resolve("assets/lengua1/lengua1.bin"));check(file.length>2000000&&file.length<3200000,"the model weighs under 3.2 MB: "+file.length);
  BananaTransformer m=BananaTransformer.container(new ByteArrayInputStream(file));check(m.vocabSize==4096&&m.context==192,"4096 pieces, 192 of context");
  JSONObject parity=new JSONObject(new String(Files.readAllBytes(root.resolve("test/resources/lengua1-parity.json")),"UTF-8"));JSONArray prompt=parity.getJSONArray("prompt"),expected=parity.getJSONArray("greedy");BananaTransformer.Session s=m.session();float[] out=null;for(int i=0;i<prompt.length();i++)out=s.step(prompt.getInt(i));for(int i=0;i<expected.length();i++){int best=5;for(int k=6;k<m.vocabSize;k++)if(out[k]>out[best])best=k;check(best==expected.getInt(i),"Java and the training code agree on piece "+i);out=s.step(best);}
  List<Integer> cut=m.encode("frase : perro",60);JSONArray head=parity.getJSONArray("prompt");check(cut.size()==head.length()-3,"same cutting of the prompt");for(int i=0;i<cut.size();i++)check(cut.get(i)==head.getInt(i+2),"same piece "+i);
  // Sentences of people that were kept apart from training
  List<String> held=new ArrayList<>();for(String line:Files.readAllLines(root.resolve("test/resources/lengua1-apartado.txt")))if(!line.startsWith("#")&&!line.isEmpty())held.add(line);check(held.size()==150,"150 held-out sentences");
  BananaTransformer teller;try(InputStream in=Files.newInputStream(root.resolve("assets/narrador2/narrador2.bin"))){teller=BananaTransformer.container(in);}double own=0,tale=0;int letters=0;for(String h:held){own+=bits(m,"frase : "+topic(h),h);tale+=bits(teller,"cuento : "+topic(h),h);letters+=h.length();}own/=letters;tale/=letters;
  check(Math.abs(own-parity.getDouble("bits_per_char_python"))<.02,"same bits per letter as the training code: "+own+" vs "+parity.getDouble("bits_per_char_python"));check(own<tale-.3,"everyday sentences never seen: Lengua needs "+own+" bits per letter, the tale model "+tale);
  // What the chat offers
  String[] common={"perro","casa","agua","libro","trabajo","tiempo","comer","amigo","ciudad","escuela","madre","noche"};int made=0;StringBuilder shown=new StringBuilder();for(String w:common){String line=Lengua.sentence(m,Arrays.asList(w),7);if(line==null)continue;made++;check(Lengua.uses(line,Arrays.asList(w)),"the sentence uses «"+w+"»: "+line);check(line.equals(Lengua.sentence(m,Arrays.asList(w),7)),"same seed, same sentence");check(line.length()<200&&line.matches(".*[.!?]$"),"a whole short sentence: "+line);if(shown.length()<300)shown.append(" | ").append(line);}
  check(made>=MADE,"a sentence for at least "+MADE+" of 12 common words: "+made);
  check(Lengua.uses("El niño corrió a casa.",Arrays.asList("correr","casa"))&&!Lengua.uses("El niño llegó a casa.",Arrays.asList("correr"))&&!Lengua.uses("Me gusta la casaca.",Arrays.asList("sol")),"a form of the word counts, another word does not");
  Lengua.model=null;check(Lengua.reply(null,"decime una frase con perro")==null&&Lengua.reply(null,"continuá esta frase: había una vez")==null,"without the model the chat goes on to its other ways");
  Lengua.model=m;String one=Lengua.reply(null,"decime una frase con casa");check(one!=null&&one.contains("Lengua 1")&&(one.contains("no es un dato")||one.contains("No me salió")),"labelled as invented: "+one);
  String more=Lengua.reply(null,"continuá esta frase: había una vez");check(more!=null&&(more.contains("no es un dato ni una cita")&&more.contains("había una vez")||more.contains("No me salió")),"the continuation keeps the beginning and says it is invented: "+more);
  check(Lengua.reply(null,"que es una frase")==null&&Lengua.reply(null,"cuanto es 2 mas 2")==null&&Lengua.reply(null,"decime una frase con uno, dos, tres y cuatro")==null,"other questions are not taken");
  check(Lengua.capitals("hola. ¿cómo estás? bien.").equals("hola. ¿Cómo estás? Bien."),"capital after a full stop");
  Lengua.model=null;
  System.out.println("PASS Stage95 lengua: "+checks+" checks; held-out sentences "+String.format(Locale.ROOT,"%.3f",own)+" bits per letter (tale model "+String.format(Locale.ROOT,"%.3f",tale)+"); sentences for "+made+"/12 common words"+shown);
 }
 static final int MADE=10;
}
