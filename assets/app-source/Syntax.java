package com.bananalab.lite;
import java.util.*;
/** Reads Python, JavaScript or C source with Tree-sitter 0.24.7 in native code (native/syntax.c): where the syntax breaks and what the
 *  code defines. Nothing is executed. When the library does not load or fails its known case, ready is false and Codigo says so. */
final class Syntax {
 static final int PYTHON=0,JAVASCRIPT=1,C=2;
 static volatile String state="sin probar";
 static final boolean ready=start();
 /** The plain report described at the top of native/syntax.c; null when it cannot be read, "T" when time ran out. */
 static native byte[] read(int language,byte[] source,int ms);
 static final class Problem{int row,column;String text,missing;}
 static final class Item{int row,depth;char kind;String name,params;}
 static final class Report{int language,lines,nodes;boolean late;final List<Problem> problems=new ArrayList<>();final List<Item> items=new ArrayList<>();final List<String> imports=new ArrayList<>();}
 private static String cut(byte[] src,int a,int b,int most){if(a<0||b>src.length||a>=b)return "";try{String s=new String(src,a,b-a,"UTF-8");int nl=s.indexOf('\n');if(nl>=0)s=s.substring(0,nl);s=s.replace('\t',' ').trim();return s.length()>most?s.substring(0,most)+"…":s;}catch(java.io.UnsupportedEncodingException e){return "";}}
 static Report parse(int language,String code,int ms){
  if(!ready||code==null)return null;byte[] src;String all;try{src=code.getBytes("UTF-8");byte[] got;synchronized(Syntax.class){got=read(language,src,ms);}if(got==null)return null;all=new String(got,"UTF-8");}catch(java.io.UnsupportedEncodingException e){return null;}
  Report r=new Report();r.language=language;if(all.equals("T")){r.late=true;return r;}
  try{for(String line:all.split("\n")){String[] p=line.trim().split("\t",-1);
    if(p[0].equals("N")&&p.length>=3){r.lines=Integer.parseInt(p[1]);r.nodes=Integer.parseInt(p[2].trim());}
    else if(p[0].equals("E")&&p.length>=5){Problem e=new Problem();e.row=Integer.parseInt(p[1]);e.column=Integer.parseInt(p[2]);e.text=cut(src,Integer.parseInt(p[3]),Integer.parseInt(p[4]),40);e.missing=p.length>5&&!p[5].isEmpty()?p[5]:null;r.problems.add(e);}
    else if(p[0].equals("D")&&p.length>=8){Item d=new Item();d.row=Integer.parseInt(p[1]);d.kind=p[2].charAt(0);d.depth=Integer.parseInt(p[3]);d.name=cut(src,Integer.parseInt(p[4]),Integer.parseInt(p[5]),60);d.params=cut(src,Integer.parseInt(p[6]),Integer.parseInt(p[7]),70);r.items.add(d);}
    else if(p[0].equals("I")&&p.length>=4)r.imports.add(cut(src,Integer.parseInt(p[2]),Integer.parseInt(p[3]),70));}
  }catch(RuntimeException e){return null;}
  return r;
 }
 private static boolean start(){
  try{String path=System.getProperty("banana.syntax");if(path!=null)System.load(path);else System.loadLibrary("bananasyntax");}catch(Throwable e){state="no cargó ("+e.getClass().getSimpleName()+")";return false;}
  try{String good=new String(read(PYTHON,"class A:\n  def f(self, x):\n    return x\n".getBytes("UTF-8"),2000),"UTF-8"),bad=new String(read(PYTHON,"def f(:\n  return 1\n".getBytes("UTF-8"),2000),"UTF-8"),js=new String(read(JAVASCRIPT,"const f = (a) => a + 1;\n".getBytes("UTF-8"),2000),"UTF-8"),c=new String(read(C,"int main(void){return 0;}\n".getBytes("UTF-8"),2000),"UTF-8");
   if(!good.startsWith("N\t")||good.contains("\nE\t")||!good.contains("\nD\t1\tC\t0\t6\t7\t")||!good.contains("\nD\t2\tM\t1\t15\t16\t")||!bad.contains("\nE\t1\t")||js.contains("\nE\t")||!js.contains("\nD\t1\tF\t0\t6\t7\t")||c.contains("\nE\t")||!c.contains("\nD\t1\tF\t0\t4\t8\t")||read(7,new byte[]{65},100)!=null){state="cargó pero la prueba no coincide";return false;}
   state="activo";return true;
  }catch(Throwable e){state="cargó pero falló la prueba ("+e.getClass().getSimpleName()+")";return false;}
 }
}
