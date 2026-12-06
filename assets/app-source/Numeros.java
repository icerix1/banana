package com.bananalab.lite;
import java.util.*;import java.util.regex.*;
/** Numbers written with letters in Spanish and back, by the rules of the language (own code, no data): «mil doscientos treinta y cuatro» ↔ 1234. Up to the hundreds of thousands of billions (10^18 not included). */
final class Numeros {
 static final String[] SMALL={"cero","uno","dos","tres","cuatro","cinco","seis","siete","ocho","nueve","diez","once","doce","trece","catorce","quince","dieciséis","diecisiete","dieciocho","diecinueve","veinte","veintiuno","veintidós","veintitrés","veinticuatro","veinticinco","veintiséis","veintisiete","veintiocho","veintinueve"},
  TENS={"","","","treinta","cuarenta","cincuenta","sesenta","setenta","ochenta","noventa"},HUNDREDS={"","ciento","doscientos","trescientos","cuatrocientos","quinientos","seiscientos","setecientos","ochocientos","novecientos"};
 static final Map<String,Integer> VALUE=new HashMap<>();
 static{for(int i=0;i<SMALL.length;i++)VALUE.put(Knowledge.normalize(SMALL[i]),i);for(int i=3;i<10;i++)VALUE.put(TENS[i],i*10);for(int i=1;i<10;i++){VALUE.put(HUNDREDS[i],i*100);if(i>1)VALUE.put(HUNDREDS[i].replaceAll("os$","as"),i*100);}VALUE.put("cien",100);VALUE.put("un",1);VALUE.put("una",1);VALUE.put("veintiun",21);VALUE.put("veintiuna",21);}
 /** Below a thousand. «short» is the form used before a noun or before mil and millones: un, veintiún, treinta y un. */
 static String hundreds(int n,boolean cut){if(n==100)return "cien";StringBuilder out=new StringBuilder(HUNDREDS[n/100]);int rest=n%100;if(rest==0)return out.toString();if(out.length()>0)out.append(' ');
  if(rest<30)out.append(cut&&rest==1?"un":cut&&rest==21?"veintiún":SMALL[rest]);else{out.append(TENS[rest/10]);if(rest%10>0)out.append(" y ").append(cut&&rest%10==1?"un":SMALL[rest%10]);}return out.toString();}
 /** Below a million. */
 static String thousands(int n,boolean cut){int high=n/1000,low=n%1000;String out=high==0?"":high==1?"mil":hundreds(high,true)+" mil";if(low>0||high==0)out+=(out.isEmpty()?"":" ")+hundreds(low,cut);return out;}
 /** A whole number in words; null when it is too big. */
 static String words(long n){if(n==0)return "cero";if(n==Long.MIN_VALUE||Math.abs(n)>=1000000000000000000L)return null;if(n<0)return "menos "+words(-n);int high=(int)(n/1000000000000L),middle=(int)(n/1000000%1000000),low=(int)(n%1000000);StringBuilder out=new StringBuilder();
  if(high>0)out.append(high==1?"un billón":thousands(high,true)+" billones");if(middle>0)out.append(out.length()>0?" ":"").append(middle==1?"un millón":thousands(middle,true)+" millones");if(low>0)out.append(out.length()>0?" ":"").append(thousands(low,false));return out.toString();}
 /** A number as typed (1234, 1.234.567, -3,05) in words; null when it is not one. */
 static String say(String typed){String s=typed.trim();if(s.matches("-?[0-9]{1,3}(?:\\.[0-9]{3})+(?:,[0-9]+)?"))s=s.replace(".","");Matcher m=Pattern.compile("(-?)([0-9]{1,18})(?:,([0-9]{1,12}))?").matcher(s);if(!m.matches())return null;String whole=words(Long.parseLong(m.group(2)));if(whole==null)return null;StringBuilder out=new StringBuilder(m.group(1).isEmpty()?"":"menos ").append(whole);
  if(m.group(3)!=null){out.append(" coma");String f=m.group(3);int i=0;while(i<f.length()-1&&f.charAt(i)=='0'){out.append(" cero");i++;}out.append(' ').append(words(Long.parseLong(f.substring(i))));}return out.toString();}
 static String same(String words){return (" "+Knowledge.normalize(words)+" ").replaceAll(" (?:un|una) "," uno ").replaceAll(" veintiun[a]? "," veintiuno ").replaceAll(" y (?:un|una) "," y uno ").replaceAll("ientas ","ientos ").trim();}
 /** The number a run of Spanish words says; null when the words are not a well formed number (checked by writing the result again). */
 static Long parse(String text){String[] t=Knowledge.normalize(text).trim().split("\\s+");if(t.length==0||t.length>40)return null;boolean minus=t[0].equals("menos");long total=0,part=0;int group=0;boolean any=false;
  for(int i=minus?1:0;i<t.length;i++){String w=t[i];if(w.equals("y"))continue;Integer v=VALUE.get(w);if(v!=null){group+=v;any=true;}else if(w.equals("mil")){part+=(group==0?1:group)*1000L;group=0;any=true;}else if(w.equals("millon")||w.equals("millones")){total+=(part+group==0?1:part+group)*1000000L;part=0;group=0;any=true;}else if(w.equals("billon")||w.equals("billones")){total+=(part+group==0?1:part+group)*1000000000000L;part=0;group=0;any=true;}else return null;}
  if(!any)return null;long n=total+part+group;String again=words(n);if(again==null)return null;StringBuilder given=new StringBuilder();for(int i=minus?1:0;i<t.length;i++)given.append(i>(minus?1:0)?" ":"").append(t[i]);if(!same(again).equals(same(given.toString())))return null;return minus?-n:n;}
 static boolean word(String w){return VALUE.containsKey(w)||w.matches("mil|millon|millones|billon|billones");}
 /** A text (already without accents) with each number written in letters replaced by its figures: «veinte por tres» → «20 por 3». A lone un, una or uno is left alone: it is usually an article. */
 static String digits(String text){String[] t=text.split(" ");StringBuilder out=new StringBuilder();int i=0;
  while(i<t.length){if(!word(t[i])){out.append(out.length()>0?" ":"").append(t[i++]);continue;}Long best=null;int end=i;
   for(int j=i;j<t.length&&(word(t[j])||t[j].equals("y")&&j+1<t.length&&word(t[j+1]));j++){if(t[j].equals("y"))continue;Long n=parse(String.join(" ",Arrays.copyOfRange(t,i,j+1)));if(n!=null){best=n;end=j+1;}}
   if(best==null||end==i+1&&t[i].matches("un|una|uno")){out.append(out.length()>0?" ":"").append(t[i++]);continue;}out.append(out.length()>0?" ":"").append(best);i=end;}
  return out.toString();}
 static String reply(String message){
  if(message==null||message.length()>300)return null;String q=Knowledge.normalize(message).replaceAll("[¿?¡!\"«»]"," ").replaceAll("\\s+"," ").trim().replaceAll("\\.$","");Matcher m;String number="(-?[0-9][0-9.]*(?:,[0-9]+)?)";
  if((m=Pattern.compile("(?:como se (?:escribe|dice|lee)|escribi(?:me)?|escribe|pasa(?:me)?|pasar|converti(?:r|me)?|deci(?:me)?|poneme|pone)(?: el)?(?: numero)? "+number+" (?:en|con|a) (?:letras|palabras)").matcher(q)).matches()||(m=Pattern.compile("como se (?:escribe|dice|lee)(?: el)?(?: numero)? "+number).matcher(q)).matches()||(m=Pattern.compile(number+" (?:en|con) (?:letras|palabras)").matcher(q)).matches()){String said=say(m.group(1));return said==null?null:m.group(1)+" se escribe: "+said+".";}
  if((m=Pattern.compile("(?:que numero es|como se escribe (?:en|con) (?:numeros?|cifras)|escribi(?:me)? (?:en|con) (?:numeros?|cifras)|pasa(?:me|r)? a (?:numeros?|cifras)|converti(?:r|me)? a (?:numeros?|cifras)):? (.+?)(?: (?:en|con|a) (?:numeros?|cifras))?").matcher(q)).matches()||(m=Pattern.compile("(?:escribi(?:me)? |pasa(?:me|r)? |converti(?:r|me)? |como se escribe )?(.+) (?:en|con|a) (?:numeros?|cifras)").matcher(q)).matches()){Long n=parse(m.group(1));return n==null?null:"«"+m.group(1)+"» es el número "+String.format(Locale.ROOT,"%,d",n).replace(',','.')+".";}
  return null;}
}
