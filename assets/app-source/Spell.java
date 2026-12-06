package com.bananalab.lite;
import android.content.Context;
import java.io.*;
import java.util.*;
/** Spanish spelling with Hunspell 1.7.2 in native code (native/spell.cpp) and the LibreOffice es_AR and es_ES dictionaries.
 *  It knows every form the dictionary rules allow, not only the 118 thousand most used ones of Palabras, and proposes corrections.
 *  When the library or the dictionaries do not load, or a known case fails, ready() is false and the app goes on with Palabras alone. */
final class Spell {
 static volatile String state="sin probar";
 private static boolean tried,ready;private static long ar,es;
 static native long open(String aff,String dic);
 static native int check(long handle,byte[] word);
 static native byte[] suggest(long handle,byte[] word);
 static native void close(long handle);
 private static void copy(Context c,String name,File dir)throws IOException{File to=new File(dir,name),part=new File(dir,name+".parte");try(InputStream in=Packed.open(c,"ortografia/"+name);OutputStream out=new FileOutputStream(part)){byte[] b=new byte[65536];int n;while((n=in.read(b))>0)out.write(b,0,n);}if(part.length()<100000||!part.renameTo(to))throw new IOException("no se pudo preparar "+name);}
 private static File files(Context c)throws IOException{String given=System.getProperty("banana.spell.dir");if(given!=null)return new File(given);if(c==null)throw new IOException("la app todavía no arrancó");File dir=new File(c.getFilesDir(),"ortografia-1.7.2");File done=new File(dir,"listo");if(done.isFile())return dir;if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException("sin carpeta");for(String n:new String[]{"es_AR.aff","es_AR.dic","es_ES.aff","es_ES.dic"})copy(c,n,dir);new FileOutputStream(done).close();return dir;}
 static synchronized boolean ready(Context c){
  if(tried)return ready;if(c==null&&System.getProperty("banana.spell.dir")==null)return false;tried=true;
  try{String path=System.getProperty("banana.spell");if(path!=null)System.load(path);else System.loadLibrary("bananaspell");}catch(Throwable e){state="no cargó ("+e.getClass().getSimpleName()+")";return false;}
  try{File dir=files(c);ar=open(new File(dir,"es_AR.aff").getPath(),new File(dir,"es_AR.dic").getPath());es=open(new File(dir,"es_ES.aff").getPath(),new File(dir,"es_ES.dic").getPath());
   if(ar==0||es==0){state="cargó pero no abrió los diccionarios";return false;}
   ready=true;boolean fine=ok("casa")&&ok("cantaríamos")&&ok("murciélago")&&ok("ñandú")&&!ok("kasa")&&!ok("murcielago")&&options("kasa").contains("casa")&&options("murcielago").contains("murciélago");
   if(!fine){ready=false;state="cargó pero la prueba no coincide";return false;}state="activo";return true;
  }catch(Throwable e){ready=false;state="cargó pero falló la prueba ("+e.getClass().getSimpleName()+")";return false;}
 }
 private static byte[] bytes(String w){try{return w.getBytes("UTF-8");}catch(UnsupportedEncodingException e){throw new IllegalStateException(e);}}
 private static boolean word(String w){return w!=null&&w.length()>=1&&w.length()<=40&&w.matches("[\\p{L}]+");}
 /** True when either dictionary (Argentina or Spain) accepts the word as written. */
 static synchronized boolean ok(String w){if(!ready||!word(w))return false;byte[] b=bytes(w);return check(ar,b)==1||check(es,b)==1;}
 /** Corrections proposed by Hunspell, best first; empty when it has none or is not available. */
 static synchronized List<String> options(String w){List<String> out=new ArrayList<>();if(!ready||!word(w))return out;try{byte[] got=suggest(ar,bytes(w));if(got==null||got.length==0)got=suggest(es,bytes(w));if(got==null||got.length==0)return out;for(String s:new String(got,"UTF-8").split("\n"))if(!s.isEmpty()&&!out.contains(s))out.add(s);}catch(UnsupportedEncodingException e){}return out;}
 /** Letters to change, add or drop to turn a into b, counted up to most+1. */
 static int distance(String a,String b,int most){int n=a.length(),m=b.length();if(Math.abs(n-m)>most)return most+1;int[] prev=new int[m+1],now=new int[m+1];for(int j=0;j<=m;j++)prev[j]=j;for(int i=1;i<=n;i++){now[0]=i;for(int j=1;j<=m;j++)now[j]=Math.min(Math.min(prev[j]+1,now[j-1]+1),prev[j-1]+(a.charAt(i-1)==b.charAt(j-1)?0:1));int[] t=prev;prev=now;now=t;}return Math.min(prev[m],most+1);}
 /** Hunspell's single-word proposals at most two letters away (accents aside), best first, up to four. Its order is not reliable enough to pick one blindly. */
 static List<String> near(String w){List<String> out=new ArrayList<>();if(w==null||w.length()<4)return out;String base=Palabras.plain(w.toLowerCase(Locale.ROOT));for(String s:options(w)){String low=s.toLowerCase(Locale.ROOT);if(s.matches("[\\p{L}]+")&&!low.equals(w.toLowerCase(Locale.ROOT))&&!out.contains(low)&&distance(base,Palabras.plain(low),2)<=2)out.add(low);if(out.size()==4)break;}return out;}
 /** A correction safe enough to apply without asking: the only proposal that is one letter away from a word of five letters or more. */
 static String sure(String w){if(w==null||w.length()<5)return null;String base=Palabras.plain(w.toLowerCase(Locale.ROOT)),only=null;for(String s:near(w))if(distance(base,Palabras.plain(s),1)<=1){if(only!=null)return null;only=s;}return only;}
 /** The best single-word correction that differs from the word, or null. */
 static String best(String w){for(String s:options(w))if(s.matches("[\\p{L}]+")&&!s.equalsIgnoreCase(w))return s;return null;}
}
