package com.bananalab.lite;
import android.content.Context;
import org.json.*;import java.io.*;import java.net.*;import java.util.*;
/** Published libraries an example read from a page may need to run. A fixed list: each one is a known file of Maven Central with the SHA-256 it must have,
 *  so nothing is looked up by name and nothing else is ever downloaded. They are only used to compile and run examples in the isolated process; they never
 *  become part of Banana. */
final class ExampleLibs{
 /** Fixed; a check may point it elsewhere to prove nothing is taken from a place that is not the published one. */
 static String BASE="https://repo1.maven.org/maven2/";static final int MAX=3200000;
 /** id, name for people, package it provides, path in Maven Central, SHA-256, ids it needs in turn. */
 static final String[][] TABLE={
  {"gson","Gson","com.google.gson","com/google/code/gson/gson/2.10.1/gson-2.10.1.jar","4241c14a7727c34feea6507ec801318a3d4a90f070e4525681079fb94ee4c593",""},
  {"lang3","Apache Commons Lang","org.apache.commons.lang3","org/apache/commons/commons-lang3/3.12.0/commons-lang3-3.12.0.jar","d919d904486c037f8d193412da0c92e22a9fa24230b9d67a57855c5c31c7e94e",""},
  {"collections4","Apache Commons Collections","org.apache.commons.collections4","org/apache/commons/commons-collections4/4.4/commons-collections4-4.4.jar","1df8b9430b5c8ed143d7815e403e33ef5371b2400aadbe9bda0883762e0846d1",""},
  {"math3","Apache Commons Math","org.apache.commons.math3","org/apache/commons/commons-math3/3.6.1/commons-math3-3.6.1.jar","1e56d7b058d28b65abd256b8458e3885b674c1d588fa43cd7d1cbb9c7ef2b308",""},
  {"text","Apache Commons Text","org.apache.commons.text","org/apache/commons/commons-text/1.10.0/commons-text-1.10.0.jar","770cd903fa7b604d1f7ef7ba17f84108667294b2b478be8ed1af3bffb4ae0018","lang3"},
  {"codec","Apache Commons Codec","org.apache.commons.codec","commons-codec/commons-codec/1.15/commons-codec-1.15.jar","b3e9f6d63a790109bf0d056611fbed1cf69055826defeb9894a71369d246ed63",""},
  {"io","Apache Commons IO","org.apache.commons.io","commons-io/commons-io/2.11.0/commons-io-2.11.0.jar","961b2f6d87dbacc5d54abf45ab7a6e2495f89b75598962d8c723cea9bc210908",""},
  {"guava","Guava","com.google.common","com/google/guava/guava/32.1.3-android/guava-32.1.3-android.jar","20e6ac8902ddf49e7806cc70f3054c8d91accb5eefdc10f3207e80e0a336b263","failureaccess"},
  {"failureaccess","Guava (parte interna)","com.google.common.util.concurrent.internal","com/google/guava/failureaccess/1.0.1/failureaccess-1.0.1.jar","a171ee4c734dd2da837e4b16be9df4661afab72a41adaf31eb84dfdaf936ca26",""},
  {"jackson","Jackson","com.fasterxml.jackson.databind","com/fasterxml/jackson/core/jackson-databind/2.13.5/jackson-databind-2.13.5.jar","5fedb24b2356491815d18267f65da9a21dd67413345ad7795f221afa25c78984","jacksoncore,jacksonannotations"},
  {"jacksoncore","Jackson (núcleo)","com.fasterxml.jackson.core","com/fasterxml/jackson/core/jackson-core/2.13.5/jackson-core-2.13.5.jar","48f36a025311d0464ad8dda4512a20c79e279a9550f63f3179d731d94482474b",""},
  {"jacksonannotations","Jackson (anotaciones)","com.fasterxml.jackson.annotation","com/fasterxml/jackson/core/jackson-annotations/2.13.5/jackson-annotations-2.13.5.jar","80aea8ed7232db5040ced4b3f982f29da95bb3d802343dbf6fd82ccd98c21c4f",""}};
 /** Packages that are already there: Java's own, Android's and what Android brings. */
 static boolean builtin(String name){return name.startsWith("java.")||name.startsWith("javax.")||name.startsWith("android.")||name.startsWith("org.json")||name.startsWith("org.w3c.")||name.startsWith("org.xml.")||name.startsWith("org.xmlpull.")||name.startsWith("dalvik.")||name.startsWith("com.bananalab.");}
 static String[] row(String id){for(String[] r:TABLE)if(r[0].equals(id))return r;return null;}
 static String clean(String imported){String n=imported.startsWith("static ")?imported.substring(7):imported;return n.endsWith(".*")?n.substring(0,n.length()-2):n;}
 /** The library of the list that provides an imported name, or null. The longest package wins. */
 static String[] provider(String imported){String n=clean(imported);String[] best=null;for(String[] r:TABLE)if((n.equals(r[2])||n.startsWith(r[2]+"."))&&(best==null||r[2].length()>best[2].length()))best=r;return best;}
 static void add(String[] row,List<String[]> out){if(out.contains(row))return;out.add(row);if(!row[5].isEmpty())for(String id:row[5].split(","))add(row(id),out);}
 /** Every library of the list the imports of an example ask for, with the ones they need in turn. */
 static List<String[]> needed(JSONArray imports)throws Exception{List<String[]> out=new ArrayList<>();for(int i=0;i<imports.length();i++){String[] r=provider(imports.getString(i));if(r!=null)add(r,out);}return out;}
 /** Imported names that are neither built in nor in the list: libraries Banana cannot get. */
 static List<String> unknown(JSONArray imports)throws Exception{List<String> out=new ArrayList<>();for(int i=0;i<imports.length();i++){String n=clean(imports.getString(i));if(!builtin(n)&&provider(n)==null&&!out.contains(n))out.add(n);}return out;}
 static String coordinates(String[] row){String[] p=row[3].split("/");int n=p.length;StringBuilder group=new StringBuilder();for(int i=0;i<n-3;i++)group.append(i>0?".":"").append(p[i]);return group+":"+p[n-3]+":"+p[n-2];}
 static String names(List<String[]> rows){StringBuilder out=new StringBuilder();for(String[] r:rows)if(!r[1].contains("(")){out.append(out.length()==0?"":", ").append(r[1]).append(" (").append(coordinates(r)).append(")");}return out.toString();}
 static File folder(Context c){return c.getDir("example-libs",0);}
 static File file(File folder,String[] row){return new File(folder,row[0]+"-"+row[4].substring(0,16)+".jar");}
 static boolean have(File folder,String[] row){return file(folder,row).isFile();}
 /** Brings one library of the list, checks it is exactly the published file and keeps it read-only. */
 static File ensure(File folder,String[] row)throws Exception{File f=file(folder,row);if(f.isFile()){if(ProjectRuntime.digest(f).equals(row[4]))return f;if(!f.delete())throw new IOException("La biblioteca guardada "+row[1]+" cambió y no pude quitarla.");}File part=new File(folder,row[0]+".part");HttpURLConnection h=(HttpURLConnection)new URL(BASE+row[3]).openConnection();try{h.setConnectTimeout(10000);h.setReadTimeout(20000);h.setInstanceFollowRedirects(false);h.setRequestProperty("User-Agent",PageReader.AGENT);if(h.getResponseCode()!=200)throw new IOException("Maven Central respondió "+h.getResponseCode()+" al pedir "+row[1]+".");try(InputStream in=h.getInputStream();OutputStream out=new FileOutputStream(part)){byte[] b=new byte[16384];int n,total=0;while((n=in.read(b))!=-1){total+=n;if(total>MAX)throw new IOException("La biblioteca "+row[1]+" es más grande de lo esperado.");out.write(b,0,n);}}
   if(!ProjectRuntime.digest(part).equals(row[4]))throw new IOException("Lo que bajé como "+row[1]+" no es el archivo publicado que esperaba; lo descarté.");if(!part.renameTo(f))throw new IOException("No pude guardar la biblioteca "+row[1]+".");f.setReadOnly();return f;}finally{h.disconnect();if(part.exists())part.delete();}}
 static List<File> ensure(Context c,List<String[]> rows)throws Exception{List<File> out=new ArrayList<>();for(String[] r:rows){if(!have(folder(c),r))JavaChat.phase("Bajando la biblioteca "+r[1]+" de Maven Central…");out.add(ensure(folder(c),r));}return out;}
 static String list(Context c){File kept=null;try{kept=c==null?null:folder(c);}catch(Throwable e){}StringBuilder out=new StringBuilder("Bibliotecas que puedo bajar para ejecutar ejemplos que las usen (solo estas, de Maven Central, verificando que cada archivo sea exactamente el publicado):\n");for(String[] r:TABLE)if(!r[1].contains("("))out.append("\n· ").append(r[1]).append(" — ").append(r[2]).append(" — ").append(coordinates(r)).append(kept!=null&&have(kept,r)?"   [ya bajada]":"");return out.append("\n\nLas bajo recién cuando un ejemplo las necesita. Se usan solo para compilar y ejecutar ese ejemplo en el proceso aislado: no pasan a formar parte de Banana. Algunas partes que dependen de archivos internos de la biblioteca pueden no funcionar.\n\n").append(Libs.status()).toString();}
 static boolean asks(String raw){return ChatLanguage.normalize(NaturalCoding.polite(raw)).matches("(?:que |cuales )?bibliotecas(?: externas)?(?: tenes| usas| podes (?:bajar|usar)| conoces| sabes usar)?|(?:mostrame |ver |lista de )(?:las |tus )?bibliotecas(?: externas)?");}
}
