package com.bananalab.lite;
import java.io.*;import java.security.MessageDigest;import java.util.*;
/** Open models on the phone: catalogue, choice by memory, resumable verified download, passages, citations and the answer order.
 *  The model itself is replaced by a fake here; with -Dbanana.llm=<library> and -Dbanana.model=<gguf> [-Dbanana.eye=<gguf>] a real one is also asked. */
public final class Stage106ModelsCheck{
 static int checks;
 static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);checks++;}
 static String sha(byte[] b)throws Exception{StringBuilder s=new StringBuilder();for(byte x:MessageDigest.getInstance("SHA-256").digest(b))s.append(String.format("%02x",x));return s.toString();}
 static BananaEngine.Result run(CreatorPersistenceCheck.Fake c,Semilla m,String text,List<String[]> history)throws Exception{return BananaEngine.run(c,text,history,"",true,m);}
 public static void main(String[] args)throws Exception{final String r=args[0];Packed.reset();Packed.source=new Packed.Source(){public InputStream open(String p)throws IOException{return new FileInputStream(r+"/assets/"+p);}};CreatorPersistenceCheck.Fake c=new CreatorPersistenceCheck.Fake();Semilla planner=SemillaCheck.load(r+"/assets/language");
  // Catalogue
  Set<String> ids=new HashSet<>(),names=new HashSet<>();
  for(Modelos.Model m:Modelos.ALL){check(ids.add(m.id)&&names.add(m.name),"one entry per model: "+m.id);check(m.url.startsWith("https://huggingface.co/")&&m.url.endsWith(".gguf")&&m.sha.matches("[0-9a-f]{64}")&&m.size>100000000L,"address, digest and size: "+m.id);check(m.eyeUrl==null?m.eyeSize==0&&!m.sees():m.eyeUrl.startsWith("https://huggingface.co/")&&m.eyeSha.matches("[0-9a-f]{64}")&&m.eyeSize>1000000L&&m.sees(),"eye of "+m.id);check(m.licence.equals("Apache-2.0")&&m.ram>=3,"licence and memory: "+m.id);check(Modelos.named(m.name)==m&&Modelos.named("descargá "+m.name.toLowerCase(Locale.ROOT))==m,"its own name finds it: "+m.name);}
  check(Modelos.named("qwen 4b").id.equals("qwen-4")&&Modelos.named("Qwen 3.5 0.8B").id.equals("qwen-0.8")&&Modelos.named("gemma e4").id.equals("gemma-e4")&&Modelos.named("gemma 4 e2b").id.equals("gemma-e2")&&Modelos.named("coder 7b").id.equals("coder-7")&&Modelos.named("qwen coder 1.5").id.equals("coder-1.5")&&Modelos.named("un modelo cualquiera")==null,"names as people write them");
  // What fits each phone
  c.memoria=(long)(3.6*(1L<<30));check(Modelos.gigas(c)==4&&Modelos.suggested(c).id.equals("qwen-0.8"),"a 4 GB phone gets the lightest: "+Modelos.suggested(c).id);
  c.memoria=(long)(5.5*(1L<<30));check(Modelos.suggested(c).id.equals("qwen-2"),"a 6 GB phone: "+Modelos.suggested(c).id);
  c.memoria=(long)(7.4*(1L<<30));check(Modelos.gigas(c)==8&&Modelos.suggested(c).id.equals("qwen-4")&&!Modelos.fits(c,Modelos.byId("gemma-e4")),"an «8 GB» phone that reports 7,4: "+Modelos.suggested(c).id);
  c.memoria=(long)(11.3*(1L<<30));check(Modelos.suggested(c).id.equals("gemma-e4"),"a 12 GB phone: "+Modelos.suggested(c).id);c.memoria=(long)(7.4*(1L<<30));
  check(Modelos.size(563036064L).equals("563 MB")&&Modelos.size(3398986144L).equals("3,4 GB"),"sizes as people read them");
  // Download: cut twice, continues from the byte it reached, and is only accepted whole and matching
  final byte[] data=new byte[300000];new Random(7).nextBytes(data);File dir=c.models(),whole=new File(dir,"prueba.gguf");final List<Long> froms=new ArrayList<>();final int[] cuts={2};
  Descarga.Opener server=new Descarga.Opener(){public InputStream open(String url,final long from,int[] answer){froms.add(from);answer[0]=from>0?206:200;final boolean cut=cuts[0]-->0;return new InputStream(){int at=(int)from,given;public int read()throws IOException{byte[] one=new byte[1];return read(one,0,1)<0?-1:one[0]&255;}public int read(byte[] b,int o,int n)throws IOException{if(cut&&given>=100000)throw new IOException("se cortó");if(at>=data.length)return -1;n=Math.min(n,Math.min(data.length-at,cut?100000-given:n));System.arraycopy(data,at,b,o,n);at+=n;given+=n;return n;}};}};
  final long[] seen={0};Descarga.Progress progress=new Descarga.Progress(){public void at(long done,long total){check(done>=0&&done<=total,"progress within the total");seen[0]=done;}};
  Descarga.file("https://ejemplo/prueba.gguf",whole,data.length,sha(data),server,progress,0,data.length);
  check(whole.isFile()&&whole.length()==data.length&&!Descarga.part(whole).exists()&&Arrays.equals(java.nio.file.Files.readAllBytes(whole.toPath()),data),"the file arrives whole after two cuts");
  check(froms.equals(Arrays.asList(0L,100000L,200000L))&&seen[0]==data.length,"each retry asks from the byte it reached: "+froms);
  froms.clear();Descarga.file("https://ejemplo/prueba.gguf",whole,data.length,sha(data),server,progress,0,data.length);check(froms.isEmpty(),"a whole file is not downloaded again");
  // A server that ignores the range starts over instead of gluing
  File again=new File(dir,"otra.gguf");try(FileOutputStream out=new FileOutputStream(Descarga.part(again))){out.write(new byte[5000]);}
  Descarga.file("https://ejemplo/otra.gguf",again,data.length,sha(data),new Descarga.Opener(){public InputStream open(String url,long from,int[] answer){answer[0]=200;return new ByteArrayInputStream(data);}},progress,0,data.length);check(Arrays.equals(java.nio.file.Files.readAllBytes(again.toPath()),data),"a full answer replaces the partial file");
  // A file that is not the published one is never accepted
  File bad=new File(dir,"mala.gguf");boolean refused=false;try{Descarga.file("https://ejemplo/mala.gguf",bad,data.length,sha(new byte[]{1}),new Descarga.Opener(){public InputStream open(String url,long from,int[] answer){answer[0]=200;return new ByteArrayInputStream(data);}},progress,0,data.length);}catch(IOException e){refused=e.getMessage().contains("no coincide");}
  check(refused&&!bad.exists()&&!Descarga.part(bad).exists(),"a different file is refused and deleted");
  boolean big=false;try{Descarga.file("https://ejemplo/larga.gguf",new File(dir,"larga.gguf"),1000,sha(data),new Descarga.Opener(){public InputStream open(String url,long from,int[] answer){answer[0]=200;return new ByteArrayInputStream(data);}},progress,0,1000);}catch(IOException e){big=true;}check(big&&!new File(dir,"larga.gguf").exists(),"a longer file than published is refused");
  // Installed, chosen, deleted (empty files of the published size stand in for the real ones)
  check(Modelos.installed(c).isEmpty()&&Modelos.active(c,false)==null&&Modelos.seeing(c)==null,"nothing installed at first");
  BananaEngine.Result out=run(c,planner,"modelos",null);check(out.mode.equals("modelos")&&out.text.contains("Qwen 3.5 4B")&&out.text.contains("Gemma 4 E4B")&&out.text.contains("Todavía no hay ninguno descargado")&&out.text.contains("«descargá Qwen 3.5 4B»"),"the list: "+out.text);
  out=run(c,planner,"usá qwen 4b",null);check(out.mode.equals("modelos")&&out.text.contains("todavía no está descargado"),"cannot choose what is not there: "+out.text);
  for(String id:new String[]{"qwen-0.8","qwen-4","coder-1.5"}){Modelos.Model m=Modelos.byId(id);try(RandomAccessFile f=new RandomAccessFile(m.file(c),"rw")){f.setLength(m.size);}if(m.eye(c)!=null)try(RandomAccessFile f=new RandomAccessFile(m.eye(c),"rw")){f.setLength(m.eyeSize);}}
  try(RandomAccessFile f=new RandomAccessFile(Modelos.byId("gemma-e4").file(c),"rw")){f.setLength(1000);}
  check(Modelos.installed(c).size()==3&&!Modelos.byId("gemma-e4").installed(c),"a file of another size does not count as installed");
  check(Modelos.active(c,false).id.equals("qwen-4")&&Modelos.active(c,true).id.equals("coder-1.5")&&Modelos.seeing(c).id.equals("qwen-4"),"the most capable that fits answers; code goes to the specialist");
  out=run(c,planner,"usá qwen 0.8b",null);check(out.text.contains("uso Qwen 3.5 0.8B")&&Modelos.active(c,false).id.equals("qwen-0.8")&&Modelos.active(c,true).id.equals("coder-1.5"),"the person's choice wins: "+out.text);
  out=run(c,planner,"borrá el modelo qwen 0.8",null);check(out.text.contains("Borré Qwen 3.5 0.8B")&&!Modelos.byId("qwen-0.8").file(c).exists()&&Modelos.active(c,false).id.equals("qwen-4"),"deleting falls back to what is left: "+out.text);
  c.memoria=(long)(3.6*(1L<<30));check(Modelos.active(c,false).id.equals("qwen-4"),"an installed model is used even when the phone is short of memory");c.memoria=(long)(7.4*(1L<<30));
  // Cleaning what models write
  check(Cerebro.clean("<think>pienso\nmucho</think>\n\nHola.").equals("Hola.")&&Cerebro.clean("  Hola  ").equals("Hola")&&Cerebro.clean("<think>sin cerrar").isEmpty(),"thinking never reaches the person");
  // Passages and citations
  List<String[]> sources=new ArrayList<>();
  sources.add(new String[]{"Volcanes","Los volcanes se forman donde el magma sube a la superficie. El Etna está en Sicilia y es el volcán más activo de Europa. Su última gran erupción dejó ceniza sobre Catania.","https://ejemplo.org/volcanes"});
  sources.add(new String[]{"Receta","Para el pan hacen falta harina, agua, sal y levadura. Se amasa diez minutos y se deja levar una hora.","user"});
  List<String[]> found=Cerebro.passages("¿dónde está el volcán Etna?",sources,3000);check(found.size()==1&&found.get(0)[0].equals("Volcanes")&&found.get(0)[1].contains("Sicilia")&&found.get(0)[2].contains("ejemplo.org"),"the piece that bears on the question: "+found.size());
  check(Cerebro.passages("¿cuánto mide la torre Eiffel?",sources,3000).isEmpty(),"nothing to read when no text is about it");
  check(Cerebro.cited("Está en Sicilia [1].",sources).equals("\n[1] Volcanes — https://ejemplo.org/volcanes")&&Cerebro.cited("Sin marcas.",sources).contains("[2] Receta")&&!Cerebro.cited("Sin marcas.",sources).contains("user"),"only what the answer cites is listed");
  // Answer order with a model standing in
  final List<List<String[]>> asked=new ArrayList<>();final String[] next={""};
  Cerebro.fake=new Cerebro.Fake(){public String answer(List<String[]> messages,boolean image){asked.add(messages);return next[0].equals("NO_ESTA")&&!messages.get(0)[1].contains("ÚNICAMENTE")?"No lo sé con certeza.":next[0];}};
  check(Cerebro.available(c),"a model is available");
  out=run(c,planner,"cuanto es 12 por 12",null);check(out.text.contains("144")&&asked.isEmpty(),"exact tools answer before any model: ["+out.mode+"] "+out.text);
  next[0]="<think>veamos</think>Los pulpos tienen tres corazones.";List<String[]> history=new ArrayList<>();history.add(new String[]{"hablemos de animales marinos","Dale, ¿cuál te interesa?"});
  out=run(c,planner,"contame algo curioso de los pulpos",history);List<String[]> last=asked.get(asked.size()-1);
  check(out.mode.equals("modelo")&&out.text.equals("Los pulpos tienen tres corazones."),"free conversation goes to the model: ["+out.mode+"] "+out.text);
  check(last.get(0)[0].equals("system")&&last.get(0)[1].contains("Hoy es")&&last.get(0)[1].contains("no inventes")&&last.get(1)[1].equals("hablemos de animales marinos")&&last.get(2)[0].equals("assistant")&&last.get(last.size()-1)[1].equals("contame algo curioso de los pulpos"),"it gets the rules, the date and the conversation so far");
  // Saved texts: the model reads them, cites them, and says so when they do not answer
  run(c,planner,"aprendé: El faro de Punta Mogotes se inauguró en 1891 en Mar del Plata. Tiene una torre de hierro de 35 metros traída desmontada desde Francia. Su luz se ve a unos 40 kilómetros mar adentro.",null);
  asked.clear();next[0]="Porque la torre de hierro se trajo desmontada desde Francia [1].";
  out=run(c,planner,"¿por qué se dice que el faro de Punta Mogotes es francés?",null);
  if(!asked.isEmpty()){List<String[]> read=asked.get(0);check(read.get(0)[1].contains("ÚNICAMENTE")&&read.get(1)[1].contains("desmontada desde Francia")&&read.get(1)[1].contains("Pregunta:"),"the model is handed the saved passage and told to use only that");check(out.text.contains("desde Francia [1]")&&out.text.contains("De lo guardado:"),"the answer names what it read: "+out.text);}
  else check(out.text.contains("Francia"),"or the exact reader answered by itself: ["+out.mode+"] "+out.text);
  asked.clear();next[0]="NO_ESTA";out=run(c,planner,"¿quién diseñó el faro de Punta Mogotes y cuánto cobró?",null);check(!out.text.contains("NO_ESTA"),"«not in the texts» is never shown as an answer: "+out.text);
  // Without a model the app says what is missing instead of making something up
  Cerebro.fake=null;for(Modelos.Model m:Modelos.ALL){m.file(c).delete();if(m.eye(c)!=null)m.eye(c).delete();}
  check(!Cerebro.available(c)&&Cerebro.chat(c,"hola",null,"")==null&&Cerebro.look(c,new byte[]{1},"¿qué hay?",50)==null,"no model, no generated answer");
  check(Cerebro.missing(c).contains(Llm.ready?"«descargá Qwen 3.5 4B»":"no pude cargar el motor")&&Cerebro.noEye(c).length()>40,"it tells the person what is missing: "+Cerebro.missing(c));
  out=run(c,planner,"entrena chat",null);check(out.text.contains("Ya no entreno un modelo de conversación propio"),"own chat training is gone and says so: "+out.text);
  // A real model, when one is given
  String model=System.getProperty("banana.model"),eye=System.getProperty("banana.eye");String real="";
  if(model!=null){check(Llm.ready,"native engine: "+Llm.state);long h=Llm.open(Llm.utf(model),eye==null?null:Llm.utf(eye),4096,4);check(h!=0,"model opens: "+Llm.error());
   final StringBuilder pieces=new StringBuilder();byte[][] roles={Llm.utf("system"),Llm.utf("user")},texts={Llm.utf("Respondé en castellano, en una sola oración."),Llm.utf("¿Cuál es la capital de Francia?")};
   String answer=Llm.text(Llm.ask(h,roles,texts,null,60,0.1f,new Llm.Sink(){public boolean piece(byte[] b){pieces.append(Llm.text(b));return true;}}));check(answer!=null&&Cerebro.clean(answer).toLowerCase(Locale.ROOT).contains("par")&&pieces.toString().equals(answer),"it answers, piece by piece: "+answer);
   check(Llm.count(h,Llm.utf("hola mundo"))>=2&&Llm.sees(h)==(eye!=null),"token count and eye");real=" Real model: «"+Cerebro.clean(answer)+"»";
   if(eye!=null){java.awt.image.BufferedImage picture=new java.awt.image.BufferedImage(256,256,java.awt.image.BufferedImage.TYPE_INT_RGB);java.awt.Graphics2D g=picture.createGraphics();g.setColor(java.awt.Color.WHITE);g.fillRect(0,0,256,256);g.setColor(java.awt.Color.RED);g.fillOval(48,48,160,160);g.dispose();ByteArrayOutputStream png=new ByteArrayOutputStream();javax.imageio.ImageIO.write(picture,"png",png);
    String sight=Llm.text(Llm.ask(h,new byte[][]{Llm.utf("user")},new byte[][]{Llm.utf("¿De qué color es el círculo de la imagen? Respondé con una palabra.")},png.toByteArray(),30,0.1f,new Llm.Sink(){public boolean piece(byte[] b){return true;}}));check(sight!=null&&Cerebro.clean(sight).toLowerCase(Locale.ROOT).matches("(?s).*\\b(?:roj[oa]|red)\\b.*"),"it sees a red circle: "+sight+" / "+Llm.error());real+=" Image: «"+Cerebro.clean(sight)+"»";}
   Llm.close(h);}
  System.out.println("PASS Stage106 models: catalogue, choice by memory, resumable verified download, passages, citations and answer order ("+checks+" checks)."+real);
 }
}
