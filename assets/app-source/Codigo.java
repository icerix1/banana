package com.bananalab.lite;
import java.util.*;
import java.util.regex.*;
/** Pasted Python, JavaScript or C: says where the syntax breaks and lists what the code defines, read with Tree-sitter (Syntax).
 *  It answers only when the message carries at least two lines of code (or a fenced block) in one of those languages. It never runs the code. */
final class Codigo {
 static final String[] NAMES={"Python","JavaScript","C"};
 static final Pattern FENCE=Pattern.compile("(?s)```[ \\t]*([A-Za-z+#]*)[ \\t]*\\n(.*?)(?:```|$)");
 static final Pattern[] SIGNS={
  Pattern.compile("(?m)^\\s*(?:def \\w+\\s*\\(.*|class \\w+.*:\\s*|import \\w[\\w., ]*|from [\\w.]+ import .*|print\\s*\\(.*|(?:if|elif|while|for) .*:\\s*|else:\\s*|try:\\s*|except.*:\\s*)$"),
  Pattern.compile("(?m)(?:\\bfunction\\b\\s*\\w*\\s*\\(|\\b(?:const|let|var) \\w+\\s*=|=>|console\\.log\\s*\\(|document\\.\\w+|===|\\brequire\\s*\\()"),
  Pattern.compile("(?m)(?:^\\s*#\\s*(?:include|define)\\b|\\bint main\\s*\\(|\\b(?:printf|scanf|malloc)\\s*\\(|^\\s*(?:static |const |unsigned )*(?:int|char|float|double|void|long|struct \\w+) \\**\\w+\\s*(?:\\(|=|;|\\[))")};
 static final Pattern OTHER=Pattern.compile("\\bpublic (?:static |final )?(?:class|void|int|String)\\b|System\\.out\\.|\\bimport java\\.|<\\?php|\\bfn main\\b|\\bfunc main\\b|\\busing namespace\\b|std::|<html|\\bSELECT\\b.*\\bFROM\\b");
 static final Pattern STRONG=Pattern.compile("(?m)^\\s*def \\w+\\s*\\(.*\\)\\s*(?:->.*)?:|\\bfunction\\s*\\w*\\s*\\(|^\\s*#\\s*include\\b|\\bint main\\s*\\(");
 static final Pattern OPENS=Pattern.compile("^(\\s*)(?:def|class|if|elif|else|for|while|try|except|finally|with)\\b.*:\\s*(?:#.*)?$");
 /** Tree-sitter accepts a Python block whose body is not indented; Python does not. Adds those lines as problems. */
 static void indentation(Syntax.Report r,String code){String[] lines=code.split("\n",-1);for(int i=0;i<lines.length;i++){Matcher m=OPENS.matcher(lines[i]);if(!m.matches())continue;int j=i+1;while(j<lines.length&&(lines[j].trim().isEmpty()||lines[j].trim().startsWith("#")))j++;if(j>=lines.length)continue;int own=m.group(1).replace("\t","        ").length(),next=lines[j].length()-lines[j].replaceAll("^\\s+","").length();String lead=lines[j].substring(0,next).replace("\t","        ");if(lead.length()>own)continue;boolean seen=false;for(Syntax.Problem p:r.problems)if(p.row==i+1||p.row==j+1)seen=true;if(seen)continue;Syntax.Problem p=new Syntax.Problem();p.row=j+1;p.column=1;p.text="";p.missing="\u0000";r.problems.add(p);}
  Collections.sort(r.problems,new Comparator<Syntax.Problem>(){public int compare(Syntax.Problem a,Syntax.Problem b){return a.row!=b.row?a.row-b.row:a.column-b.column;}});}
 private static int signs(int lang,String code){Matcher m=SIGNS[lang].matcher(code);int n=0;while(m.find())n++;return n;}
 private static int named(String words){String q=" "+ChatLanguage.normalize(words)+" ";if(q.matches(".*\\b(?:python|py)\\b.*"))return Syntax.PYTHON;if(q.matches(".*\\b(?:javascript|js|node)\\b.*"))return Syntax.JAVASCRIPT;if(q.matches(".*(?: en c | lenguaje c | codigo c | programa c | de c ).*"))return Syntax.C;return -1;}
 /** {words around the code, the code, language tag or ""}; null when the message carries no block of code. */
 static String[] split(String message){
  Matcher f=FENCE.matcher(message);if(f.find()&&!f.group(2).trim().isEmpty())return new String[]{message.substring(0,f.start())+" "+message.substring(f.end()),f.group(2),f.group(1)};
  String[] lines=message.split("\n",-1);int filled=0;for(String l:lines)if(!l.trim().isEmpty())filled++;if(filled<2)return null;
  String first=lines[0].trim();boolean talk=first.matches("(?s).*[:?]$")&&!first.matches("^(?:def|class|if|for|while|else|elif|try|except|with)\\b.*")&&first.matches(".*[\\p{L}]{3,} [\\p{L}]{2,}.*")&&!first.matches(".*[(){};=].*");
  if(!talk)return new String[]{"",message,""};if(filled<3)return null;return new String[]{first,message.substring(message.indexOf('\n')+1),""};
 }
 static String reply(String message){
  if(message==null||message.length()>60000||message.indexOf('\n')<0)return null;String[] parts=split(message);if(parts==null)return null;String code=parts[1];if(OTHER.matcher(code).find())return null;
  int asked=named(parts[0]+" "+parts[2]);if(asked<0&&parts[2].equalsIgnoreCase("c"))asked=Syntax.C;int[] count=new int[3];int any=0;for(int l=0;l<3;l++){count[l]=signs(l,code);any+=count[l];}
  if(asked<0&&any==0)return null;if(asked<0&&parts[0].isEmpty()&&parts[2].isEmpty()&&any<2&&!STRONG.matcher(code).find())return null;
  if(!Syntax.ready)return "Eso parece código, pero mi lector de código (Tree-sitter) no está disponible en este teléfono: "+Syntax.state+".";
  Syntax.Report best=null;int score=Integer.MAX_VALUE;for(int l=0;l<3;l++){if(asked>=0?l!=asked:count[l]==0)continue;Syntax.Report r=Syntax.parse(l,code,4000);if(r==null)continue;if(l==Syntax.PYTHON&&!r.late)indentation(r,code);if(r.late)return "Ese código es demasiado largo o enredado para leerlo en el tiempo que me doy (4 segundos). Probá con una parte.";int s=r.problems.size()*10-Math.min(9,count[l]);if(s<score){score=s;best=r;}}
  if(best==null)return null;return show(best,asked<0);
 }
 static String kind(char k){return k=='F'?"función":k=='M'?"método":k=='C'?"clase":k=='S'?"struct":k=='U'?"union":"enum";}
 static String show(Syntax.Report r,boolean guessed){
  StringBuilder s=new StringBuilder("Leí ese código como "+NAMES[r.language]+(guessed?" (lo deduje por cómo está escrito)":"")+": "+r.lines+(r.lines==1?" línea.":" líneas."));
  if(r.problems.isEmpty())s.append("\nNo encontré errores de sintaxis.");
  else{s.append(r.problems.size()==1?"\nEncontré un problema de sintaxis:":"\nEncontré "+r.problems.size()+" problemas de sintaxis:");int shown=0;for(Syntax.Problem p:r.problems){if(shown++==8){s.append("\n· … y ").append(r.problems.size()-8).append(" más.");break;}s.append("\n· línea ").append(p.row).append(", columna ").append(p.column).append(": ");if("\u0000".equals(p.missing))s.append("esta línea tendría que ir con más sangría (espacios al principio) que la anterior, que termina en «:»");else if(p.missing!=null)s.append(p.missing.matches("\\w+")?"falta algo acá (un «"+p.missing+"»)":"falta «"+p.missing+"»");else s.append(p.text.isEmpty()?"algo sobra o falta acá":"no se entiende esta parte: «"+p.text+"»");}
   s.append("\nEl lugar marcado es donde el lector se perdió; a veces la causa real está un poco antes (un paréntesis o una comilla sin cerrar).");}
  if(!r.items.isEmpty()){s.append("\n\nQué define:");int shown=0;for(Syntax.Item d:r.items){if(shown++==40){s.append("\n· … y ").append(r.items.size()-40).append(" más.");break;}s.append('\n');for(int i=0;i<Math.min(d.depth,4);i++)s.append("  ");s.append("· ").append(kind(d.kind)).append(' ').append(d.name);if(!d.params.isEmpty())s.append(d.params.startsWith("(")?d.params:"("+d.params+")");s.append(" — línea ").append(d.row);}}
  if(!r.imports.isEmpty()){s.append("\n\nUsa de afuera: ");for(int i=0;i<r.imports.size()&&i<12;i++)s.append(i>0?" · ":"").append(r.imports.get(i));if(r.imports.size()>12)s.append(" · …");}
  return s.append("\n\nSólo miro la forma del código (paréntesis, llaves, sangría, palabras clave). No lo ejecuto, así que no sé si hace lo que querés ni si los nombres que usa existen.").toString();
 }
}
