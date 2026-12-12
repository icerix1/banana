package com.bananalab.lite;
import java.io.*;import java.util.*;
/** Banana 0.91: when the saved texts only give a sentence that resembles the question (picked by the own reader, no exact match),
 *  the app first tries its exact tools and a search on the internet, and keeps that sentence as a complement or as a fallback.
 *  Banana 0.92: questions that could not be searched are searched alone by the background job; what it finds is told once and listed. */
public final class Stage98SearchFirstCheck {
 static int checks;
 static void check(boolean ok,String what){checks++;if(!ok)throw new AssertionError(what);}
 public static void main(String[] args)throws Exception{
  final String r=args.length>0?args[0]:".";Packed.reset();Packed.source=new Packed.Source(){public InputStream open(String p)throws IOException{return new FileInputStream(r+"/assets/"+p);}};
  final Semilla planner=SemillaCheck.load(r+"/assets/language");CreatorPersistenceCheck.Fake c=new CreatorPersistenceCheck.Fake();NotebookDisk disk=NotebookDisk.of(c);String filler=" Este texto agrega contenido suficiente para que el documento tenga varias oraciones útiles y distintas entre sí.";
  disk.put("Tomás Rivel",new StringReader("Tomás Rivel fue un ingeniero ficticio de Quirema. Tomás Rivel nació el 3 de mayo de 1851 en Altamisa. Estudió en la escuela de puentes de Belorado. Murió en 1923 en Tindal. El puente mide 120 metros de largo."+filler),"https://example.com/rivel","web");
  String weak="¿Quién fue el presidente de Quirema?";String saved=KnowledgeNotebook.reply(c,weak);check(saved==null&&!KnowledgeNotebook.weak,"a question the saved texts do not answer gets no forced sentence: "+saved);
  String died=KnowledgeNotebook.reply(c,"¿Dónde murió Tomás Rivel?");check(died!=null&&died.contains("«Murió en 1923 en Tindal.»")&&!KnowledgeNotebook.weak,"the sentence that says what is asked, not the one that repeats the name: "+died);String studied=KnowledgeNotebook.reply(c,"¿Qué estudió Rivel?");check(studied!=null&&studied.contains("Belorado")&&!KnowledgeNotebook.weak,"the subject of the title counts in every sentence: "+studied);
  String exact=KnowledgeNotebook.reply(c,"¿Cuánto mide el puente?");check(exact!=null&&exact.contains("120 metros")&&!KnowledgeNotebook.weak,"an exact match in the saved texts is not weak");
  KnowledgeNotebook.reply(c,"¿Quién ganó el mundial de 2022?");check(!KnowledgeNotebook.weak,"nothing found is not weak");
  final int[] calls={0};final boolean[] fail={false};ResearchWeb.Transport old=MobileCore.transport;
  MobileCore.transport=new ResearchWeb.Transport(){public String get(String address,long deadline)throws Exception{calls[0]++;if(fail[0])throw new IOException("offline");if(address.contains("duckduckgo"))return "<a class=\"result__a\" href=\"https://example.org/rivel\">Presidentes de Quirema</a>";if(address.contains("example.org"))return "<html><title>Presidentes de Quirema</title><p>El primer presidente de Quirema fue Anselmo Dorvat, elegido en 1902. El presidente de Quirema gobierna durante cinco años y vive en la capital.</p></html>";throw new IOException("no");}};
  try{
   // With a connection: what the saved texts do not answer is looked up, with its source
   BananaEngine.Result out=MobileCore.run(c,weak,new ArrayList<String[]>(),"",true,planner);check(out!=null&&calls[0]>0&&out.mode.equals("herramienta")&&out.text.contains("example.org/rivel")&&out.text.contains("Dorvat")&&!out.text.contains("ingeniero ficticio"),"searched, and the saved sentence that does not answer is left out: "+(out==null?null:out.mode+" · "+out.text));
   // Without a connection: it says that it could not search, and makes nothing up
   ResearchStore.clear(c);fail[0]=true;int before=calls[0];out=MobileCore.run(c,weak,new ArrayList<String[]>(),"",true,planner);check(out!=null&&calls[0]>before&&!out.text.contains("Dorvat")&&!out.text.contains("ingeniero ficticio")&&out.text.contains("No pude"),"offline says so: "+(out==null?null:out.mode+" · "+out.text));
   // An exact saved answer does not go out
   fail[0]=false;before=calls[0];out=MobileCore.run(c,"¿Cuánto mide el puente?",new ArrayList<String[]>(),"",true,planner);check(out!=null&&calls[0]==before&&out.text.contains("120 metros"),"an exact saved answer makes no request");
   // Asking for what was saved does not go out either
   KnowledgeNotebook.reply(c,"¿Quién fue el presidente de Quirema según lo que guardaste?");check(!KnowledgeNotebook.weak,"asking for the saved text keeps it");
   // Private questions are never sent
   before=calls[0];check(ResearchConversation.privateQuestion("¿Cuál es mi contraseña de mi cuenta?")&&ResearchConversation.reply(c,"busca cual es mi contraseña de mi cuenta","",MobileCore.transport,true).contains("No voy a enviar tus datos personales")&&calls[0]==before,"a private question is not sent to the search engine");
   // An exact tool wins over the search
   before=calls[0];out=MobileCore.run(c,"¿Cuántos días faltan para navidad?",new ArrayList<String[]>(),"",true,planner);check(out!=null&&out.text.contains("día")&&calls[0]==before,"an exact tool answers without the internet: "+(out==null?null:out.text));
   // What could not be searched is written down and searched alone later
   ResearchStore.clear(c);fail[0]=true;MobileCore.run(c,weak,new ArrayList<String[]>(),"",true,planner);String waiting=ResearchStore.nextPending(c);check(!waiting.isEmpty(),"a failed search is written down");check(ResearchStore.notice(c)==null,"nothing new yet");
   ResearchConversation.updateOne(c,MobileCore.transport);check(ResearchStore.nextPending(c).equals(waiting)&&ResearchStore.array(c,"pending").getJSONObject(0).getInt("tries")==1,"a failure in the background keeps the question");
   fail[0]=false;ResearchConversation.updateOne(c,MobileCore.transport);check(ResearchStore.nextPending(c).isEmpty()&&ResearchStore.array(c,"news").length()==1&&ResearchStore.array(c,"docs").length()>0,"the background job found it");
   out=BananaEngine.run(c,"hola",new ArrayList<String[]>(),"",true,planner);check(out.text.contains("Mientras no estabas busqué por mi cuenta")&&out.text.contains("novedades"),"told once after the next answer: "+out.text);out=BananaEngine.run(c,"hola",new ArrayList<String[]>(),"",true,planner);check(!out.text.contains("Mientras no estabas"),"and only once");
   out=MobileCore.run(c,"¿Qué buscaste sola?",new ArrayList<String[]>(),"",true,planner);check(out.text.contains("Pregunta que había quedado sin responder")&&out.text.contains("example.org/rivel"),"the list of what it searched: "+out.text);
   fail[0]=true;ResearchStore.pend(c,"tema imposible de encontrar");for(int i=0;i<ResearchStore.MAX_TRIES;i++)ResearchConversation.updateOne(c,MobileCore.transport);check(ResearchStore.nextPending(c).isEmpty(),"given up after three failures");fail[0]=false;
   ResearchStore.prefs(c).edit().putBoolean("enabled",false).commit();check(!ResearchStore.pend(c,"otra pregunta"),"nothing is written down while paused");ResearchStore.prefs(c).edit().putBoolean("enabled",true).commit();
   // Questions followed on their own rotate; topics asked for stay
   ResearchStore.clear(c);for(int i=0;i<6;i++)ResearchStore.follow(c,"tema pedido "+i);ResearchStore.followAuto(c,"pregunta uno");Thread.sleep(3);ResearchStore.followAuto(c,"pregunta dos");ResearchStore.followAuto(c,"pregunta tres");check(ResearchStore.array(c,"topics").length()==8&&!ResearchStore.following(c,"pregunta uno")&&ResearchStore.following(c,"pregunta dos")&&ResearchStore.following(c,"pregunta tres")&&ResearchStore.following(c,"tema pedido 0"),"the oldest question followed alone gives its place");
   ResearchStore.clear(c);for(int i=0;i<8;i++)ResearchStore.follow(c,"tema pedido "+i);ResearchStore.followAuto(c,"pregunta nueva");check(!ResearchStore.following(c,"pregunta nueva")&&ResearchStore.array(c,"topics").length()==8,"topics asked for are never dropped");
   // A followed topic that brings a page not seen before is news
   ResearchStore.clear(c);ResearchStore.follow(c,"presidente de quirema");ResearchStore.documents(c,Arrays.asList(new ResearchWeb.Doc("viejo","https://example.org/viejo","texto viejo sobre rivel")));ResearchConversation.updateOne(c,MobileCore.transport);check(ResearchStore.array(c,"news").length()==1&&ResearchStore.array(c,"news").getJSONObject(0).getString("kind").equals("novedad"),"a new source on a followed topic is news");ResearchConversation.updateOne(c,MobileCore.transport);check(ResearchStore.array(c,"news").length()==1,"the same source again is not");
  }finally{MobileCore.transport=old;Packed.source=null;Packed.reset();}
  System.out.println("Stage98SearchFirstCheck OK ("+checks+" checks)");
 }
}
