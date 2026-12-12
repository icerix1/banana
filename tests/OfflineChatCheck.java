package com.bananalab.lite;

import java.io.IOException;
import java.io.InterruptedIOException;
import java.util.*;

public final class OfflineChatCheck {
 static final String[] IDS={"deepseek","mistral","llama","qwen","coder","gemma","math","smol"};
 static final List<String[]> HISTORY=Collections.singletonList(new String[]{"mensaje previo","respuesta previa"});
 static int checks;
 static void check(boolean ok){if(!ok)throw new AssertionError("check "+(checks+1));checks++;}
 static Map<String,String> models(int count){
  Map<String,String> names=new LinkedHashMap<>();
  for(int i=0;i<count;i++)names.put(IDS[i],IDS[i]);
  return names;
 }
 public static void main(String[] args)throws Exception{
  String[][] cases={{"Arreglá este CÓDIGO en JavaScript","coder"},{"porcentaje de 120","math"},
   {"3×4","math"},{"Etiquetá este texto","gemma"},{"¿Qué sentimiento expresa?","gemma"},
   {"Rewrite this sentence","smol"},{"Hola","qwen"},{"un programa de televisión","qwen"},
   {"Resolver la ecuación en Python","coder"},{"mensaje en C++","coder"},
   {"Redactame una carta","mistral"},{"Charlemos de deportes","llama"},
   {"Resolvé este acertijo de lógica","deepseek"},{"Escribí un código en Python","coder"},
   {"Resolvé paso a paso una ecuación","math"},{"Contame algo","llama"}};
  for(String[] pair:cases)check(OfflineChat.preferred(pair[0]).equals(pair[1]));
  List<String> called=new ArrayList<>();
  OfflineChat.Engine model=(id,prompt,tokens)->{
   check(prompt.contains("mensaje previo")&&prompt.contains("respuesta previa"));
   called.add(id);
   return "texto de "+id;
  };
  for(String[] pair:cases){
   called.clear();
   OfflineChat.answer(models(8),"auto",pair[0],HISTORY,model);
   check(called.equals(Collections.singletonList(pair[1])));
  }
  for(String id:IDS){
   called.clear();
   String result=OfflineChat.answer(models(8),id,"Hola",HISTORY,model);
   check(called.equals(Collections.singletonList(id))&&result.endsWith("texto de "+id));
  }
  called.clear();
  OfflineChat.answer(models(4),"auto","revisá mi código",HISTORY,model);
  check(called.equals(Collections.singletonList("deepseek")));
  called.clear();
  String review=OfflineChat.answer(models(8),"review","Revisá mi código",HISTORY,model);
  check(called.equals(Arrays.asList("coder","deepseek","qwen"))&&review.contains("revisión de qwen"));
  called.clear();
  String council=OfflineChat.answer(models(8),"council","Hola",HISTORY,model);
  check(council.contains("8/8")&&called.size()==9&&new HashSet<>(called.subList(0,8)).size()==8);
  String degraded=OfflineChat.answer(models(8),"council","Hola",HISTORY,(id,prompt,tokens)->{
   if(id.equals("math")||tokens==384)throw new IOException("memoria");
   return "respuesta";
  });
  check(degraded.contains("7/8")&&degraded.contains("revisión no disponible"));
  check(OfflineChat.answer(models(1),"review","Hola",HISTORY,model).contains("sin revisión"));
  check(OfflineChat.answer(models(8),"auto","Python",HISTORY,(id,p,t)->{
   if(id.equals("coder"))throw new IOException("sin RAM");
   return id;
  }).endsWith("deepseek"));
  try{
   OfflineChat.answer(models(8),"auto","Hola",HISTORY,(id,p,t)->{throw new InterruptedIOException();});
   throw new AssertionError("lost cancellation");
  }catch(InterruptedIOException expected){checks++;}
  try{
   OfflineChat.answer(models(0),"auto","Hola",HISTORY,model);
   throw new AssertionError("accepted empty catalog");
  }catch(IOException expected){checks++;}
  System.out.println("OfflineChat: "+checks+" checks passed");
 }
}
