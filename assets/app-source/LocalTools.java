package com.bananalab.lite;
import android.content.Context;
/** Exact helpers tried before the search and the models: calendar, unit table, dictionary, spelling list, synonyms, verb forms and the facts kept in the app (Wikipedia openings, Wikidata tables). Each returns null when the message is not for it. */
final class LocalTools {
 static String reply(Context c,String message){
  if(message==null||message.trim().isEmpty()||message.length()>2400)return null;String out=direct(c,message);if(out!=null)return out;
  try{String again=reread(c,message);if(again!=null){out=LocalMath.reply(again);if(out==null)out=direct(c,again);if(out!=null)return "(Leí tu mensaje así: «"+again+"».)\n\n"+out;}}catch(RuntimeException e){}
  return null;
 }
 static String direct(Context c,String message){String out;
  try{if((out=Reglas.reply(c,message))!=null)return out;if((out=Restricciones.reply(c,message))!=null)return out;if((out=Algebra.reply(c,message))!=null)return out;if((out=Numeros.reply(message))!=null)return out;if((out=Grafos.reply(c,message))!=null)return out;if((out=Estadistica.reply(c,message))!=null)return out;if((out=LocalDates.reply(message))!=null)return out;if((out=LocalUnits.reply(message))!=null)return out;if((out=Palabras.reply(c,message))!=null)return out;if((out=Conjugador.reply(c,message))!=null)return out;if((out=Lengua.reply(c,message))!=null)return out;if((out=Conceptos.reply(c,message))!=null)return out;if((out=Saber.reply(c,message))!=null)return out;}catch(RuntimeException e){return null;}
  return null;
 }
 static boolean near(String a,String b){int n=a.length(),m=b.length();if(Math.abs(n-m)>1)return false;int i=0;while(i<n&&i<m&&a.charAt(i)==b.charAt(i))i++;if(n==m)return a.substring(Math.min(n,i+1)).equals(b.substring(Math.min(m,i+1)))||i+1<n&&a.charAt(i)==b.charAt(i+1)&&a.charAt(i+1)==b.charAt(i)&&a.substring(i+2).equals(b.substring(i+2));return n>m?a.substring(i+1).equals(b.substring(i)):a.substring(i).equals(b.substring(i+1));}
 /** A short message read again when no tool understood it: words that are in no word list and one slip away from a known word are replaced by it (the idea of spelling correctors such as SymSpell, with the own list of forms), and numbers in letters become figures. Names known to the articles kept in the app are never touched. Null when nothing changes. */
 static String reread(Context c,String message){
  if(message.length()>160||message.split("\\s+").length>16)return null;String text=message;
  if(Palabras.ready(c)&&Palabras.forms()>0){StringBuilder out=new StringBuilder();java.util.regex.Matcher m=java.util.regex.Pattern.compile("[\\p{L}]+").matcher(message);int last=0,changes=0;
   while(m.find()){out.append(message,last,m.start());last=m.end();String w=m.group(),low=w.toLowerCase(java.util.Locale.ROOT),fixed=null;
    if(w.length()>=4&&!Palabras.known(low)&&!w.equals(w.toUpperCase(java.util.Locale.ROOT))&&!(Spell.ready(c)&&Spell.ok(low))){boolean name=false;try{name=Saber.ready(c)&&Saber.find(Saber.key(w))!=null;}catch(java.io.IOException e){name=true;}if(!name){String s=Palabras.close(low);if(s!=null&&!s.equals(low)&&!Palabras.plain(low).equals(Palabras.plain(s))&&near(Palabras.plain(low),Palabras.plain(s)))fixed=s;}}
    if(fixed==null)out.append(w);else{out.append(fixed);changes++;}}
   out.append(message.substring(last));if(changes>0&&changes<=3)text=out.toString();}
  String plain=Knowledge.normalize(text).replaceAll("[¿?¡!]"," ").replaceAll("\\s+"," ").trim(),figures=Numeros.digits(plain);if(!figures.equals(plain))text=figures;
  return text.equals(message)?null:text;
 }
}
