package com.bananalab.lite;
import java.util.*;import java.util.regex.*;
/** Dates worked out with the calendar of the phone, never guessed by a model: today, the day of the week of a date,
 *  days between two dates, a date some days from now, leap years and ages. */
final class LocalDates {
 /** Fixed "now" for the checks; below zero means the clock of the device. */
 static long now=-1;static TimeZone zone=null;
 static final String[] DAYS={"domingo","lunes","martes","miércoles","jueves","viernes","sábado"},MONTHS={"enero","febrero","marzo","abril","mayo","junio","julio","agosto","septiembre","octubre","noviembre","diciembre"};
 static final String MONTH="enero|febrero|marzo|abril|mayo|junio|julio|agosto|septiembre|setiembre|octubre|noviembre|diciembre",DATE="(?:el |del |al )?(?:dia )?([0-9]{1,2}) (?:de )?(?:("+MONTH+")|([0-9]{1,2}))(?: (?:de |del )?([0-9]{4}|[0-9]{2}))?",PLAIN_DATE="(?:el |del |al )?(?:dia )?[0-9]{1,2} (?:de )?(?:"+MONTH+"|[0-9]{1,2})(?: (?:de |del )?(?:[0-9]{4}|[0-9]{2}))?",WEEKDAY="domingo|lunes|martes|miercoles|jueves|viernes|sabado",RELATIVE="pasado manana|anteayer|antes de ayer|antier|(?:el )?fin de mes|(?:el )?fin del mes|el ultimo dia del mes|(?:el |este |el proximo |el pasado )?(?:"+WEEKDAY+")(?: que viene| proximo| pasado| que paso)?",NAMED="navidad|nochebuena|ano nuevo|fin de ano|reyes|el dia del trabajador|hoy|manana|ayer|"+RELATIVE;
 static final String[] NUMBERS={"un","una","dos","tres","cuatro","cinco","seis","siete","ocho","nueve","diez","once","doce","trece","catorce","quince","veinte","treinta"};static final int[] VALUES={1,1,2,3,4,5,6,7,8,9,10,11,12,13,14,15,20,30};
 static Calendar calendar(){Calendar c=new GregorianCalendar(zone==null?TimeZone.getDefault():zone,new Locale("es"));if(now>=0)c.setTimeInMillis(now);return c;}
 static Calendar day(int y,int m,int d){Calendar c=new GregorianCalendar(TimeZone.getTimeZone("UTC"));c.clear();c.setLenient(false);c.set(y,m-1,d);c.getTimeInMillis();return c;}
 static Calendar today(){Calendar c=calendar();return day(c.get(Calendar.YEAR),c.get(Calendar.MONTH)+1,c.get(Calendar.DAY_OF_MONTH));}
 static String text(Calendar c){return DAYS[c.get(Calendar.DAY_OF_WEEK)-1]+" "+c.get(Calendar.DAY_OF_MONTH)+" de "+MONTHS[c.get(Calendar.MONTH)]+" de "+c.get(Calendar.YEAR);}
 static long between(Calendar a,Calendar b){return Math.round((b.getTimeInMillis()-a.getTimeInMillis())/86400000.0);}
 /** A date written as 25/12/2027, 25 de diciembre or a named day; without a year, this year (or the next time it comes when {@code ahead}). */
 static Calendar parse(String s,boolean ahead){s=s.trim();Calendar t=today();int y=t.get(Calendar.YEAR);
  if(s.equals("hoy"))return t;if(s.equals("manana")){t.add(Calendar.DAY_OF_MONTH,1);return t;}if(s.equals("ayer")){t.add(Calendar.DAY_OF_MONTH,-1);return t;}
  if(s.equals("pasado manana")){t.add(Calendar.DAY_OF_MONTH,2);return t;}if(s.matches("anteayer|antes de ayer|antier")){t.add(Calendar.DAY_OF_MONTH,-2);return t;}if(s.matches("(?:el )?fin de mes|(?:el )?fin del mes|el ultimo dia del mes")){t.set(Calendar.DAY_OF_MONTH,t.getActualMaximum(Calendar.DAY_OF_MONTH));return t;}
  /* «el martes», «el martes que viene», «el próximo martes»: the next one after today. «este martes»: today counts. «el martes pasado»: the last one before today. */
  Matcher w=Pattern.compile("(el |este |el proximo |el pasado )?("+WEEKDAY+")( que viene| proximo| pasado| que paso)?").matcher(s);if(w.matches()){int want=1;for(int i=0;i<7;i++)if(ChatLanguage.normalize(DAYS[i]).equals(w.group(2)))want=i+1;int have=t.get(Calendar.DAY_OF_WEEK);boolean back="el pasado ".equals(w.group(1))||w.group(3)!=null&&w.group(3).contains("pas"),same="este ".equals(w.group(1))&&w.group(3)==null;int step=back?-(((have-want)+7)%7==0?7:((have-want)+7)%7):(((want-have)+7)%7==0?(same?0:7):((want-have)+7)%7);t.add(Calendar.DAY_OF_MONTH,step);return t;}
  int d,m;boolean year=false;
  if(s.matches("(?:la |el )?(?:navidad)")){d=25;m=12;}else if(s.matches("(?:la |el )?nochebuena")){d=24;m=12;}else if(s.matches("(?:el )?ano nuevo")){d=1;m=1;}else if(s.matches("(?:el )?fin de ano")){d=31;m=12;}else if(s.matches("(?:los )?reyes")){d=6;m=1;}else if(s.matches("el dia del trabajador")){d=1;m=5;}
  else{Matcher x=Pattern.compile(DATE).matcher(s);if(!x.matches())return null;d=Integer.parseInt(x.group(1));m=x.group(2)!=null?month(x.group(2)):Integer.parseInt(x.group(3));if(x.group(4)!=null){y=Integer.parseInt(x.group(4));if(x.group(4).length()==2)y+=y<70?2000:1900;year=true;}}
  if(y<1600||y>9999)return null;try{Calendar c=day(y,m,d);if(!year&&ahead&&c.before(t))c=day(y+1,m,d);return c;}catch(RuntimeException e){return null;}}
 static int month(String name){if(name.equals("setiembre"))return 9;for(int i=0;i<12;i++)if(MONTHS[i].equals(name))return i+1;return 0;}
 static String days(long n){return n==1?"1 día":n+" días";}
 static String reply(String message){
  String q=ChatLanguage.normalize(message);if(q.length()>120)return null;Matcher m;
  m=Pattern.compile("\\b(dentro de|en|hace) ("+String.join("|",NUMBERS)+") (dia|dias|semana|semanas|mes|meses|ano|anos)\\b").matcher(q);if(m.find()){int value=0;for(int i=0;i<NUMBERS.length;i++)if(NUMBERS[i].equals(m.group(2)))value=VALUES[i];q=q.substring(0,m.start(2))+value+q.substring(m.end(2));}
  m=Pattern.compile("(?:che )?(?:que fecha|que dia|en que fecha|cuando|que numero) (?:es|sera|cae|fue|era|va a ser|va a caer|cayo) ("+RELATIVE+")").matcher(q);
  if(m.matches()){Calendar c=parse(m.group(1),true);if(c!=null){long n=between(today(),c);String asked=m.group(1).replaceAll("^(?:el |este )","");return (n<0?"Fue el ":n==0?"Es hoy, ":"Será el ")+text(c)+(n==0?".":n==1?" (mañana).":n==-1?" (ayer).":n>1?" (faltan "+days(n)+").":" (hace "+days(-n)+").");}}
  if(q.matches("(?:che )?(?:que dia es hoy|que fecha es hoy|que dia es|que fecha es|a cuanto estamos|a que fecha estamos|fecha de hoy|que dia estamos|en que fecha estamos|decime la fecha(?: de hoy)?)"))return "Hoy es "+text(today())+", según el reloj del teléfono.";
  if(q.matches("(?:che )?(?:que hora es|que hora tenes|decime la hora|me decis la hora|tenes hora)")){Calendar c=calendar();return String.format(Locale.ROOT,"Son las %d:%02d, según el reloj del teléfono.",c.get(Calendar.HOUR_OF_DAY),c.get(Calendar.MINUTE));}
  if(q.matches("(?:en )?que ano (?:es|estamos)"))return "Estamos en "+today().get(Calendar.YEAR)+", según el reloj del teléfono.";
  String date="((?:"+NAMED+"|la navidad|la nochebuena|el ano nuevo|el fin de ano|los reyes)|"+PLAIN_DATE+")";
  m=Pattern.compile("(?:que dia|que dia de la semana) (?:cae|es|fue|sera|cayo|va a ser|va a caer|era) "+date).matcher(q);
  if(m.matches()){Calendar c=parse(m.group(1),true);if(c==null)return "Esa fecha no existe en el calendario.";long n=between(today(),c);return "El "+c.get(Calendar.DAY_OF_MONTH)+" de "+MONTHS[c.get(Calendar.MONTH)]+" de "+c.get(Calendar.YEAR)+(n<0?" fue ":n==0?" es hoy, ":" cae ")+DAYS[c.get(Calendar.DAY_OF_WEEK)-1]+".";}
  m=Pattern.compile("(?:cuantos dias faltan|cuanto falta|cuantos dias quedan|cuanto queda|cuantas semanas faltan) (?:para|hasta) "+date).matcher(q);
  if(m.matches()){Calendar c=parse(m.group(1),true);if(c==null)return "Esa fecha no existe en el calendario.";long n=between(today(),c);if(n<0)return "Esa fecha ya pasó: fue hace "+days(-n)+" ("+text(c)+").";if(n==0)return "Es hoy.";return "Faltan "+days(n)+(n>=14?" (unas "+Math.round(n/7.0)+" semanas)":"")+" para el "+text(c)+".";}
  m=Pattern.compile("(?:cuantos dias|cuanto tiempo|cuantos anos) (?:pasaron|paso|hace|hay|van) (?:desde|de) "+date+"(?: (?:hasta|a|y) (?:hoy|ahora))?").matcher(q);
  if(m.matches()){Calendar c=parse(m.group(1),false);if(c==null)return "Esa fecha no existe en el calendario.";long n=between(c,today());if(n<0)return "Esa fecha todavía no llegó: faltan "+days(-n)+".";return "Desde el "+text(c)+" pasaron "+days(n)+span(c,today())+".";}
  m=Pattern.compile("(?:cuantos dias|cuanto tiempo) (?:hay|pasan|pasaron|van) (?:entre|desde|de|del) "+date+" (?:y|hasta|a|al) "+date).matcher(q);
  if(m.matches()){Calendar a=parse(m.group(1),false),b=parse(m.group(2),false);if(a==null||b==null)return "Alguna de esas fechas no existe en el calendario.";long n=Math.abs(between(a,b));return "Entre el "+text(a)+" y el "+text(b)+" hay "+days(n)+span(a.before(b)?a:b,a.before(b)?b:a)+".";}
  m=Pattern.compile("(?:que fecha|que dia) (?:es|sera|va a ser|cae|fue|era) (dentro de|en|hace) ([0-9]{1,5}) (dia|dias|semana|semanas|mes|meses|ano|anos)").matcher(q);
  if(m.matches()){int n=Integer.parseInt(m.group(2))*(m.group(1).equals("hace")?-1:1);Calendar c=today();String u=m.group(3);if(u.startsWith("dia"))c.add(Calendar.DAY_OF_MONTH,n);else if(u.startsWith("semana"))c.add(Calendar.DAY_OF_MONTH,7*n);else if(u.startsWith("mes"))c.add(Calendar.MONTH,n);else c.add(Calendar.YEAR,n);if(c.get(Calendar.YEAR)>9999||c.get(Calendar.ERA)==GregorianCalendar.BC)return "Esa fecha queda fuera del calendario que manejo.";return (n<0?"Fue el ":"Será el ")+text(c)+".";}
  m=Pattern.compile("(?:es bisiesto )?(?:el |el ano )?([0-9]{4})(?: es bisiesto| fue bisiesto| sera bisiesto)?").matcher(q);
  if(m.matches()&&q.contains("bisiesto")){int y=Integer.parseInt(m.group(1));boolean leap=y%4==0&&(y%100!=0||y%400==0);return y+(leap?" es bisiesto: febrero tiene 29 días.":" no es bisiesto: febrero tiene 28 días.");}
  m=Pattern.compile("(?:cuantos anos tengo|que edad tengo|cuantos anos tiene alguien|que edad tiene alguien|cuantos anos tiene|que edad tiene)(?: si)?(?: yo)? (?:naci|nacio|que nacio) "+date).matcher(q);
  if(m.matches()){Calendar c=parse(m.group(1),false),t=today();if(c==null||c.after(t))return "Esa fecha de nacimiento no me sirve para calcular una edad.";int age=t.get(Calendar.YEAR)-c.get(Calendar.YEAR);if(t.get(Calendar.MONTH)<c.get(Calendar.MONTH)||t.get(Calendar.MONTH)==c.get(Calendar.MONTH)&&t.get(Calendar.DAY_OF_MONTH)<c.get(Calendar.DAY_OF_MONTH))age--;return "Quien nació el "+text(c)+" tiene hoy "+age+(age==1?" año":" años")+" ("+days(between(c,t))+" de vida).";}
  return null;
 }
 /** The same stretch in years, months and days, when it is long enough to be worth saying. */
 static String span(Calendar a,Calendar b){if(between(a,b)<60)return "";int y=b.get(Calendar.YEAR)-a.get(Calendar.YEAR),mo=b.get(Calendar.MONTH)-a.get(Calendar.MONTH),d=b.get(Calendar.DAY_OF_MONTH)-a.get(Calendar.DAY_OF_MONTH);if(d<0){mo--;Calendar p=(Calendar)b.clone();p.add(Calendar.MONTH,-1);d+=p.getActualMaximum(Calendar.DAY_OF_MONTH);}if(mo<0){y--;mo+=12;}StringBuilder s=new StringBuilder();if(y>0)s.append(y).append(y==1?" año":" años");if(mo>0)s.append(s.length()>0?", ":"").append(mo).append(mo==1?" mes":" meses");if(d>0)s.append(s.length()>0?" y ":"").append(days(d));return s.length()==0?"":" ("+s+")";}
}
