package com.bananalab.lite;
import java.math.*;import java.util.*;import java.util.regex.*;
/** Unit conversions from a fixed table (length, weight, volume, area, speed, time, data and temperature): looked up and multiplied, never guessed. */
final class LocalUnits {
 static final class Unit{final String kind,one,many;final double factor,shift;Unit(String k,String o,String m,double f,double s){kind=k;one=o;many=m;factor=f;shift=s;}}
 static final Map<String,Unit> UNITS=new HashMap<>();
 static void add(String kind,double factor,double shift,String one,String many,String... names){Unit u=new Unit(kind,one,many,factor,shift);UNITS.put(plain(one),u);UNITS.put(plain(many),u);for(String n:names)UNITS.put(n,u);}
 static String plain(String s){return java.text.Normalizer.normalize(s.toLowerCase(Locale.ROOT),java.text.Normalizer.Form.NFD).replaceAll("\\p{M}","");}
 static{
  add("largo",.001,0,"milímetro","milímetros","mm");add("largo",.01,0,"centímetro","centímetros","cm");add("largo",1,0,"metro","metros","m","mts","mt");add("largo",1000,0,"kilómetro","kilómetros","km","kms");add("largo",.0254,0,"pulgada","pulgadas","in");add("largo",.3048,0,"pie","pies","ft");add("largo",.9144,0,"yarda","yardas","yd");add("largo",1609.344,0,"milla","millas","mi");add("largo",1852,0,"milla náutica","millas náuticas");
  add("peso",1e-6,0,"miligramo","miligramos","mg");add("peso",.001,0,"gramo","gramos","g","gr","grs");add("peso",1,0,"kilo","kilos","kg","kgs","kilogramo","kilogramos");add("peso",1000,0,"tonelada","toneladas","tn","t");add("peso",.028349523125,0,"onza","onzas","oz");add("peso",.45359237,0,"libra","libras","lb","lbs");
  add("volumen",.001,0,"mililitro","mililitros","ml","cc","centimetro cubico","centimetros cubicos");add("volumen",1,0,"litro","litros","l","lt","lts");add("volumen",1000,0,"metro cúbico","metros cúbicos","m3");add("volumen",3.785411784,0,"galón","galones","gal");add("volumen",.25,0,"taza","tazas");add("volumen",.015,0,"cucharada","cucharadas");add("volumen",.005,0,"cucharadita","cucharaditas");
  add("superficie",1,0,"metro cuadrado","metros cuadrados","m2");add("superficie",1e6,0,"kilómetro cuadrado","kilómetros cuadrados","km2");add("superficie",1e4,0,"hectárea","hectáreas","ha");add("superficie",4046.8564224,0,"acre","acres");add("superficie",.09290304,0,"pie cuadrado","pies cuadrados","ft2");
  add("velocidad",1,0,"metro por segundo","metros por segundo","m/s","ms");add("velocidad",1/3.6,0,"kilómetro por hora","kilómetros por hora","km/h","kmh","kph");add("velocidad",.44704,0,"milla por hora","millas por hora","mph");add("velocidad",1852/3600.0,0,"nudo","nudos");
  add("tiempo",1,0,"segundo","segundos","s","seg","segs");add("tiempo",60,0,"minuto","minutos","min","mins");add("tiempo",3600,0,"hora","horas","h","hs","hr","hrs");add("tiempo",86400,0,"día","días");add("tiempo",604800,0,"semana","semanas");add("tiempo",31557600,0,"año","años","ano","anos");
  add("datos",1,0,"byte","bytes");add("datos",1e3,0,"kilobyte","kilobytes","kb");add("datos",1e6,0,"megabyte","megabytes","mb","mega","megas");add("datos",1e9,0,"gigabyte","gigabytes","gb","giga","gigas");add("datos",1e12,0,"terabyte","terabytes","tb","tera","teras");
  add("temperatura",1,273.15,"grado Celsius","grados Celsius","c","celsius","centigrados","grados centigrados","grado centigrado","grados c");add("temperatura",5/9.0,459.67*5/9.0,"grado Fahrenheit","grados Fahrenheit","f","fahrenheit","farenheit","grados farenheit","grados f");add("temperatura",1,0,"kelvin","kelvin","k","grados kelvin","grado kelvin");
 }
 static Unit unit(String name){name=name.trim().replaceAll("^(?:un |una |unos |unas |los |las |el |la )","");Unit u=UNITS.get(name);if(u==null&&name.endsWith("s"))u=UNITS.get(name.substring(0,name.length()-1));if(u==null&&name.endsWith("es"))u=UNITS.get(name.substring(0,name.length()-2));return u;}
 static String number(double v){if(Double.isNaN(v)||Double.isInfinite(v))return null;if(v==0)return "0";BigDecimal b=new BigDecimal(v).round(new MathContext(6,RoundingMode.HALF_UP)).stripTrailingZeros();String s=b.abs().compareTo(new BigDecimal("1e15"))>0||b.abs().compareTo(new BigDecimal("1e-9"))<0?b.toString():b.toPlainString();return s.replace('.',',');}
 static String reply(String message){
  String q=plain(message).replaceAll("(?<=[0-9]),(?=[0-9])",".").replaceAll("[¿?¡!]"," ").replace("°"," grados ").replaceAll("\\s+"," ").trim().replaceAll("\\.$","");if(q.length()>120)return null;
  String n="(-?[0-9]+(?:\\.[0-9]+)?|un|una|medio|media)",u="([a-z][a-z0-9/ ]{0,28}?)";Matcher m;String value,from,to;
  if((m=Pattern.compile("(?:por favor )?(?:converti|convertime|convertir|convierte|pasa|pasame|pasar|cambia|cuanto es|cuanto son|cuantos son|cuantas son|cuanto seria|cuanto serian|a cuanto equivalen|a cuanto equivale)? ?"+n+" ?"+u+" (?:a|en|son cuantos|son cuantas|cuantos|cuantas) "+u+"(?: son| es)?").matcher(q)).matches()){value=m.group(1);from=m.group(2);to=m.group(3);}
  else if((m=Pattern.compile("(?:cuantos|cuantas|cuanto|cuanta) "+u+" (?:son|es|hay en|tiene|tienen|trae|equivalen a|equivale a|entran en|caben en) "+n+" ?"+u).matcher(q)).matches()){to=m.group(1);value=m.group(2);from=m.group(3);}
  else return null;
  Unit a=unit(from),b=unit(to);if(a==null||b==null)return null;if(!a.kind.equals(b.kind))return "No puedo pasar "+a.many+" a "+b.many+": una mide "+a.kind+" y la otra "+b.kind+".";
  double v=value.startsWith("un")?1:value.startsWith("medi")?.5:Double.parseDouble(value),base=v*a.factor+a.shift,r=(base-b.shift)/b.factor;if(a.kind.equals("temperatura")&&base<-1e-9)return "Esa temperatura queda por debajo del cero absoluto.";
  String left=number(v),right=number(r);if(left==null||right==null)return null;return "Conversión local: "+left+" "+(v==1?a.one:a.many)+" = "+right+" "+(Math.abs(r-1)<1e-12?b.one:b.many)+"."+(a.kind.equals("volumen")&&(from.startsWith("taza")||from.startsWith("cuchar")||to.startsWith("taza")||to.startsWith("cuchar"))?" (Tomé la taza de 250 ml, la cucharada de 15 ml y la cucharadita de 5 ml.)":"");
 }
}
