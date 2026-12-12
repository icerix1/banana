package com.bananalab.lite;

import android.app.ActivityManager;
import android.content.*;
import android.util.Base64;
import java.io.*;
import java.lang.reflect.InvocationTargetException;
import java.nio.ByteBuffer;
import java.util.*;
import java.util.regex.*;
import org.json.*;

/** Temporary read-only assets are shared with neither the chat history nor the network. */
final class OfflineSkills {
 private static final int LIMIT=512;
 private static SharedPreferences memory(Context c){return c.getSharedPreferences("banana-e5-local",0);}
 static boolean enabled(Context c){return FullExtras.INCLUDED&&memory(c).getBoolean("active",false);}
 static void automatic(Context c,boolean active){memory(c).edit().putBoolean("active",active).apply();}
 static void forget(Context c){memory(c).edit().clear().apply();}
 static int count(Context c){try{return rows(c).length();}catch(Exception error){return 0;}}
 private static JSONArray rows(Context c)throws Exception{return new JSONArray(memory(c).getString("records","[]"));}
 static boolean available(Context c,String id){return FullExtras.INCLUDED&&EmbeddedModels.has(c,FullExtras.get(id));}
 private interface Use<T>{T run(byte[][] paths)throws Exception;}

 private static <T> T use(Context c,Use<T> fn,String... ids)throws Exception{
  synchronized(OfflineModels.class){
   File dir=OfflineModels.folder(c);
   long needed=0;
   for(String id:ids){
    if(!available(c,id))throw new IOException("Falta "+FullExtras.get(id).name+". Instalá el paquete completo.");
    needed+=FullExtras.get(id).bytes;
   }
   ActivityManager.MemoryInfo mem=new ActivityManager.MemoryInfo();
   ((ActivityManager)c.getSystemService(Context.ACTIVITY_SERVICE)).getMemoryInfo(mem);
   if(mem.lowMemory||mem.availMem<needed+500000000L)throw new IOException("Falta RAM libre. Cerrá otras aplicaciones.");
   for(OfflineModels.Pack asset:FullExtras.FILES)new File(dir,asset.id+".work").delete();
   if(dir.getUsableSpace()<needed+100000000L)throw new IOException("Falta espacio temporal para el modelo.");
   List<File> files=new ArrayList<>();
   try{
    byte[][] paths=new byte[ids.length][];
    for(int i=0;i<ids.length;i++){
     OfflineModels.Pack p=FullExtras.get(ids[i]);
     File f=new File(dir,p.id+".work");files.add(f);
     try(FileOutputStream out=new FileOutputStream(f)){EmbeddedModels.restore(c,p,out);}
     paths[i]=LocalEngines.bytes(f.getAbsolutePath());
    }
    if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
    return fn.run(paths);
   }catch(LinkageError e){throw new IOException("No se pudo cargar el motor local para "+ids[0]+".",e);}
   finally{for(File f:files)f.delete();}
  }
 }
 static String listen(Context c,float[] pcm,boolean spanish)throws Exception{
  float peak=0;for(float x:pcm)peak=Math.max(peak,Math.abs(x));
  if(pcm.length<8000||peak<.003f)throw new IOException("El audio es muy corto o no se escucha.");
  return use(c,paths->{
   System.loadLibrary("bananaspeech");
   return LocalEngines.decoded(LocalEngines.speech(paths[0],pcm,spanish));
  },"whisper");
 }
 static String see(Context c,byte[] rgb,int width,int height,String question)throws Exception{
  return use(c,paths->{
   if(!OfflineModels.available())throw new IOException("Motor de imágenes no disponible.");
   String q=question.isEmpty()?"Describe esta imagen brevemente en español.":LocalEngines.clean(question);
   return LocalEngines.decoded(LocalEngines.infer(paths[0],paths[1],LocalEngines.bytes(q),rgb,width,height));
  },"vision","projector");
 }
 private static float[][] vectors(Context c,String... texts)throws Exception{
  return use(c,paths->{
   try(InputStream in=c.getAssets().open("e5.vocab")){
    return (float[][])Class.forName("com.bananalab.lite.E5Runtime").getMethod("encode",String.class,InputStream.class,String[].class)
     .invoke(null,new String(paths[0],"UTF-8"),in,texts);
   }catch(InvocationTargetException error){
    if(error.getCause() instanceof InterruptedIOException)throw new InterruptedIOException();
    throw new IOException("E5 no pudo procesar el texto.",error.getCause());
   }
  },"e5");
 }
 private static String summary(String s){return s.trim().substring(0,Math.min(600,s.trim().length()));}
 private static String encode(float[] vector){
  ByteBuffer b=ByteBuffer.allocate(vector.length*4);
  for(float x:vector)b.putFloat(x);
  return Base64.encodeToString(b.array(),Base64.NO_WRAP);
 }
 private static double score(String encoded,float[] v){
  ByteBuffer b=ByteBuffer.wrap(Base64.decode(encoded,Base64.DEFAULT));
  if(b.remaining()!=v.length*4)return -1;
  double score=0;
  for(float x:v)score+=b.getFloat()*x;
  return score;
 }
 private static void append(Context c,JSONArray data,String text,float[] vector,boolean byHand)throws Exception{
  if(!byHand&&!enabled(c))return;
  JSONObject record=new JSONObject().put("text",text).put("v",encode(vector)).put("manual",byHand);
  for(int i=0;i<data.length();i++)if(text.equals(data.getJSONObject(i).getString("text"))){
   if(!byHand)return;
   data.remove(i);break;
  }
  if(data.length()>=LIMIT){
   int drop=-1;
   for(int i=0;i<data.length();i++)if(!data.getJSONObject(i).optBoolean("manual")){drop=i;break;}
   if(drop<0)throw new IOException("La memoria está llena. Borrá algún recuerdo.");
   data.remove(drop);
  }
  data.put(record);
  if(!memory(c).edit().putString("records",data.toString()).commit())throw new IOException("No se guardó el recuerdo.");
 }
 static String save(Context c,String q)throws Exception{
  String text=summary(q);
  if(text.isEmpty()||q.trim().length()>600)throw new IOException("Escribí entre 1 y 600 caracteres para guardar.");
  append(c,rows(c),text,vectors(c,"passage: "+text)[0],true);
  return "Recuerdo guardado en este dispositivo.";
 }
 static String search(Context c,String message,boolean auto)throws Exception{
  String q=summary(message);
  JSONArray data=rows(c);
  if(data.length()==0&&!auto)return "Todavía no guardaste recuerdos.";
  boolean keep=auto&&q.length()>=12&&!q.endsWith("?")&&!q.startsWith("¿");
  if(!keep&&data.length()==0)return "";
  float[][] v=keep?vectors(c,"query: "+q,"passage: "+q):vectors(c,"query: "+q);
  double[] scores={-1,-1,-1};String[] best=new String[3];
  for(int i=data.length()-1;i>=0;i--){
   JSONObject row=data.getJSONObject(i);
   String text=row.getString("text");
   if(auto&&text.equals(q))continue;
   double sim=score(row.getString("v"),v[0]);
   for(int j=0;j<3;j++)if(sim>scores[j]){
    for(int k=2;k>j;k--){scores[k]=scores[k-1];best[k]=best[k-1];}
    best[j]=text;scores[j]=sim;break;
   }
  }
  if(keep)append(c,data,q,v[1],false);
  StringBuilder b=new StringBuilder();
  for(int i=0;i<(auto?2:3);i++){
   if(best[i]==null||auto&&scores[i]<.80)break;
   if(b.length()>0)b.append('\n');
   b.append("• ").append(best[i]);
  }
  return b.toString();
 }
 static void clearChat(Context c){
  try{
   JSONArray current=rows(c),saved=new JSONArray();
   for(int i=0;i<current.length();i++)if(current.getJSONObject(i).optBoolean("manual"))saved.put(current.get(i));
   memory(c).edit().putString("records",saved.toString()).apply();
  }catch(Exception ignored){forget(c);}
 }
 static String list(Context c){
  StringBuilder s=new StringBuilder("Disponibles en este dispositivo");
  int n=0;
  for(OfflineModels.Pack p:OfflineModels.PACKS)if(OfflineModels.installed(c,p)){s.append("\n• ").append(p.name);n++;}
  for(OfflineModels.Pack p:FullExtras.FILES)if(!p.id.equals("projector")&&available(c,p.id)&&(!p.id.equals("vision")||available(c,"projector"))){
   s.append("\n• ").append(p.name);n++;
  }
  return n+" modelos\n"+s;
 }
 static String call(Context c,String q)throws Exception{
  String choice=use(c,paths->{
   if(!OfflineModels.available())throw new IOException("Falta el motor de herramientas.");
   return LocalEngines.tool(LocalEngines.decoded(LocalEngines.infer(paths[0],null,
       LocalEngines.bytes(LocalEngines.format(q)),null,0,0)));
  },"function");
  // The model never supplies arguments or executable text. Use only the actual request.
  if(choice.equals("models"))return list(c);
  if(choice.equals("recall"))return search(c,q,false);
  if(choice.equals("calculate")){
   String value=LocalMath.reply(q);
   if(value==null){
    Matcher m=Pattern.compile("[0-9(][0-9 .,()+*/%×÷^\\-]*[0-9)%]").matcher(q);
    if(m.find())value=LocalMath.reply(m.group());
   }
   if(value!=null)return value;
   return "Escribí la cuenta completa, por ejemplo 135 * 42.";
  }
  return "No pude elegir una herramienta. Probá «Listá los modelos instalados» o «Calculá 135 por 42».";
 }
}
