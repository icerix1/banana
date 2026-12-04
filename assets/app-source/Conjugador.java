package com.bananalab.lite;
import android.content.Context;
import java.util.*;import java.util.regex.*;
/** Spanish verb forms by written rules: the three regular patterns, spelling changes (saqué, empecé, conozco, construyo, leyó), vowel changes
 *  (pienso, duermo, pido) and a table of the irregular verbs everyone uses. Which vowel change a verb has is not guessed: it is looked up in the
 *  list of valid forms of the spelling file («piensa» is there as a form of «pensar»). It is not a model and it is not a table copied from anywhere. */
final class Conjugador {
 static final String[] PERSONS={"yo","tú","vos","él/ella/usted","nosotros","vosotros","ellos/ustedes"};
 static final String[] TENSES={"presente","pretérito","imperfecto","futuro","condicional","subjuntivo presente","subjuntivo imperfecto","imperativo"};
 static final int YO=0,TU=1,VOS=2,EL=3,NOS=4,VOSOTROS=5,ELLOS=6;
 static final String[][][] ENDINGS={
  {{"o","as","ás","a","amos","áis","an"},{"o","es","és","e","emos","éis","en"},{"o","es","ís","e","imos","ís","en"}},
  {{"é","aste","aste","ó","amos","asteis","aron"},{"í","iste","iste","ió","imos","isteis","ieron"},{"í","iste","iste","ió","imos","isteis","ieron"}},
  {{"aba","abas","abas","aba","ábamos","abais","aban"},{"ía","ías","ías","ía","íamos","íais","ían"},{"ía","ías","ías","ía","íamos","íais","ían"}},
  {{"é","ás","ás","á","emos","éis","án"}},{{"ía","ías","ías","ía","íamos","íais","ían"}},
  {{"e","es","es","e","emos","éis","en"},{"a","as","as","a","amos","áis","an"},{"a","as","as","a","amos","áis","an"}}};
 static final String[] STRONG={"e","iste","iste","o","imos","isteis","ieron"};
 static final Map<String,String> PAST=new HashMap<>(),FUTURE=new HashMap<>(),FIRST=new HashMap<>(),PARTICIPLE=new HashMap<>(),ORDER=new HashMap<>(),CHANGE=new HashMap<>();
 static final Map<String,String[][]> WHOLE=new HashMap<>();
 static void pairs(Map<String,String> m,String... kv){for(int i=0;i<kv.length;i+=2)m.put(kv[i],kv[i+1]);}
 static{
  pairs(PAST,"tener","tuv","estar","estuv","andar","anduv","poder","pud","poner","pus","saber","sup","caber","cup","haber","hub","hacer","hic","querer","quis","venir","vin","decir","dij","traer","traj","ducir","duj");
  pairs(FUTURE,"tener","tendr","poner","pondr","venir","vendr","salir","saldr","valer","valdr","poder","podr","saber","sabr","caber","cabr","haber","habr","querer","querr","hacer","har","decir","dir");
  pairs(FIRST,"tener","tengo","poner","pongo","venir","vengo","salir","salgo","valer","valgo","hacer","hago","decir","digo","traer","traigo","caer","caigo","oír","oigo","caber","quepo");
  pairs(PARTICIPLE,"hacer","hecho","decir","dicho","ver","visto","poner","puesto","escribir","escrito","abrir","abierto","volver","vuelto","morir","muerto","romper","roto","cubrir","cubierto","resolver","resuelto","describir","descrito","descubrir","descubierto","devolver","devuelto","envolver","envuelto","inscribir","inscrito","suscribir","suscrito","absolver","absuelto","disolver","disuelto");
  pairs(ORDER,"tener","ten","poner","pon","venir","ven","salir","sal","hacer","haz","decir","di","ser","sé","ir","ve","valer","vale");
  pairs(CHANGE,"tener","ie","venir","ie","querer","ie","poder","ue","decir","i","jugar","ue","oler","hue","errar","ye","vestir","i","mentir","ie","sentir","ie","consentir","ie","presentir","ie","desmentir","ie","revestir","i","desvestir","i","contender","ie","cocer","ue");
  WHOLE.put("ser",new String[][]{{"soy","eres","sos","es","somos","sois","son"},{"fui","fuiste","fuiste","fue","fuimos","fuisteis","fueron"},{"era","eras","eras","era","éramos","erais","eran"},null,null,{"sea","seas","seas","sea","seamos","seáis","sean"}});
  WHOLE.put("ir",new String[][]{{"voy","vas","vas","va","vamos","vais","van"},{"fui","fuiste","fuiste","fue","fuimos","fuisteis","fueron"},{"iba","ibas","ibas","iba","íbamos","ibais","iban"},null,null,{"vaya","vayas","vayas","vaya","vayamos","vayáis","vayan"}});
  WHOLE.put("estar",new String[][]{{"estoy","estás","estás","está","estamos","estáis","están"},null,null,null,null,{"esté","estés","estés","esté","estemos","estéis","estén"}});
  WHOLE.put("haber",new String[][]{{"he","has","has","ha","hemos","habéis","han"},null,null,null,null,{"haya","hayas","hayas","haya","hayamos","hayáis","hayan"}});
  WHOLE.put("dar",new String[][]{{"doy","das","das","da","damos","dais","dan"},{"di","diste","diste","dio","dimos","disteis","dieron"},null,null,null,{"dé","des","des","dé","demos","deis","den"}});
  WHOLE.put("ver",new String[][]{{"veo","ves","ves","ve","vemos","veis","ven"},{"vi","viste","viste","vio","vimos","visteis","vieron"},{"veía","veías","veías","veía","veíamos","veíais","veían"},null,null,{"vea","veas","veas","vea","veamos","veáis","vean"}});
  WHOLE.put("saber",new String[][]{{"sé","sabes","sabés","sabe","sabemos","sabéis","saben"},null,null,null,null,{"sepa","sepas","sepas","sepa","sepamos","sepáis","sepan"}});
  WHOLE.put("oír",new String[][]{{"oigo","oyes","oís","oye","oímos","oís","oyen"},null,null,null,null,null});
  WHOLE.put("reír",new String[][]{{"río","ríes","reís","ríe","reímos","reís","ríen"},{"reí","reíste","reíste","rio","reímos","reísteis","rieron"},null,null,null,{"ría","rías","rías","ría","riamos","riais","rían"}});
  WHOLE.put("caber",new String[][]{{"quepo","cabes","cabés","cabe","cabemos","cabéis","caben"},null,null,null,null,null});
 }
 /** Irregular verbs whose compounds follow them («mantener» like «tener»). Longest first. */
 static final String[] BASES={"tener","poner","venir","hacer","decir","traer","salir","valer","caer","querer","poder","saber","caber","haber","estar","andar","reír","oír","ducir","dar","ser","ver","ir"};
 static final Set<String> ALONE=new HashSet<>(Arrays.asList("ser","ir","dar","ver","estar","andar","poder","saber","haber","querer","caber","abrir","volver","valer","oír"));
 static String bare(String s){return s.replace('á','a').replace('é','e').replace('í','i').replace('ó','o').replace('ú','u');}
 static boolean vowel(char c){return "aeiouáéíóúü".indexOf(c)>=0;}
 /** True when the spelling list has this form as a form of the verb. Without the list nothing is confirmed. */
 static boolean seen(String form,String verb){if(!Palabras.known(form))return false;String l=Palabras.lemma(form);return l!=null&&l.equals(verb);}
 /** The vowel change of the stem in the stressed forms: "", "ie", "ue", "i", "í" or "ú" (envío, actúo). */
 static String change(String verb,String stem,int group,String base){
  if(CHANGE.containsKey(verb))return CHANGE.get(verb);if(base!=null&&CHANGE.containsKey(base))return CHANGE.get(base);int at=last(stem);if(at<0)return "";char v=stem.charAt(at);String end=ENDINGS[0][group][EL];
  List<String> tries=new ArrayList<>();if(v=='e'){tries.add("ie");if(group==2)tries.add("i");}else if(v=='o')tries.add("ue");else if(v=='u'){tries.add("ú");if(group==0)tries.add("ue");}else if(v=='i'){tries.add("í");if(group==2)tries.add("ie");}
  String regular=soft(stem,end,group);for(String t:tries)if(seen(soft(swap(stem,at,t),end,group),verb))return t;if(seen(regular,verb)||Palabras.known(regular))return "";for(String t:tries)if(Palabras.known(soft(swap(stem,at,t),end,group)))return t;return "";}
 static String swap(String stem,int at,String with){String out=stem.substring(0,at)+with+stem.substring(at+1);if(at==0&&with.equals("ue"))out="h"+out;if(at==0&&with.equals("ie"))out="y"+out.substring(1);if(with.equals("ue")&&at>0&&stem.charAt(at-1)=='g')out=stem.substring(0,at)+"üe"+stem.substring(at+1);return out;}
 static int last(String stem){int from=stem.length()-1;if(stem.endsWith("gu")||stem.endsWith("qu"))from--;for(int i=from;i>=0;i--)if(vowel(stem.charAt(i)))return i;return -1;}
 /** Stem plus ending with the spelling Spanish asks for: sacar → saqué, pagar → pagué, empezar → empecé, coger → cojo, vencer → venzo, seguir → sigo. */
 static String soft(String stem,String ending,int group){if(stem.isEmpty()||ending.isEmpty())return stem+ending;char first=bare(ending).charAt(0);
  if(group==0&&first=='e'){if(stem.endsWith("c"))return stem.substring(0,stem.length()-1)+"qu"+ending;if(stem.endsWith("gu"))return stem.substring(0,stem.length()-1)+"ü"+ending;if(stem.endsWith("g"))return stem+"u"+ending;if(stem.endsWith("z"))return stem.substring(0,stem.length()-1)+"c"+ending;}
  if(group>0&&(first=='o'||first=='a')){if(stem.endsWith("gu"))return stem.substring(0,stem.length()-1)+ending;if(stem.endsWith("qu"))return stem.substring(0,stem.length()-2)+"c"+ending;if(stem.endsWith("g"))return stem.substring(0,stem.length()-1)+"j"+ending;if(stem.endsWith("c")&&stem.length()>1)return stem.substring(0,stem.length()-1)+(vowel(stem.charAt(stem.length()-2))?"zc":"z")+ending;}
  return stem+ending;}
 static final class Table{String verb,gerund,participle;final String[][] forms=new String[8][7];boolean listed;}
 static final Set<String> PLAIN_C=new HashSet<>(Arrays.asList("mecer","cocer","escocer","recocer","hacer","decir"));
 /** Every form of the verb, or null when the word is not an infinitive. */
 static Table conjugate(String infinitive){
  String verb=infinitive.toLowerCase(Locale.ROOT).trim();if(verb.endsWith("se")&&verb.length()>4)verb=verb.substring(0,verb.length()-2);if(!verb.matches("[a-záéíóúüñ]{2,24}")||!verb.matches(".*(?:ar|er|ir|ír)$"))return null;
  String base=null,prefix="";for(String b:BASES)if(verb.equals(b)||verb.endsWith(b)&&!ALONE.contains(b)&&verb.length()-b.length()>=1&&(b.equals("ducir")||Palabras.forms()==0||Palabras.known(verb))){base=b;prefix=verb.substring(0,verb.length()-b.length());break;}
  if(base!=null&&!prefix.isEmpty()&&!base.equals("ducir")){Table inner=conjugate(base);Table t=new Table();t.verb=verb;for(int i=0;i<8;i++)for(int k=0;k<7;k++)if(inner.forms[i][k]!=null)t.forms[i][k]=prefix+inner.forms[i][k];t.gerund=prefix+inner.gerund;t.participle=prefix+inner.participle;
   String order=t.forms[7][TU];if(order!=null&&order.matches(".*(?:ten|pon|ven)$"))t.forms[7][TU]=order.substring(0,order.length()-2)+(order.endsWith("ten")?"én":order.endsWith("pon")?"ón":"én");if(base.equals("decir")){t.forms[7][TU]=prefix+"dice";t.forms[3]=null;t.forms[4]=null;String[] f=new String[7],c=new String[7];for(int k=0;k<7;k++){f[k]=verb+ENDINGS[3][0][k];c[k]=verb+ENDINGS[4][0][k];}t.forms[3]=f;t.forms[4]=c;t.participle=prefix+"dicho";}t.listed=Palabras.known(verb);return t;}
  if(verb.equals("satisfacer")){Table inner=conjugate("hacer"),t=new Table();t.verb=verb;for(int i=0;i<8;i++)for(int k=0;k<7;k++)if(inner.forms[i][k]!=null)t.forms[i][k]="satisf"+inner.forms[i][k].substring(1);t.gerund="satisfaciendo";t.participle="satisfecho";t.listed=true;return t;}
  int group=verb.endsWith("ar")?0:verb.endsWith("er")?1:2;String stem=verb.substring(0,verb.length()-2),inf=bare(verb);Table t=new Table();t.verb=verb;t.listed=Palabras.known(verb);
  String[][] whole=WHOLE.get(verb);String change=whole!=null&&whole[0]!=null?"":change(verb,stem,group,base);int at=last(stem);
  boolean uir=group==2&&stem.endsWith("u")&&!stem.endsWith("gu")&&!stem.endsWith("qu"),open=group>0&&at==stem.length()-1&&at>=0&&"aeo".indexOf(stem.charAt(at))>=0,soften=group>0&&(stem.endsWith("ñ")||stem.endsWith("ll"));
  String strong=change.isEmpty()?stem:swap(stem,at,change);if(change.equals("ye"))strong="y"+stem;
  String narrow=stem;if(group==2&&at>=0&&(change.equals("ie")||change.equals("i")||change.equals("ue"))){char v=stem.charAt(at);if(v=='e')narrow=stem.substring(0,at)+"i"+stem.substring(at+1);else if(v=='o')narrow=stem.substring(0,at)+"u"+stem.substring(at+1);}
  // presente
  String[] now=new String[7];for(int k=0;k<7;k++){boolean stressed=k==YO||k==TU||k==EL||k==ELLOS;String s=stressed?strong:stem,e=ENDINGS[0][group][k];if(uir&&stressed)s=stem+"y";if(PLAIN_C.contains(verb)&&k==YO)now[k]=s.substring(0,s.length()-1)+"z"+e;else now[k]=soft(s,e,group);if(open&&group==2&&(k==NOS))now[k]=stem+"ímos";}
  String first=base!=null?FIRST.get(base):null;if(first!=null)now[YO]=first;if(whole!=null&&whole[0]!=null)now=whole[0].clone();t.forms[0]=now;
  // pretérito
  String[] past=new String[7];String strongPast=base!=null?PAST.get(base):null;
  if(strongPast!=null){String s=base.equals("ducir")?stem.substring(0,stem.length()-1)+"j":strongPast;for(int k=0;k<7;k++){String e=STRONG[k];if(s.endsWith("j")&&k==ELLOS)e="eron";past[k]=s+e;}if(base.equals("hacer"))past[EL]="hizo";}
  else for(int k=0;k<7;k++){String e=ENDINGS[1][group][k],s=stem;boolean third=k==EL||k==ELLOS;if(third&&group==2)s=narrow;if(third&&(uir||open)){e=k==EL?"yó":"yeron";}else if(third&&soften)e=k==EL?"ó":"eron";else if(open&&(k==TU||k==VOS||k==NOS||k==VOSOTROS))e=e.replaceFirst("^i","í");past[k]=soft(s,e,group);}
  if(whole!=null&&whole[1]!=null)past=whole[1].clone();t.forms[1]=past;
  // imperfecto, futuro, condicional
  String[] was=new String[7];for(int k=0;k<7;k++)was[k]=stem+ENDINGS[2][group][k];if(whole!=null&&whole[2]!=null)was=whole[2].clone();t.forms[2]=was;
  String ahead=base!=null&&FUTURE.containsKey(base)?FUTURE.get(base):inf;String[] will=new String[7],would=new String[7];for(int k=0;k<7;k++){will[k]=ahead+ENDINGS[3][0][k];would[k]=ahead+ENDINGS[4][0][k];}t.forms[3]=will;t.forms[4]=would;
  // subjuntivo presente: del «yo» cuando es irregular (tengo → tenga), si no de la raíz con su cambio
  String[] may=new String[7];String yo=now[YO];boolean fromFirst=first!=null||uir||group>0&&yo.endsWith("zco")||yo.endsWith("go")&&!stem.endsWith("g")&&!stem.endsWith("gu");
  for(int k=0;k<7;k++){String e=ENDINGS[5][group][k];boolean stressed=k==YO||k==TU||k==VOS||k==EL||k==ELLOS;if(fromFirst)may[k]=yo.substring(0,yo.length()-1)+e;else{String s=stressed?strong:(group==2?narrow:stem);may[k]=soft(s,e,group);if(group>0&&PLAIN_C.contains(verb))may[k]=s.substring(0,s.length()-1)+"z"+e;}}
  if(whole!=null&&whole[5]!=null)may=whole[5].clone();t.forms[5]=may;
  // subjuntivo imperfecto: de «ellos» del pretérito
  String they=past[ELLOS],root=they.substring(0,they.length()-3);String[] might=new String[7];String[] ra={"ra","ras","ras","ra","ramos","rais","ran"};for(int k=0;k<7;k++){String r=root;if(k==NOS){int v=-1;for(int i=r.length()-1;i>=0;i--)if(vowel(r.charAt(i))){v=i;break;}if(v>=0)r=r.substring(0,v)+"áéíóú".charAt("aeiou".indexOf(bare(r.substring(v,v+1)).charAt(0)))+r.substring(v+1);}might[k]=r+ra[k];}t.forms[6]=might;
  // imperativo
  String[] order=new String[7];order[TU]=base!=null&&ORDER.containsKey(base)?ORDER.get(base):now[EL];order[VOS]=verb.equals("ir")?"andá":stem+(group==0?"á":group==1?"é":"í");order[EL]=may[EL];order[NOS]=may[NOS];order[VOSOTROS]=inf.substring(0,inf.length()-1)+"d";order[ELLOS]=may[ELLOS];if(verb.equals("ir")){order[NOS]="vamos";order[VOSOTROS]="id";}if(verb.equals("haber"))order=new String[7];t.forms[7]=order;
  t.gerund=verb.equals("ir")?"yendo":verb.equals("poder")?"pudiendo":verb.equals("reír")?"riendo":verb.equals("decir")?"diciendo":verb.equals("venir")?"viniendo":group==0?stem+"ando":(uir||open)?stem+"yendo":soften?narrow+"endo":narrow+"iendo";
  String done=base!=null?PARTICIPLE.get(base):PARTICIPLE.get(verb);if(done==null)for(String b:new String[]{"escribir","cubrir","abrir","volver","solver"})if(verb.endsWith(b)&&PARTICIPLE.containsKey(b.equals("solver")?"resolver":b)){String p=PARTICIPLE.get(b.equals("solver")?"resolver":b);done=verb.substring(0,verb.length()-b.length())+(b.equals("solver")?"suelto":p);}
  t.participle=done!=null?done:group==0?stem+"ado":open?stem+"ído":stem+"ido";return t;}
 static final Pattern ASK=Pattern.compile("^(?:che |por favor |y |decime |sabes )*(?:conjuga|conjugame|conjugar|como se conjuga|como conjugo|conjugacion de|conjugacion del)(?: el)?(?: verbo)? ([a-z]+)(?: en(?: el)?(?: tiempo)? (.+))?$"),OF=Pattern.compile("^(?:che |por favor |y |decime |cual es el |cual es la )*(presente|pasado|preterito|futuro|imperfecto|condicional|subjuntivo|imperativo|gerundio|participio)(?: de| del)(?: verbo)? ([a-z]+)$");
 static String row(Table t,int tense){StringBuilder s=new StringBuilder(TENSES[tense].substring(0,1).toUpperCase(Locale.ROOT)+TENSES[tense].substring(1)+": ");int[] order={YO,VOS,TU,EL,NOS,ELLOS,VOSOTROS};boolean any=false;for(int k:order){String f=t.forms[tense][k];if(f==null)continue;if(any)s.append(" · ");any=true;s.append(tense==7?f+" ("+PERSONS[k].replace("él/ella/usted","usted").replace("ellos/ustedes","ustedes")+")":PERSONS[k]+" "+f);}return any?s.toString():null;}
 /** null when the message does not ask for a conjugation or the word is not a verb it can recognise. */
 static String reply(Context c,String message){
  String q=ChatLanguage.normalize(message).replaceAll("[?!.]+$","").trim();if(q.length()>80)return null;String word,when=null;Matcher m=ASK.matcher(q);if(m.matches()){word=m.group(1);when=m.group(2);}else{m=OF.matcher(q);if(!m.matches())return null;word=m.group(2);when=m.group(1);}
  Palabras.ready(c);String verb=Palabras.typed(message.replaceAll("(?i)\\s+en\\s+(?:el\\s+)?(?:tiempo\\s+)?[\\p{L} ]+$",""),word).toLowerCase(Locale.ROOT);if(!Knowledge.normalize(verb).replaceAll("[^a-z]","").equals(word))verb=word;
  if(!verb.matches(".*(?:ar|er|ir|ír)(?:se)?$")){String base=Palabras.lemma(verb);if(base==null||!base.matches(".*(?:ar|er|ir|ír)$"))return "«"+verb+"» no es un verbo en infinitivo (terminado en -ar, -er o -ir). Decime el verbo así: «conjugá cantar».";verb=base;}
  if(Palabras.forms()>0&&!Palabras.known(verb)){String fixed=Palabras.suggest(verb);if(fixed!=null&&Palabras.plain(fixed).equals(Palabras.plain(verb)))verb=fixed;}
  Table t=conjugate(verb);if(t==null)return null;List<Integer> show=new ArrayList<>();boolean extra=false;
  if(when==null){show.addAll(Arrays.asList(0,1,3));extra=true;}else if(when.startsWith("presente")&&when.contains("subjuntivo"))show.add(5);else if(when.startsWith("presente"))show.add(0);else if(when.contains("imperfecto")&&when.contains("subjuntivo"))show.add(6);else if(when.contains("imperfecto"))show.add(2);else if(when.startsWith("pasado")||when.startsWith("preterito")){show.add(1);show.add(2);}else if(when.startsWith("futuro"))show.add(3);else if(when.startsWith("condicional")||when.startsWith("potencial"))show.add(4);else if(when.startsWith("subjuntivo")){show.add(5);show.add(6);}else if(when.startsWith("imperativo"))show.add(7);else if(when.startsWith("gerundio")||when.startsWith("participio"))extra=true;else if(when.startsWith("todo")){for(int i=0;i<8;i++)show.add(i);extra=true;}else{show.addAll(Arrays.asList(0,1,3));extra=true;}
  StringBuilder s=new StringBuilder("Verbo «"+t.verb+"»");for(int tense:show){String r=row(t,tense);if(r!=null)s.append("\n\n").append(r);}if(extra)s.append("\n\nGerundio: ").append(t.gerund).append(" · Participio: ").append(t.participle);
  if(when==null)s.append("\n\nPedime otro tiempo si querés: imperfecto, condicional, subjuntivo, imperativo o «en todos los tiempos».");
  s.append("\n\nLo armo con reglas escritas de conjugación, no lo saco de una tabla.");if(Palabras.forms()>0&&!t.listed)s.append(" No encontré «"+t.verb+"» en mi lista de palabras: lo conjugué como verbo regular y puede estar mal.");return s.toString();}
}
