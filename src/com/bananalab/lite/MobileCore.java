package com.bananalab.lite;
import android.content.*;import org.json.*;import java.util.*;import java.util.regex.*;
/** Android-only working memory and constrained tool planning. Optional external conversation, without remote tool execution. */
final class MobileCore{
 static SharedPreferences prefs(Context c){return c.getSharedPreferences("banana-mobile-core",0);}
 static BananaEngine.Result say(Context c,String text,String mode)throws Exception{BananaEngine.Result out=new BananaEngine.Result();out.text=text;out.mode=mode;out.topic=BananaConversation.topic(c);CreatorSession state=CreatorMemory.load(c);out.draft=state.pending!=null;out.scene=out.draft?state.pending.copy():SceneStore.load(c);return out;}
 static SceneDraft scene(Context c)throws Exception{CreatorSession state=CreatorMemory.load(c);return state.pending!=null?state.pending:SceneStore.load(c);}
 static String rewrite(String input){String q=CreationRequest.normalize(input).replaceFirst("^no[, ]+","");q=q.replaceAll("\\b(el|la) que entra\\b","$1 que entro");Matcher m=Pattern.compile("(?:hace que )?(.+?) (?:tiene que ser|deberia ser|debe ser) (azul|rojo|roja|verde|amarillo|amarilla|violeta|rosa|blanco|blanca|negro|negra)").matcher(q);if(m.matches())return "pone a "+m.group(1)+" "+m.group(2);if(!q.contains(" dice ")&&q.matches("(?s).*(?:el|la) que (?:entro|habla|baila|salta).*"))return q;return input;}
 static void resetConversation(Context c){RequestDialogue.clear(c);prefs(c).edit().remove("lastMessage").remove("lastCommand").remove("lastReply").remove("lastMode").remove("lastEffect").remove("lastLesson").remove("repair").apply();}
 static JSONArray aliases(Context c){try{return new JSONArray(prefs(c).getString("aliases","[]"));}catch(Exception e){return new JSONArray();}}
 static String alias(Context c,String message)throws Exception{String q=ChatLanguage.normalize(message);JSONArray a=aliases(c);for(int i=0;i<a.length();i++){JSONObject row=a.getJSONObject(i);if(row.getString("phrase").equals(q))return row.getString("command");}return message;}
 static String teach(Context c,String message)throws Exception{Matcher m=Pattern.compile("(?isu)^cuando diga [\"“](.+?)[\"”] quiero decir [\"“](.+?)[\"”]$").matcher(message.trim());if(!m.matches())return null;String phrase=ChatLanguage.normalize(m.group(1)),command=m.group(2).trim();if(phrase.length()<3||phrase.length()>80||command.length()>400||!CreationRequest.normalize(command).matches("(?s)^(?:crea|creame|agrega|pone|cambia|continua|hace|voz de|quita) .*")||phrase.matches("(?s)^(?:aplica|deshacer|rehacer|borra|olvida|mis frases|cuando diga|aprende).*"))return "Usá una frase de tres a ochenta caracteres y una orden de escena de hasta cuatrocientos. No se pueden reemplazar controles de borrado, historial o planes.";JSONArray a=aliases(c),next=new JSONArray();for(int i=0;i<a.length();i++)if(!a.getJSONObject(i).getString("phrase").equals(phrase))next.put(a.getJSONObject(i));if(next.length()>=32)return "Llegamos a treinta y dos frases. Borrá una con ‘olvida la frase …’.";next.put(new JSONObject().put("phrase",phrase).put("command",command));if(!prefs(c).edit().putString("aliases",next.toString()).commit())throw new java.io.IOException("No pude guardar la frase.");return "Guardé tu equivalencia local: «"+phrase+"» → «"+command+"». No ejecuté la orden todavía. Es una regla que vos enseñaste, no entrenamiento automático del modelo.";}
 static String explain(Context c){SharedPreferences p=prefs(c);String request=p.getString("lastMessage",""),command=p.getString("lastCommand",""),mode=p.getString("lastMode","");if(request.isEmpty())return "Todavía no hay un pedido registrado por este núcleo.";return "Tu pedido fue: "+request+"\nLo interpreté como: "+command+"\nRuta utilizada: "+mode+".\n"+p.getString("lastEffect","No registré un cambio de escena.")+"\nEsto describe operaciones y resultados guardados; no es una explicación de un razonamiento general que el modelo no tiene.";}
 static void record(Context c,String message,String command,BananaEngine.Result out,SceneDraft before)throws Exception{PlannerExperience.record(c,command,out);String effect=out.changed&&out.scene!=null?TaskReceipt.describe(before,out.scene,new String[]{command}):"No apliqué cambios a la escena en esa respuesta.";if(!prefs(c).edit().putString("lastMessage",message).putString("lastCommand",command).putString("lastReply",out.text.substring(0,Math.min(6000,out.text.length()))).putString("lastMode",out.mode).putString("lastEffect",effect).commit())throw new java.io.IOException("El resultado se produjo, pero no pude guardar su registro conversacional.");}
 /** Used when the saved texts only gave a sentence that resembles the question: exact tools and facts first, then a search on the internet. null when none of them answers (no connection, nothing readable, a private question). */
 static ResearchWeb.Transport transport=ResearchWeb.NETWORK;static volatile boolean searched;
 static String elsewhere(Context c,String command,String topic){searched=false;try{String exact=LocalTools.reply(c,command);if(exact!=null)return exact;}catch(Throwable ignored){}
  try{if(Thread.currentThread().isInterrupted()||ResearchConversation.privateQuestion(command)||!ResearchConversation.question(command))return null;JavaChat.phase("Lo guardado no alcanza: busco en internet…");searched=true;String web=ResearchConversation.reply(c,command,topic,transport,true);return web==null||web.contains("No pude obtener fuentes pertinentes")||web.startsWith("Decime qué tema")?null:web;}catch(Throwable failed){return null;}}
 static BananaEngine.Result run(Context c,String message,List<String[]> history,String topic,boolean transformer,Semilla planner)throws Exception{
  DurableCode.awaitReady();PlannerDispatch.receipt.remove();
  boolean originalRoute=message.regionMatches(true,0,"herramientas banana:",0,"herramientas banana:".length());
  if(originalRoute)message=message.substring("herramientas banana:".length()).trim();
  boolean directOffline=!originalRoute&&message.regionMatches(true,0,"modelo offline:",0,"modelo offline:".length());
  if(directOffline||(!originalRoute&&OfflineModels.enabled(c))){
   String query=directOffline?message.substring("modelo offline:".length()).trim():message;
   if(query.isEmpty()||query.length()>8000)return say(c,"Escribí una consulta de 1 a 8000 caracteres.","conversacion");
   if(!directOffline){
    String exact=LocalMath.reply(query);if(exact==null)exact=LocalTools.reply(c,query);
    if(exact!=null)return say(c,exact,"herramienta");
   }
   try{return say(c,OfflineModels.answer(c,query,history),"modelo_offline");}
   catch(Exception failure){
    if(Thread.currentThread().isInterrupted())throw failure;
    if(!directOffline&&transformer){
     try{
      BananaTransformer.Result generated=TransformerBrain.reply(c,query,history);
      if(TextQuality.acceptable(c,generated.text,query,history))return say(c,"[Modelo offline no disponible · Transformer original de Banana]\n"+generated.text,"transformer");
     }catch(Exception unavailable){if(Thread.currentThread().isInterrupted())throw unavailable;}
    }
    return say(c,"No pude responder con el modelo offline. "+(failure.getMessage()==null?"Revisá los modelos y la RAM.":failure.getMessage())+" No envié esta consulta a un modelo remoto.","conversacion");
   }
  }
  if(message.regionMatches(true,0,"modelo externo:",0,15)){
   String prompt=message.substring(15).trim();
   if(!ExternalModel.enabled(c))return say(c,"Activá el modelo externo en Proyecto > Opciones > Modelo externo.","conversacion");
   if(prompt.isEmpty()||prompt.length()>8000)return say(c,"Escribí una consulta de 1 a 8000 caracteres después de modelo externo:.","conversacion");
   try{String answer=ExternalModel.answer(c,prompt,history);if(answer!=null)return say(c,answer,"modelo_externo");}
   catch(Exception e){if(Thread.currentThread().isInterrupted())throw e;}
   return say(c,"No recibí una respuesta del modelo externo. Revisá la URL HTTPS, el identificador, la clave y la conexión. No se usó el motor local para esta prueba.","conversacion");
  }
  BananaEngine.Result loop=LearningLoop.handle(c,message);if(loop!=null)return loop;
  BananaEngine.Result readingWeights=ReadingTraining.handle(c,message);if(readingWeights!=null)return readingWeights;
  BananaEngine.Result feedbackResult=ConversationFeedback.handle(c,message);if(feedbackResult!=null)return feedbackResult;
  BananaEngine.Result clarification=RequestDialogue.handle(c,message);if(clarification!=null)return clarification;
  String social=ChatBank.social(c,message);if(social!=null)return say(c,social,"conversacion");
  BananaEngine.Result invented=Inventor.handle(c,message);if(invented!=null)return invented;BananaEngine.Result skilled=LearnedSkills.handle(c,message);if(skilled!=null)return skilled;if(ExampleLibs.asks(message))return say(c,ExampleLibs.list(c),"app_ajuste");
  BananaEngine.Result coder=SelfCoder.handle(c,message);if(coder!=null)return coder;
  BananaEngine.Result examples=CodeBank.handle(c,message);if(examples!=null)return examples;BananaEngine.Result crawling=CrawlJob.handle(c,message);if(crawling!=null)return crawling;
  BananaEngine.Result video=VideoNotes.handle(c,message);if(video!=null)return video;BananaEngine.Result sight=CodeSight.handle(c,message);if(sight!=null)return sight;
  BananaEngine.Result notebook=KnowledgeNotebook.handle(c,message);if(notebook!=null){String about=VideoNotes.takeNotice();if(about!=null&&notebook.text!=null&&!notebook.text.startsWith("No "))notebook.text+="\n\n"+about;return notebook;}
  BananaEngine.Result general=GeneralSourceChat.handle(c,message);if(general!=null)return general;
  BananaEngine.Result improvement=ImprovementFlow.handle(c,message);if(improvement!=null)return improvement;
  BananaEngine.Result training=NeuralTraining.handle(c,message);if(training!=null)return training;
  BananaEngine.Result journal=LearningJournal.handle(c,message);if(journal!=null)return journal;
  BananaEngine.Result self=SelfLearning.handle(c,message);if(self!=null)return self;
  BananaEngine.Result atlas=CodeAtlas.handle(c,message);if(atlas!=null)return atlas;
  BananaEngine.Result program=ProgramLab.handle(c,message);if(program!=null)return program;
  message=UnderstandingRuntime.rewrite(c,message);
  BananaEngine.Result natural=NaturalCoding.handle(c,message);if(natural!=null)return natural;
  BananaEngine.Result lab=MethodLab.handle(c,message);if(lab!=null)return lab;
  BananaEngine.Result turns=SceneTurns.handle(c,message);if(turns!=null)return turns;
  BananaEngine.Result experience=PlannerExperience.handle(c,message);if(experience!=null)return experience;
  BananaEngine.Result durable=DurableCode.handle(c,message);if(durable!=null)return durable;
  BananaEngine.Result replacement=ProjectRuntime.handle(c,message);if(replacement!=null)return replacement;
  BananaEngine.Result project=JavaProject.handle(c,message);if(project!=null)return project;
  BananaEngine.Result repair=AndroidRepair.handle(c,message);if(repair!=null)return repair;
  ModularHub.restore(c);BananaEngine.Result modular=ModularHub.handle(c,message);if(modular!=null)return modular;AdaptiveMemory.restore(c);BananaEngine.Result learned=AdaptiveMemory.handle(c,message);if(learned!=null)return learned;
  JavaMethodEditor.restore(c);BananaEngine.Result method=JavaMethodEditor.handle(c,message);if(method!=null)return method;
  JavaFunction.restore(c);BananaEngine.Result function=JavaFunction.handle(c,message);if(function!=null)return function;
  AppJavaWorkspace.restore(c);BananaEngine.Result app=AppJavaChat.handle(c,message);if(app!=null)return app;
  BananaEngine.Result easy=JavaChat.handle(c,message);if(easy!=null)return easy;
  BananaEngine.Result java=JavaLive.handle(c,message);if(java!=null)return java;message=JavaLive.rewrite(c,message);
  BananaEngine.Result module=RuntimeModules.handle(c,message);if(module!=null)return module;
  SharedPreferences p=prefs(c);String q=ChatLanguage.normalize(message),style=p.getString("style","normal");
  if(q.matches("responde breve|respuestas breves|modo breve|responde detallado|respuestas detalladas|modo detallado|modo normal")){String s=q.contains("breve")?"breve":q.contains("detallad")?"detallado":"normal";p.edit().putString("style",s).apply();return say(c,"Elegí el estilo "+s+" para las explicaciones locales. Los límites y las fuentes se siguen mostrando.","nucleo");}
  if(q.matches("que entendiste|como entendiste mi pedido|por que hiciste eso|por que respondiste eso|explica tu ultimo cambio"))return say(c,explain(c),"nucleo");
  if(q.equals("estado del nucleo"))return say(c,"Núcleo móvil 1 · Android, sin PC.\nMemoria de trabajo: "+(p.getString("lastMessage","").isEmpty()?"sin pedido registrado":p.getString("lastMessage",""))+"\nEstilo: "+style+"\nFrases enseñadas: "+aliases(c).length()+" / 32\nPlan pendiente: "+MobilePlan.stored(c).size()+" pasos.\n24 lecciones locales con selector neuronal propio. Chat3.4 sigue como generador experimental; este núcleo no equivale a una inteligencia general.","nucleo");
  if(q.matches("no era eso|no me entendiste|eso no responde mi pregunta|eso no responde|no respondiste mi pregunta")){p.edit().putBoolean("repair",true).apply();return say(c,"Entendí que mi respuesta no te sirvió. Tu último pedido fue: "+p.getString("lastMessage","sin pedido previo")+".\nDecime qué faltó o escribí ‘reformula mi pregunta: …’. Conservé la escena y no marqué la respuesta como correcta.","reparacion");}
  if(q.startsWith("reformula mi pregunta ")){String corrected=message.substring(message.indexOf(':')>=0?message.indexOf(':')+1:"reformula mi pregunta ".length()).trim();if(corrected.length()<3)return say(c,"Escribí la pregunta completa después de los dos puntos.","reparacion");message=corrected;q=ChatLanguage.normalize(message);p.edit().putBoolean("repair",false).apply();}
  String taught=teach(c,message);if(taught!=null)return say(c,taught,"aprendizaje_local");
  if(q.equals("mis frases")){StringBuilder b=new StringBuilder("Frases que vos enseñaste:");JSONArray a=aliases(c);for(int i=0;i<a.length();i++)b.append("\n").append(a.getJSONObject(i).getString("phrase")).append(" → ").append(a.getJSONObject(i).getString("command"));return say(c,b.toString(),"aprendizaje_local");}
  if(q.startsWith("olvida la frase ")){String target=q.substring("olvida la frase ".length());JSONArray a=aliases(c),next=new JSONArray();for(int i=0;i<a.length();i++)if(!a.getJSONObject(i).getString("phrase").equals(target))next.put(a.getJSONObject(i));if(!p.edit().putString("aliases",next.toString()).commit())throw new java.io.IOException("No pude borrar la frase");return say(c,next.length()<a.length()?"Borré esa equivalencia.":"Esa equivalencia no estaba guardada.","aprendizaje_local");}
  if(q.startsWith("anota esta correccion ")){String correction=message.substring(message.indexOf(':')>=0?message.indexOf(':')+1:"anota esta correccion ".length()).trim();if(correction.length()<3||correction.length()>400)return say(c,"La corrección admite de tres a cuatrocientos caracteres.","aprendizaje_local");JSONArray feedback=new JSONArray(p.getString("feedback","[]")),next=new JSONArray();for(int i=Math.max(0,feedback.length()-49);i<feedback.length();i++)next.put(feedback.getJSONObject(i));next.put(new JSONObject().put("question",p.getString("lastMessage","")).put("answer",p.getString("lastReply","")).put("correction",correction).put("source","user").put("saved",System.currentTimeMillis()));if(!p.edit().putString("feedback",next.toString()).commit())throw new java.io.IOException("No pude guardar la corrección.");return say(c,"Guardé tu corrección como aporte del usuario. No reemplaza una fuente comprobada ni cambia automáticamente los pesos.","aprendizaje_local");}
  if(q.equals("mis correcciones")){JSONArray a=new JSONArray(p.getString("feedback","[]"));StringBuilder b=new StringBuilder("Correcciones que vos aportaste:");for(int i=0;i<a.length();i++)b.append("\n").append(i+1).append(". ").append(a.getJSONObject(i).optString("correction"));return say(c,b.toString(),"aprendizaje_local");}
  if(q.equals("borra mis correcciones")){p.edit().remove("feedback").apply();return say(c,"Borré el registro de correcciones del núcleo.","aprendizaje_local");}
  if(q.equals("descarta el plan")){p.edit().remove("plan").remove("planSnapshot").remove("failedStep").apply();return say(c,"Descarté el plan del núcleo. La escena se conserva.","plan");}
  if(q.equals("ver mi plan")||q.equals("mostrame mi plan")){List<String> rows=MobilePlan.stored(c);return say(c,rows.isEmpty()?"No hay un plan pendiente del núcleo.":MobilePlan.describe(rows)+"\nAplicalo con ‘aplica el plan’.","plan");}
  Matcher edit=Pattern.compile("(?isu)^(?:corrige|corregi|corregí|cambia) paso ([0-9]{1,2})\\s*:\\s*(.+)$").matcher(message.trim());if(edit.matches()){List<String> rows=MobilePlan.stored(c);int at=Integer.parseInt(edit.group(1))-1;if(at<0||at>=rows.size())return say(c,"Ese paso no existe en el plan pendiente.","plan");if(!p.getString("planSnapshot","").equals(MobilePlan.snapshot(c)))return say(c,"El proyecto cambió; prepará el plan otra vez antes de corregirlo.","plan");rows.set(at,edit.group(2).trim());MobilePlan.save(c,rows,p.getString("planSnapshot",""));return say(c,MobilePlan.describe(rows)+"\nNo lo apliqué todavía.","plan");}
  String command=alias(c,message);boolean planRequested=q.startsWith("planea ")||q.startsWith("prepara un plan ");if(planRequested)command=message.substring(message.indexOf(':')>=0?message.indexOf(':')+1:q.startsWith("planea ")?7:"prepara un plan ".length()).trim();
  List<String> steps=MobilePlan.split(command);if(planRequested){MobilePlan.save(c,steps,MobilePlan.snapshot(c));return say(c,MobilePlan.describe(steps)+"\nPodés corregir un paso o decir ‘aplica el plan’.","plan");}
  SceneDraft before=scene(c);BananaEngine.Result out;
  if(q.equals("aplica el plan")){steps=MobilePlan.stored(c);if(steps.isEmpty())return say(c,"No hay un plan pendiente.","plan");if(!p.getString("planSnapshot","").equals(MobilePlan.snapshot(c)))return say(c,"El proyecto cambió desde ese plan. Preparalo otra vez para conservar tus cambios.","plan");out=MobilePlan.apply(c,planner==null?OwnBrain.load(c):planner,steps);command=MobilePlan.describe(steps);}
  else if(steps.size()>1&&(!command.contains(";")||q.startsWith("primero")||command.contains("\n"))&&CreationRequest.normalize(steps.get(0)).matches("(?s)^(?:crea|creame|agrega|dibuja|haceme|pone|cambia|continua|hace|voz de).*")){out=MobilePlan.apply(c,planner==null?OwnBrain.load(c):planner,steps);command=MobilePlan.describe(steps);}
  else{command=rewrite(command);if(ChatLanguage.normalize(command).replaceAll("[?!.]+$","").trim().matches(ResearchConversation.NEWS)){out=say(c,ResearchStore.newsText(c),"herramienta");record(c,message,command,out,before);return out;}String saved=AdaptiveMemory.reply(c,command);if(saved!=null){out=say(c,saved,"aprendizaje_local");record(c,message,command,out,before);return out;}String remembered=KnowledgeNotebook.reply(c,command);if(remembered!=null&&KnowledgeNotebook.weak){String better=elsewhere(c,command,topic);if(better!=null){if(searched)better+="\n\n— Lo que ya tenía guardado —\n"+remembered;out=say(c,better,"herramienta");record(c,message,command,out,before);return out;}if(searched)remembered+="\n\n(También busqué en internet y no conseguí nada mejor: puede faltar conexión.)";}if(remembered!=null){out=say(c,remembered,"conocimiento_local");record(c,message,command,out,before);return out;}String lesson="";boolean localFollow=q.matches("dame un ejemplo|otro ejemplo|explicalo paso a paso|paso a paso|explicalo mas facil|por que|y por que");try{lesson=localFollow?p.getString("lastLesson",""):MobileKnowledge.select(c,command);}catch(Exception unavailable){lesson="";}if(!lesson.isEmpty()){out=say(c,MobileKnowledge.answer(c,lesson,command,style),"conocimiento_local");p.edit().putString("lastLesson",lesson).apply();}else{p.edit().remove("lastLesson").apply();out=BananaEngine.raw(c,command,history,topic,transformer,planner);}}
  record(c,message,command,out,before);return out;
 }
}
