package com.bananalab.lite;
import android.content.Context;import java.util.*;import java.util.regex.*;
/** Facts and rules typed in Prolog notation, and a question answered from them:
 *  «padre(juan, ana). padre(ana, luis). abuelo(X,Z) :- padre(X,Y), padre(Y,Z). ?- abuelo(juan, Q).»
 *  The reasoning is done by tuProlog (LGPL-2.1) behind the own bridge LibRules: logic, not a model. Null when the message is not for it. */
final class Reglas {
 static final String NOTE="\n\n(Deducido con tuProlog, un motor de reglas lógicas: no lo adivinó el modelo.)",HELP="Escribí los hechos y las reglas terminados en punto, y la pregunta después de «?-». Los nombres van en minúscula y las incógnitas en mayúscula. Por ejemplo:\npadre(juan, ana).\npadre(ana, luis).\nabuelo(X,Z) :- padre(X,Y), padre(Y,Z).\n?- abuelo(juan, Q).";
 static String error="";
 static String reply(Context c,String message){
  if(message==null||message.length()>6000)return null;String text=message.trim();boolean named=text.matches("(?is)^prolog\\b.*");if(!named&&!text.contains("?-")&&!(text.contains(":-")&&text.matches("(?is).*\\b(pregunta|consulta)s?:.*")))return null;
  text=text.replaceFirst("(?is)^prolog\\s*:?\\s*","").replaceAll("(?im)^\\s*(hechos|reglas|base|datos)\\s*:\\s*","").replace('¿',' ');String theory,goal;Matcher m=Pattern.compile("(?is)^(.*)(?:\\?-|\\b(?:pregunta|consulta)s?:)(.*)$").matcher(text);
  if(!m.matches())return named?(text.trim().isEmpty()?"":"Falta la pregunta. ")+HELP:null;theory=m.group(1).trim();goal=m.group(2).trim().replaceAll("\\?$","").trim().replaceAll("\\.$","").trim();if(goal.isEmpty())return "Falta la pregunta después de «?-». "+HELP;
  if(!theory.isEmpty()&&!theory.endsWith("."))theory+=".";Class<?> r=Libs.rules();if(r==null)return "No pude abrir la biblioteca de reglas ("+Libs.rulesError+").";String out;try{out=(String)r.getMethod("run",String.class,String.class,int.class,int.class).invoke(null,theory+"\n",goal+".",20,8000);}catch(Throwable e){return "No pude abrir la biblioteca de reglas ("+e+").";}
  if(out.startsWith("!theory")){Matcher line=Pattern.compile("!theory (-?[0-9]+) ?(.*)").matcher(out);String where=line.matches()&&!line.group(1).startsWith("-")?" en el renglón "+line.group(1):"";return "No pude leer los hechos y reglas"+where+". Revisá los paréntesis, las comas y que cada uno termine en punto.\n\n"+HELP;}
  if(out.equals("!goal"))return "No pude leer la pregunta «"+goal+"». Revisá los paréntesis y las comas.\n\n"+HELP;if(out.equals("!late"))return "La deducción no terminó en 8 segundos y la corté: puede que alguna regla se llame a sí misma sin fin.";if(out.startsWith("!"))return "tuProlog no pudo con eso ("+out.substring(1)+").";
  if(out.equals("no"))return "No: con esos hechos y reglas no se puede demostrar «"+goal+"»."+NOTE;String[] lines=out.split("\n");if(lines.length==1)return "Sí: «"+goal+"» se cumple."+NOTE;
  StringBuilder t=new StringBuilder("Sí. "+(lines.length==2?"Respuesta":"Respuestas")+" a «"+goal+"»:");for(int i=1;i<lines.length;i++){if(lines[i].equals("more")){t.append("\n(Hay más; mostré las primeras 20.)");continue;}t.append("\n· ").append(lines[i].replace("\t",", ").replace("="," = "));}return t+NOTE;}
}
