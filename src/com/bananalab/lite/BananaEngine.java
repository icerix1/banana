package com.bananalab.lite;
import android.content.Context;import java.util.*;
/** Single orchestration point for conversation, tools and creation. No UI navigation. Exact tools and scene commands answer first; a search is read by the downloaded model, which cites the pages; everything else is free conversation with that model (Cerebro). */
final class BananaEngine{
 static final class Result{String text,topic,mode,studioId="";boolean importReference,changed,draft;SceneDraft scene;}
 static Result run(Context c,String message,List<String[]> history,String topic,boolean useTransformer,Semilla planner)throws Exception{Result out=MobileCore.run(c,message,history,topic,useTransformer,planner);if(out!=null&&out.text!=null){ConversationFeedback.observe(c,message,out);try{String news=ChatLanguage.normalize(message).startsWith("novedades")?null:ResearchStore.notice(c);if(news!=null)out.text+="\n\n"+news;}catch(Throwable ignored){}}return out;}
 /** What Banana already knows about the person and their notes that bear on the message, for the model's instructions. */
 /** The longer stretch of conversation the screen keeps for the language model; the short one still feeds every other part. */
 static volatile List<String[]> wide;
 static List<String[]> talk(List<String[]> history){List<String[]> w=wide;return w!=null?w:history;}
 static String notes(Context c,String message){StringBuilder b=new StringBuilder();try{android.content.SharedPreferences p=c.getSharedPreferences("banana-dialogue",0);String name=p.getString("name",""),interest=p.getString("interest","");if(!name.isEmpty())b.append("La persona se llama ").append(name).append(". ");if(!interest.isEmpty())b.append("Le interesa: ").append(interest).append(". ");String related=ProjectMemory.related(c,message);if(!related.isEmpty())b.append(related);}catch(Exception ignored){}return b.toString();}
 /** A search's result rewritten by the model from the pages found, with their addresses. Without a model, or for commands that are not a search, the text stays as it was. When the pages do not answer, or there was no connection, the model answers from memory and the reply says so. */
 static String researched(Context c,String message,String web,List<String[]> history)throws Exception{
  List<ResearchWeb.Doc> docs=ResearchConversation.found;boolean failed=ResearchConversation.failed;if(!Cerebro.available(c)||docs==null&&!failed)return web;
  String q=ChatLanguage.normalize(message);boolean explicit=q.matches("(?s)^(?:busca|buscame|investiga|averigua|lee https|consulta https|aprende sobre|segui aprendiendo|mantene actualizado|que guardaste|actualiza|amplia|resumi).*");
  try{
   if(docs!=null&&!docs.isEmpty()){String question=ResearchConversation.followup(q)?ResearchConversation.foundQuery:message;List<String[]> sources=new ArrayList<>();for(ResearchWeb.Doc d:docs)sources.add(new String[]{d.title,d.text,d.url});List<String[]> passages=Cerebro.passages(ResearchConversation.foundQuery.isEmpty()?question:ResearchConversation.foundQuery,sources,5000);
    if(!passages.isEmpty()){JavaChat.owner=Thread.currentThread();String answer=Cerebro.grounded(c,question,passages,"páginas de internet consultadas recién");if(answer!=null)return answer+"\n\nFuentes consultadas:"+Cerebro.cited(answer,passages)+"\nRedactado por el modelo a partir de esas páginas; puede haber leído mal alguna.";}
    if(explicit)return web;
    String own=Cerebro.chat(c,message,talk(history),notes(c,message));return own==null?web:own+"\n\n(Busqué en internet y las páginas que encontré no lo respondían. Esto sale de lo que recuerda el modelo: puede estar mal o desactualizado.)";}
   if(failed&&!explicit){String own=Cerebro.chat(c,message,talk(history),notes(c,message));if(own!=null)return own+"\n\n(No pude consultar internet, así que esto sale de lo que recuerda el modelo: puede estar mal o desactualizado."+(web.contains("Anoté la pregunta")?" Anoté la pregunta para buscarla cuando haya conexión; después escribí «novedades».)":")");}
  }catch(java.io.IOException e){if("Cancelado".equals(e.getMessage()))throw e;return web+"\n\n("+e.getMessage()+")";}finally{JavaChat.owner=null;}
  return web;}
 static Result raw(Context c,String message,List<String[]> history,String topic,boolean useTransformer,Semilla planner)throws Exception{
  BananaChat.Reply reply;String chosen=null;String mode="conversacion",studioId="";boolean showAnimation=false,importReference=false;
    String normalized=ChatLanguage.normalize(message);
    CreatorSession creator=CreatorMemory.load(c);
    SceneLibrary.Action saved=SceneLibrary.apply(c,message,creator.pending!=null?creator.pending:SceneStore.load(c));
    if(!saved.handled)saved=CharacterArchive.apply(c,message,creator.pending!=null?creator.pending:SceneStore.load(c));
    String utility=saved.handled?saved.text:Codigo.reply(message);if(utility==null&&!saved.handled)utility=LocalMath.reply(message);
    if(saved.scene!=null){if(creator.pending!=null)utility="Publicá o descartá el borrador antes de abrir otra escena.";else{CreatorMemory.save(c,creator,saved.scene);showAnimation=true;}}
if(utility==null)utility=ProjectMemory.reply(c,message);
    if(normalized.equals("resumi mi proyecto")){SceneDraft current=creator.pending!=null?creator.pending:SceneStore.load(c);utility=(current==null?"Todavía no hay una escena guardada.":(creator.pending!=null?"Borrador sin publicar.\n":"")+SceneGuide.summary(current))+"\n\n"+(utility==null?"":utility);}
    if(utility==null)utility=SceneGuide.reply(message,creator.pending!=null?creator.pending:SceneStore.load(c));
    if(utility==null)utility=LocalTools.reply(c,message);
    boolean modelSpoke=false;if(utility==null){String web=ResearchConversation.reply(c,message,topic,MobileCore.transport,true);if(web!=null){utility=researched(c,message,web,history);modelSpoke=!utility.equals(web);}}
    CreatorSession.Result creation=utility==null?creator.apply((planner==null?OwnBrain.load(c):planner),message,SceneStore.load(c)):new CreatorSession.Result(false,"",null);
    if(utility!=null){reply=new BananaChat.Reply(utility,topic);mode=modelSpoke?"modelo":"herramienta";}
    else if(creation.handled){
     if(Thread.currentThread().isInterrupted())throw new java.io.IOException("Cancelado");
     CreatorMemory.save(c,creator,creation.commit);
     studioId=creation.studioId;importReference=creation.importReference;showAnimation=creation.commit!=null;reply=new BananaChat.Reply(creation.text,topic);mode=creator.pending!=null?"borrador":"escena";
    }else if(normalized.matches("rehacer|rehace|rehace el cambio")){
     boolean restored=SceneStore.redo(c);showAnimation=restored;reply=new BananaChat.Reply(restored?"Rehice el cambio del dibujo.":"No hay cambios para rehacer.",topic);mode="escena";
    }else if(normalized.matches("deshacer|deshace|volver atras|deshace el cambio|dejalo como antes")){
     boolean restored=SceneStore.undo(c);showAnimation=restored;reply=new BananaChat.Reply(restored?"Deshice el último cambio del dibujo.":"No hay cambios anteriores.",topic);mode="escena";
    }else{
     String dialogue=DialogueMemory.reply(c,message);if(dialogue==null)dialogue=ConversationAssist.reply(c,message,creator.pending!=null?creator.pending:SceneStore.load(c));
     if(dialogue!=null)reply=new BananaChat.Reply(dialogue,topic);
     else if(!Cerebro.available(c)&&normalized.matches("(?s)^(?:busca|investiga|que es|quien es|que sabes sobre|busca informacion).*")){
      reply=BananaChat.reply(c,message,topic);mode="fuentes";
     }else if(Cerebro.available(c)){
      String text=Cerebro.chat(c,message,talk(history),notes(c,message));
      if(text==null){reply=new BananaChat.Reply("El modelo no escribió una respuesta. Probá de nuevo o reformulá el pedido.",topic);mode="clarificacion";}else{reply=new BananaChat.Reply(text,topic);mode="modelo";}
     }else{reply=BananaChat.reply(c,message,topic);mode="fuentes";if(reply.text.startsWith(BananaChat.UNKNOWN))reply=new BananaChat.Reply(Cerebro.missing(c),topic);}
    }
  Result out=new Result();out.text=reply.text;out.topic=reply.topic;out.mode=mode;out.studioId=studioId;out.importReference=importReference;out.changed=showAnimation;CreatorSession state=CreatorMemory.load(c);out.draft=state.pending!=null;out.scene=out.draft?state.pending.copy():SceneStore.load(c);return out;
 }
}
