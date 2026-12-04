package com.bananalab.lite;
import android.content.Context;
import java.io.*;import java.util.*;import java.util.regex.*;
/** Two word files that travel inside the app, read when first needed:
 *  a dictionary (Spanish Wiktionary, CC BY-SA 4.0) and the list of valid Spanish word forms from most to least used
 *  (valid according to the LibreOffice spelling dictionary, LGPL). Definitions are looked up, never written by a model. */
final class Palabras {
 static final String DICTIONARY="palabras/diccionario.txt",SPELLING="palabras/ortografia.txt",SOURCE="Fuente: Wikcionario en español (CC BY-SA 4.0), copia guardada en la app.";
 static final class Entry{final String word,kind;final List<String> meanings=new ArrayList<>();Entry(String w,String k){word=w;kind=k;}}
 private static byte[] text;private static int[] starts;private static Map<String,Integer> rank;private static String[] lemma;
 static synchronized void loadDictionary(InputStream in)throws IOException{ByteArrayOutputStream out=new ByteArrayOutputStream(7000000);byte[] b=new byte[65536];int n;while((n=in.read(b))>0){out.write(b,0,n);if(out.size()>24000000)throw new IOException("Diccionario demasiado grande");}byte[] all=out.toByteArray();int lines=0;for(byte x:all)if(x=='\n')lines++;int[] at=new int[lines];int k=0,from=0;for(int i=0;i<all.length;i++)if(all[i]=='\n'){at[k++]=from;from=i+1;}text=all;starts=at;}
 static synchronized void loadSpelling(InputStream in)throws IOException{Map<String,Integer> r=new HashMap<>(300000);List<String> l=new ArrayList<>(130000);try(BufferedReader reader=new BufferedReader(new InputStreamReader(in,"UTF-8"),65536)){String s;while((s=reader.readLine())!=null){int tab=s.indexOf('\t');String w=tab<0?s:s.substring(0,tab);if(w.isEmpty()||r.size()>400000)continue;r.put(w,l.size());l.add(tab<0?null:s.substring(tab+1));}}lemma=l.toArray(new String[0]);rank=r;}
 static synchronized boolean ready(Context c){try{if(text==null&&c!=null)try(InputStream in=c.getAssets().open(DICTIONARY)){loadDictionary(in);}if(rank==null&&c!=null)try(InputStream in=c.getAssets().open(SPELLING)){loadSpelling(in);}}catch(Exception e){return false;}catch(OutOfMemoryError e){text=null;starts=null;rank=null;lemma=null;return false;}return text!=null&&rank!=null;}
 static int entries(){return starts==null?0:starts.length;}static int forms(){return rank==null?0:rank.size();}
 static String plain(String s){String t=java.text.Normalizer.normalize(s.toLowerCase(Locale.ROOT).replace("ñ","\u0001"),java.text.Normalizer.Form.NFD).replaceAll("\\p{M}","").replace("\u0001","ñ");return t;}
 /** The order of the dictionary file: small letters, no accents, ñ as n. */
 static String key(String s){return java.text.Normalizer.normalize(s.toLowerCase(Locale.ROOT),java.text.Normalizer.Form.NFD).replaceAll("\\p{Mn}","");}
 private static String line(int i){int end=i+1<starts.length?starts[i+1]-1:text.length-1;try{return new String(text,starts[i],end-starts[i],"UTF-8");}catch(UnsupportedEncodingException e){throw new IllegalStateException(e);}}
 private static String head(int i){int at=starts[i],end=at;while(text[end]!='\t'&&text[end]!='\n')end++;try{return new String(text,at,end-at,"UTF-8");}catch(UnsupportedEncodingException e){throw new IllegalStateException(e);}}
 /** Every entry whose word is the given one apart from capitals and accents; the ones written exactly as asked come first. */
 static List<Entry> define(String word){List<Entry> out=new ArrayList<>();if(text==null||word==null)return out;String asked=word.trim(),key=key(asked);if(key.isEmpty())return out;int lo=0,hi=starts.length-1;
  while(lo<hi){int mid=(lo+hi)>>>1;if(key(head(mid)).compareTo(key)<0)lo=mid+1;else hi=mid;}
  for(int i=lo;i<starts.length&&out.size()<6&&key(head(i)).equals(key);i++){String[] p=line(i).split("\t");if(p.length<3)continue;Entry e=new Entry(p[0],p[1]);for(int k=2;k<p.length;k++)e.meanings.add(p[k]);if(p[0].equalsIgnoreCase(asked))out.add(0,e);else out.add(e);}
  List<Entry> exact=new ArrayList<>();for(Entry e:out)if(e.word.equalsIgnoreCase(asked))exact.add(e);return exact.isEmpty()?out:exact;}
 static boolean known(String form){return rank!=null&&form!=null&&rank.containsKey(form.toLowerCase(Locale.ROOT));}
 /** The word a form belongs to («corriendo» → «correr»); the form itself when it is already one, null when unknown. */
 static String lemma(String form){if(rank==null||form==null)return null;Integer i=rank.get(form.toLowerCase(Locale.ROOT));return i==null?null:lemma[i]==null?form.toLowerCase(Locale.ROOT):lemma[i];}
 static final String LETTERS="abcdefghijklmnopqrstuvwxyzáéíóúüñ";static final String[] ALIKE={"bv","sczx","gj","yi","kcq","mn","rl","aá","eé","ií","oó","uúü","nñ"};
 static boolean alike(char a,char b){for(String g:ALIKE)if(g.indexOf(a)>=0&&g.indexOf(b)>=0)return true;return false;}
 /** The valid word most likely meant by a misspelt one: one slip away (a letter missing, extra, changed or swapped), or two for long words.
  *  A missing accent or letters that sound alike (b/v, s/c/z, g/j, h) count as the smallest slips; among equals, the most used word wins. Null when nothing is close. */
 static String suggest(String wrong){if(rank==null||wrong==null)return null;String w=wrong.toLowerCase(Locale.ROOT);if(w.length()<2||w.length()>24||!w.matches("["+LETTERS+"]+"))return null;if(rank.containsKey(w))return w;
  Map<String,Double> first=edits(w);String best=pick(first);if(best!=null||w.length()<5)return best;
  Map<String,Double> second=new HashMap<>();int budget=0;for(Map.Entry<String,Double> e:first.entrySet()){if(++budget>1500)break;for(Map.Entry<String,Double> f:edits(e.getKey()).entrySet())if(rank.containsKey(f.getKey())){double cost=e.getValue()*f.getValue()*40;Double old=second.get(f.getKey());if(old==null||cost<old)second.put(f.getKey(),cost);}}
  return pick(second);}
 private static String pick(Map<String,Double> candidates){String best=null;double top=0;for(Map.Entry<String,Double> e:candidates.entrySet()){Integer r=rank.get(e.getKey());if(r==null)continue;double score=(r+50.0)*e.getValue();if(best==null||score<top){best=e.getKey();top=score;}}return best;}
 /** Every string one slip away, with how big the slip is (smaller is likelier). */
 private static Map<String,Double> edits(String w){Map<String,Double> out=new HashMap<>();int n=w.length();
  for(int i=0;i<n;i++){String cut=w.substring(0,i)+w.substring(i+1);put(out,cut,w.charAt(i)=='h'||i>0&&w.charAt(i)==w.charAt(i-1)?.05:1);}
  for(int i=0;i+1<n;i++)put(out,w.substring(0,i)+w.charAt(i+1)+w.charAt(i)+w.substring(i+2),.5);
  for(int i=0;i<n;i++){char old=w.charAt(i);for(int k=0;k<LETTERS.length();k++){char ch=LETTERS.charAt(k);if(ch==old)continue;boolean accent=plain(String.valueOf(ch)).equals(plain(String.valueOf(old)))&&ch!='ñ'&&old!='ñ';put(out,w.substring(0,i)+ch+w.substring(i+1),accent?.002:alike(old,ch)?.05:1);}}
  for(int i=0;i<=n;i++)for(int k=0;k<LETTERS.length();k++){char ch=LETTERS.charAt(k);put(out,w.substring(0,i)+ch+w.substring(i),ch=='h'||i>0&&w.charAt(i-1)==ch?.05:1);}
  return out;}
 private static void put(Map<String,Double> m,String s,double cost){Double old=m.get(s);if(old==null||cost<old)m.put(s,cost);}
 static final class Fix{final String text;final List<String[]> changes=new ArrayList<>();final List<String> unknown=new ArrayList<>();Fix(String t){text=t;}}
 /** The text with each misspelt word replaced by its suggestion. Words with capitals inside a sentence (names), with digits, or with nothing close are left as they are. */
 static Fix correct(String original){StringBuilder out=new StringBuilder();Matcher m=Pattern.compile("[\\p{L}]+").matcher(original);int last=0;List<String[]> changes=new ArrayList<>();List<String> unknown=new ArrayList<>();
  while(m.find()){out.append(original,last,m.start());last=m.end();String w=m.group(),low=w.toLowerCase(Locale.ROOT);boolean start=m.start()==0||original.substring(0,m.start()).matches("(?s).*[.!?¿¡:\\n]\\s*[\"«“(]?");boolean name=Character.isUpperCase(w.charAt(0))&&!start,glued=m.start()>0&&Character.isDigit(original.charAt(m.start()-1))||m.end()<original.length()&&Character.isDigit(original.charAt(m.end()));
   if(w.length()<2||known(low)||name||glued||w.equals(w.toUpperCase(Locale.ROOT))&&w.length()>1){out.append(w);continue;}
   String s=suggest(low);if(s==null){out.append(w);if(!unknown.contains(w))unknown.add(w);continue;}String fixed=Character.isUpperCase(w.charAt(0))?Character.toUpperCase(s.charAt(0))+s.substring(1):s;out.append(fixed);changes.add(new String[]{w,fixed});}
  out.append(original.substring(last));Fix f=new Fix(out.toString());f.changes.addAll(changes);f.unknown.addAll(unknown);return f;}
 static String show(List<Entry> found){StringBuilder s=new StringBuilder();int shown=0;for(Entry e:found){if(shown==3)break;if(s.length()>0)s.append("\n\n");s.append("«").append(e.word).append("» (").append(e.kind).append("):");if(e.meanings.size()==1)s.append(' ').append(e.meanings.get(0));else for(int i=0;i<e.meanings.size();i++)s.append("\n").append(i+1).append(". ").append(e.meanings.get(i));shown++;}return s.toString();}
 static final Pattern MEANING=Pattern.compile("^(?:che |por favor |y |decime |me decis |sabes |explicame )*(?:que significa|que quiere decir|que significado tiene|cual es el significado de|significado de|definicion de|cual es la definicion de|defini|define|definime|defineme|definir|busca en el diccionario|buscame en el diccionario|diccionario)(?: la palabra| el termino| la expresion| el verbo| el adjetivo)?:? (.+?)(?: en el diccionario| segun el diccionario)?$");
 static final Pattern SPELL=Pattern.compile("^(?:che |por favor )*(?:como se escribe|como se deletrea|esta bien escrito|esta bien escrita|se escribe asi|se escribe|se dice|lleva tilde|lleva acento)(?: la palabra)?:? (.+?)$");
 static final Pattern CORRECT=Pattern.compile("(?is)^\\s*(?:che |por favor )*(?:correg[ií](?:me)?|corrige(?:me)?|revis[aá](?:me)?|arregl[aá](?:me)?)(?: la ortograf[ií]a| las faltas| los errores)?(?: de| en)?(?: esto| este texto| esta frase| esta oraci[oó]n| lo siguiente)?\\s*:\\s*(.+)$");
 /** The last one to three words of the request as typed (to keep their accents), or the plain ones when they cannot be matched. */
 static String typed(String message,String plainTail){String[] want=plainTail.split(" "),have=message.trim().replaceAll("[¿?¡!.\"«»“”:]+"," ").trim().split("\\s+");if(have.length<want.length)return plainTail;StringBuilder s=new StringBuilder();for(int i=0;i<want.length;i++){String h=have[have.length-want.length+i];if(!Knowledge.normalize(h).replaceAll("[^a-z0-9]","").equals(want[i]))return plainTail;if(s.length()>0)s.append(' ');s.append(h);}return s.toString();}
 /** Dictionary and spelling answers; null when the message asks for neither or the word is not in the files (so the usual search can try). */
 static String reply(Context c,String message){
  Matcher fix=CORRECT.matcher(message);if(fix.matches()){if(!ready(c))return null;String original=fix.group(1).trim();if(original.length()>2000)return "Ese texto es muy largo para corregirlo de una vez: pasámelo en partes de hasta 2000 letras.";Fix f=correct(original);StringBuilder s=new StringBuilder();if(f.changes.isEmpty())s.append("No encontré faltas de ortografía en ese texto.");else{s.append("Texto corregido:\n").append(f.text).append("\n\nCambios: ");for(int i=0;i<f.changes.size();i++)s.append(i>0?", ":"").append(f.changes.get(i)[0]).append(" → ").append(f.changes.get(i)[1]);s.append('.');}if(!f.unknown.isEmpty())s.append("\nNo conozco estas palabras y las dejé como estaban: ").append(join(f.unknown)).append('.');return s.append("\n\nReviso palabra por palabra contra una lista de palabras válidas; no miro la gramática ni el sentido, así que «el casa» o «a ver/haber» se me pasan.").toString();}
  String q=ChatLanguage.normalize(message);if(q.length()>90)return null;Matcher m=SPELL.matcher(q);
  if(m.matches()){String tail=m.group(1).replaceAll("^(?:la palabra |el termino )","");if(tail.split(" ").length>3||!ready(c))return null;String[] options=tail.split(" o ");if(options.length==2&&!options[0].contains(" ")&&!options[1].contains(" ")){String a=typed(message.replaceAll("(?i) o "+Pattern.quote(options[1])+".*$",""),options[0]),b=typed(message,options[1]);boolean ka=known(a),kb=known(b);if(ka&&kb)return "Las dos existen: «"+a.toLowerCase(Locale.ROOT)+"» y «"+b.toLowerCase(Locale.ROOT)+"» son palabras distintas.";if(ka||kb)return "Se escribe «"+(ka?a:b).toLowerCase(Locale.ROOT)+"».";}
   if(tail.contains(" "))return null;String w=typed(message,tail).toLowerCase(Locale.ROOT);if(known(w)){String other=accented(w);return "«"+w+"» está bien escrito."+(other==null?"":" También existe «"+other+"», que es otra palabra.");}String s=suggest(w);return s==null?"No conozco «"+w+"» ni encontré una palabra parecida en mi lista.":"Se escribe «"+s+"»."+(plain(s).equals(plain(w))?" (Lleva tilde.)":"");}
  m=MEANING.matcher(q);if(!m.matches())return null;String tail=m.group(1).replaceAll("^(?:la palabra |el termino |de |del )","").trim();if(tail.isEmpty()||tail.split(" ").length>3||!ready(c))return null;String word=typed(message,tail);
  List<Entry> found=define(word);if(!found.isEmpty())return show(found)+"\n\n"+SOURCE;
  if(!tail.contains(" ")){String base=lemma(word);if(base!=null&&!base.equalsIgnoreCase(word)){found=define(base);if(!found.isEmpty())return "«"+word.toLowerCase(Locale.ROOT)+"» es una forma de «"+base+"».\n\n"+show(found)+"\n\n"+SOURCE;}
   String s=known(word)?null:suggest(plain(word));if(s!=null){found=define(s);if(found.isEmpty()&&lemma(s)!=null)found=define(lemma(s));if(!found.isEmpty())return "No tengo «"+word.toLowerCase(Locale.ROOT)+"»; creo que quisiste escribir «"+s+"».\n\n"+show(found)+"\n\n"+SOURCE;}}
  return null;}
 /** Another valid word that differs from this one only in its accents («esta» → «está»), or null. */
 static String accented(String w){String best=null;int top=Integer.MAX_VALUE;for(Map.Entry<String,Double> e:edits(w).entrySet())if(e.getValue()<.01){Integer r=rank.get(e.getKey());if(r!=null&&r<top){best=e.getKey();top=r;}}return best;}
 static String join(List<String> words){StringBuilder s=new StringBuilder();for(String w:words){if(s.length()>0)s.append(", ");s.append(w);}return s.toString();}
}
