package com.bananalab.lite;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.regex.*;

/** Only these three read-only functions may be selected by FunctionGemma. */
final class LocalEngines {
 static native byte[] speech(byte[] path,float[] samples,boolean spanish);
 static native byte[] infer(byte[] path,byte[] projection,byte[] question,byte[] pixels,int width,int height);
 static byte[] bytes(String s){return s.getBytes(StandardCharsets.UTF_8);}
 static String decoded(byte[] out)throws IOException{
  if(out==null)throw new IOException("El motor local no pudo procesar la entrada.");
  String answer=new String(out,StandardCharsets.UTF_8).replace("<end_of_utterance>","").trim();
  if(answer.isEmpty())throw new IOException("No obtuve una respuesta clara. Probá de nuevo.");
  return answer;
 }
 private static String declaration(String name,String about){
  return "<start_function_declaration>declaration:"+name+
   "{description:<escape>"+about+"<escape>,parameters:{properties:{},type:<escape>OBJECT<escape>}}<end_function_declaration>";
 }
 static String clean(String s){
  return s.substring(0,Math.min(640,s.length())).replace('<',' ').replace('>',' ').trim();
 }
 static String format(String query){
  return "<start_of_turn>developer\nYou are a model that can do function calling with the following functions"+
    declaration("calculate","Compute arithmetic, sums, products or percentages in the user's question. Calcular una cuenta.")+
    declaration("recall","Search saved memories about the user and their past conversations. Buscar recuerdos y proyectos.")+
    declaration("models","List installed offline AI models. Mostrar las IA instaladas.")+
    "<end_of_turn>\n<start_of_turn>user\n"+clean(query)+"<end_of_turn>\n<start_of_turn>model\n";
 }
 private static final Pattern CALL=Pattern.compile(
   "(?:<start_function_call>\\s*)?call:(calculate|recall|models)\\s*\\{\\s*(?:type:<escape>OBJECT<escape>\\s*)?\\}\\s*(?:<end_function_call>)?\\s*(?:<end_of_turn>)?");
 static String tool(String answer){
  Matcher m=CALL.matcher(answer.trim());
  return m.matches()?m.group(1):"";
 }
}
