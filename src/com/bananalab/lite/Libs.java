package com.bananalab.lite;
import android.content.Context;
import org.json.*;import java.io.*;import java.util.*;
/** Published libraries Banana carries beside its own code, each loaded only when first used: JavaParser (reads the structure of Java text), the Snowball
 *  Spanish stemmer (the root of a word, by written rules) and D8 (Android's own converter of compiled Java). None is a model. When one cannot be
 *  loaded, every caller keeps the way it had before, so nothing depends on them to work. */
final class Libs{
 /** Set when the app starts; host checks leave it empty and find the libraries in their own class path. */
 static Context app;
 static Class<?> parser,words;static ClassLoader converter;static boolean parserTried,wordsTried,converterTried;static String parserError="",wordsError="",converterError="";
 static Class<?> page;static boolean pageTried;static String pageError="";
 static final Map<String,String> STEMS=new HashMap<>();static final LinkedHashMap<String,JSONObject> SHAPES=new LinkedHashMap<String,JSONObject>(32,.75f,true){protected boolean removeEldestEntry(Map.Entry<String,JSONObject> e){return size()>24;}};
 static File tool(Context c,String name,int limit)throws Exception{JSONObject info=new JSONObject(AppJavaChat.asset(c,"java-tools/"+name+"-provenance.json",4000));String sha=info.getString("sha256");if(!sha.matches("[a-f0-9]{64}"))throw new IOException("Identidad de biblioteca inválida.");File f=new File(OnDeviceJava.home(c),name+"-"+sha.substring(0,16)+".jar");if(!f.exists())try(InputStream in=Packed.open(c,"java-tools/"+name+".jar")){OnDeviceJava.immutable(f,OnDeviceJava.bytes(in,limit));}if(!ProjectRuntime.digest(f).equals(sha))throw new IOException("La biblioteca "+name+" cambió.");return f;}
 static ClassLoader loader(Context c,String name,int api,int limit)throws Exception{if(c==null)throw new IOException("la app todavía no arrancó");if(android.os.Build.VERSION.SDK_INT<api)throw new IOException("necesita Android "+(api>=26?"8":api>=24?"7":"6")+" o posterior");File opt=new File(OnDeviceJava.home(c),"libs-opt");opt.mkdirs();return new dalvik.system.DexClassLoader(tool(c,name,limit).getAbsolutePath(),opt.getAbsolutePath(),null,c.getClassLoader());}
 static Class<?> load(String name,String type,int api)throws Exception{try{return Class.forName(type);}catch(ClassNotFoundException e){}catch(LinkageError e){}return loader(app,name,api,4000000).loadClass(type);}
 static synchronized Class<?> parser(){if(!parserTried){parserTried=true;try{parser=load("javaparser","com.bananalab.tools.LibBridge",24);}catch(Throwable e){parserError=String.valueOf(e.getMessage());}}return parser;}
 static synchronized Class<?> words(){if(!wordsTried){wordsTried=true;try{words=load("words","com.bananalab.tools.LibWords",23);}catch(Throwable e){wordsError=String.valueOf(e.getMessage());}}return words;}
 /** The loader of D8, or null. Only from Android 8, which is also what running learned code needs. */
 static synchronized ClassLoader converter(){if(!converterTried){converterTried=true;try{try{converter=Class.forName("com.android.tools.r8.D8").getClassLoader();}catch(ClassNotFoundException e){converter=loader(app,"d8",26,9000000);}}catch(Throwable e){converterError=String.valueOf(e.getMessage());}}return converter;}
 static JSONObject call(String method,String text){Class<?> p=parser();if(p==null)return null;try{return new JSONObject((String)p.getMethod(method,String.class).invoke(null,text));}catch(Throwable e){return null;}}
 /** What a block of Java is made of (see LibBridge.shape), or null when the reader is not available. «ok» false means it is not valid Java, with line and message. */
 static JSONObject shape(String code){synchronized(SHAPES){JSONObject known=SHAPES.get(code);if(known!=null)return known;}JSONObject out=call("shape",code);if(out!=null)synchronized(SHAPES){SHAPES.put(code,out);}return out;}
 /** A whole file rewritten with what Java 8 has (see LibBridge.lower), or null. */
 static JSONObject lower(String source){return call("lower",source);}
 /** The root of a normalized Spanish word by Snowball's rules, or the word itself when the stemmer is not available. */
 static String stem(String word){if(word.length()<4)return word;synchronized(STEMS){String known=STEMS.get(word);if(known!=null)return known;}Class<?> w=words();if(w==null)return word;String out;try{out=(String)w.getMethod("stems",String.class).invoke(null,word);}catch(Throwable e){return word;}if(out==null||out.isEmpty())out=word;synchronized(STEMS){if(STEMS.size()>20000)STEMS.clear();STEMS.put(word,out);}return out;}
 /** jsoup behind the own bridge LibPage, or null. From Android 7. */
 static synchronized Class<?> pageReader(){if(!pageTried){pageTried=true;try{page=load("page","com.bananalab.tools.LibPage",24);}catch(Throwable e){pageError=String.valueOf(e.getMessage());}}return page;}
 static boolean pages(){return pageReader()!=null;}
 static Class<?> xz;static boolean xzTried;static String xzError="";
 /** XZ for Java (the reader that can start at any place of a compressed file), or null. */
 static synchronized Class<?> xz(){if(!xzTried){xzTried=true;try{xz=load("xz","org.tukaani.xz.SeekableXZInputStream",23);}catch(Throwable e){xzError=String.valueOf(e.getMessage());}}return xz;}
 static Class<?> math;static boolean mathTried;static String mathError="";
 /** Rhino behind the own bridge LibMath (it runs the algebra program Algebrite), or null. */
 static synchronized Class<?> math(){if(!mathTried){mathTried=true;try{math=load("math","com.bananalab.tools.LibMath",23);}catch(Throwable e){mathError=String.valueOf(e.getMessage());}}return math;}
 static Class<?> stats,graph;static boolean statsTried,graphTried;static String statsError="",graphError="";
 /** Hipparchus behind the own bridge LibStats, or null. From Android 7. */
 static synchronized Class<?> stats(){if(!statsTried){statsTried=true;try{stats=load("stats","com.bananalab.tools.LibStats",24);}catch(Throwable e){statsError=String.valueOf(e.getMessage());}}return stats;}
 /** JGraphT behind the own bridge LibGraph, or null. From Android 7. */
 static synchronized Class<?> graph(){if(!graphTried){graphTried=true;try{graph=load("graph","com.bananalab.tools.LibGraph",24);}catch(Throwable e){graphError=String.valueOf(e.getMessage());}}return graph;}
 static Class<?> rules,solve;static boolean rulesTried,solveTried;static String rulesError="",solveError="";
 /** tuProlog behind the own bridge LibRules, or null. From Android 7. */
 static synchronized Class<?> rules(){if(!rulesTried){rulesTried=true;try{rules=load("rules","com.bananalab.tools.LibRules",24);}catch(Throwable e){rulesError=String.valueOf(e.getMessage());}}return rules;}
 /** Choco Solver behind the own bridge LibSolve, or null. From Android 7. */
 static synchronized Class<?> solve(){if(!solveTried){solveTried=true;try{solve=load("solve","com.bananalab.tools.LibSolve",24);}catch(Throwable e){solveError=String.valueOf(e.getMessage());}}return solve;}
 static Class<?> compiler16;static boolean compiler16Tried;static String compiler16Error="";
 /** The newer Eclipse compiler (Java 16) behind the own bridge LibCompiler, or null. From Android 8, like D8, which its result needs. */
 static synchronized Class<?> modernCompiler(){if(!compiler16Tried){compiler16Tried=true;try{compiler16=load("compiler16","com.bananalab.tools.LibCompiler",26);}catch(Throwable e){compiler16Error=String.valueOf(e.getMessage());}}return compiler16;}
 static boolean compile16(String[] args,String boot,java.io.PrintWriter log)throws Exception{Class<?> k=modernCompiler();if(k==null)return false;try{boolean ok=(Boolean)k.getMethod("compile",String[].class,String.class,java.io.PrintWriter.class,java.io.PrintWriter.class).invoke(null,args,boot,log,log);log.flush();return ok;}catch(java.lang.reflect.InvocationTargetException e){log.println("Compilador nuevo: "+e.getCause());log.flush();return false;}}
 /** Title, text, links and code blocks of an HTML page (see LibPage.page), or null when the reader is not available. */
 static JSONObject page(String html,String url){Class<?> p=pageReader();if(p==null)return null;try{return new JSONObject((String)p.getMethod("page",String.class,String.class).invoke(null,html,url));}catch(Throwable e){return null;}}
 static boolean stems(){return words()!=null;}
 /** True when two normalized words are forms of the same one: «invierte» and «invertir», «canciones» and «canción». The stemmer leaves the vowel change of some verbs, which is undone here. */
 static boolean same(String a,String b){if(a.equals(b))return true;if(!stems())return false;String x=stem(a),y=stem(b);return x.equals(y)||x.length()>3&&y.length()>3&&x.replace("ie","e").replace("ue","o").equals(y.replace("ie","e").replace("ue","o"));}
 static String status(){parser();words();converter();return "Bibliotecas: lector de Java (JavaParser) "+(parser!=null?"disponible":"no disponible ("+parserError+")")+" · raíces de palabras (Snowball) "+(words!=null?"disponible":"no disponible ("+wordsError+")")+" · conversor D8 "+(converter!=null?"disponible":"no disponible ("+converterError+")")+" · lector de páginas (jsoup y Readability4J) "+(pageReader()!=null?"disponible":"no disponible ("+pageError+")")+" · descompresor XZ "+(xz()!=null?"disponible":"no disponible ("+xzError+")")+" · acelerador de cuentas (Eigen, código nativo) "+Fast.state+" · álgebra simbólica (Rhino y Algebrite) "+(math()!=null?"disponible":"no disponible ("+mathError+")")+" · estadística (Hipparchus) "+(stats()!=null?"disponible":"no disponible ("+statsError+")")+" · grafos (JGraphT) "+(graph()!=null?"disponible":"no disponible ("+graphError+")")+" · reglas lógicas (tuProlog) "+(rules()!=null?"disponible":"no disponible ("+rulesError+")")+" · restricciones (Choco Solver) "+(solve()!=null?"disponible":"no disponible ("+solveError+")")+" · compilador de Java 16 "+(modernCompiler()!=null?"disponible":"no disponible ("+compiler16Error+")")+" · ortografía completa (Hunspell, nativo) "+(Spell.ready(app)?"activa":Spell.state)+" · lector de código Python, JavaScript y C (Tree-sitter, nativo) "+Syntax.state+".";}
}
