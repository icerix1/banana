package com.bananalab.lite;
import java.io.*;
/** Banana 0.94: exact algebra asked in Spanish (Algebrite run by Rhino behind the own bridge), numbers in letters and back, and messages with a slip of the finger read again. */
public final class Stage101AlgebraCheck {
 static int checks;
 static void check(boolean ok,String what){checks++;if(!ok)throw new AssertionError(what);}
 static String ask(String q){String out=LocalMath.reply(q);return out!=null?out:LocalTools.reply(null,q);}
 static void has(String q,String part){String out=ask(q);check(out!=null&&out.contains(part),q+" → "+out);}
 static void none(String q){String out=Algebra.reply(null,q);check(out==null,q+" is not algebra, but: "+out);}
 public static void main(String[] args)throws Exception{
  final String r=args[0];Packed.source=new Packed.Source(){public InputStream open(String path)throws IOException{return new FileInputStream(r+"/assets/"+path);}};
  // the formula reader
  check("3*x^2+2*x".equals(Algebra.formula("3x² + 2x")),"powers and products without sign");check("sin(2*x)*cos(x)".equals(Algebra.formula("sen (2x) cos x")),"functions in Spanish");check("a*x^2+b*x+c".equals(Algebra.formula("a x^2 + b x + c")),"letters apart are a product");
  check("sqrt(x)+1.5".equals(Algebra.formula("raíz de x más 1,5")),"words for signs: "+Algebra.formula("raíz de x más 1,5"));check(Algebra.formula("la palabra latina")==null&&Algebra.formula("x+(2")==null&&Algebra.formula("x\"+java")==null,"what is not a formula is refused");
  // the algebra program itself
  check(Libs.math()!=null,"Rhino opens: "+Libs.mathError);long t=System.currentTimeMillis();
  has("derivá x^2*sen(x)","2*x*sen(x)+x^2*cos(x)");has("¿Cuál es la derivada de 3x² + 2x respecto de x?","6*x+2");has("derivada segunda de x^4","12*x^2");
  has("integral de x^2 e^x","2*exp(x)-2*x*exp(x)+x^2*exp(x) + C");has("integrá sen x dx","-cos(x) + C");has("integral de x^2 entre 0 y 3","\n9");has("integral de 1/x entre 1 y 2","ln(2) ≈ 0.693147");
  has("resolvé x^2 - 5x + 6 = 0","x = 2\nx = 3");has("despejá x en 2x+3=7","x = 2");has("2x + 3 = 7","x = 2");has("raíces de x^3-6x^2+11x-6","x = 1\nx = 2\nx = 3");has("cuánto vale x si 3x - 9 = 0","x = 3");has("x^2 = -4","unidad imaginaria");
  has("resolvé a x^2 + b x + c = 0 para x","-b/(2*a)");has("resolvé sen(x) = x/2","No pude resolver");
  has("factorizá x^4 - 1","(x-1)*(x+1)*(x^2+1)");has("factores primos de 360","2^3*3^2*5");has("factorizá 97","es un número primo");has("simplificá (x^2-1)/(x-1)","\nx+1");has("simplificá 12/18","2/3");
  has("expandí (x+1)^3","x^3+3*x^2+3*x+1");has("desarrollá (a+b)(a-b)","a^2-b^2");has("serie de taylor de sen x","1/120*x^5-1/6*x^3+x");has("determinante de [[1,2],[3,4]]","-2");has("inversa de [[1,2],[3,4]]","[[-2,1],[3/2,-1/2]]");
  has("derivada de sen(x)*cos(x)","Algebrite");System.out.println("algebra ms "+(System.currentTimeMillis()-t));
  // a sum that never ends is cut, and the program opens again afterwards
  Class<?> m=Libs.math();String late=(String)m.getMethod("run",String.class,int.class).invoke(null,"factor(2^400+1)",300);check(late.startsWith("!"),"a long sum is stopped: "+late);check("!not an expression".equals(m.getMethod("run",String.class,int.class).invoke(null,"1\");java.lang.System.exit(0);(\"",300))||!(Boolean)m.getMethod("ready").invoke(null),"only formulas reach the program");has("simplificá 12/18","2/3");
  String java=(String)m.getMethod("run",String.class,int.class).invoke(null,"1+1",5000);check("2".equals(java),"it works again: "+java);
  // ordinary sentences are left to the other tools, and plain sums to the calculator
  none("resolvé el problema de la basura");none("deriva de la palabra latina");none("integra el equipo de fútbol");none("desarrollá la idea");none("simplificá el texto");none("hola, ¿cómo andás?");check("Calculadora local: 5.".equals(ask("resolve 2+3")),"plain sums stay with the calculator");
  // numbers in letters
  String[][] pairs={{"0","cero"},{"1","uno"},{"16","dieciséis"},{"21","veintiuno"},{"30","treinta"},{"99","noventa y nueve"},{"100","cien"},{"101","ciento uno"},{"500","quinientos"},{"1000","mil"},{"1234","mil doscientos treinta y cuatro"},{"21001","veintiún mil uno"},{"100000","cien mil"},{"1000000","un millón"},{"2500000","dos millones quinientos mil"},{"31000000","treinta y un millones"},{"1000000000","mil millones"},{"1000000000000","un billón"},{"-7","menos siete"}};
  for(String[] p:pairs){check(p[1].equals(Numeros.words(Long.parseLong(p[0]))),p[0]+" → "+Numeros.words(Long.parseLong(p[0])));check(Long.valueOf(Long.parseLong(p[0])).equals(Numeros.parse(p[1])),p[1]+" → "+Numeros.parse(p[1]));}
  java.util.Random random=new java.util.Random(94);for(int i=0;i<20000;i++){long n=i<3000?i:Math.abs(random.nextLong())%(i%2==0?1000000L:999999999999999999L);check(Long.valueOf(n).equals(Numeros.parse(Numeros.words(n))),"round trip of "+n+": "+Numeros.words(n));}
  check(Numeros.parse("doscientas una")==201&&Numeros.parse("veintiún mil")==21000&&Numeros.parse("mil y pico")==null&&Numeros.parse("treinta veinte")==null&&Numeros.parse("dos uno")==null&&Numeros.parse("y")==null,"only well formed numbers");
  has("cómo se escribe 1234","mil doscientos treinta y cuatro");has("escribí 21001 en letras","veintiún mil uno");has("1.000.000 en palabras","un millón");has("cómo se escribe 3,05 en letras","tres coma cero cinco");has("qué número es dos mil quinientos treinta y uno","2.531");has("un millón doscientos mil en números","1.200.000");
  check("cuanto es 20 por 3".equals(Numeros.digits("cuanto es veinte por tres"))&&"dame un ejemplo".equals(Numeros.digits("dame un ejemplo"))&&"tengo 31 y vos 2".equals(Numeros.digits("tengo treinta y uno y vos dos")),"numbers inside a sentence: "+Numeros.digits("tengo treinta y uno y vos dos"));
  has("cuánto es veinte por tres","Calculadora local: 60.");has("cuántos kilómetros son cinco millas","8,04672");
  // slips of the finger
  try(InputStream in=new FileInputStream(r+"/assets/palabras/diccionario.txt")){Palabras.loadDictionary(in);}try(InputStream in=new FileInputStream(r+"/assets/palabras/ortografia.txt")){Palabras.loadSpelling(in);}
  check("cual es la capital de francia".equals(LocalTools.reread(null,"cual es la captial de francia")),"a swap is undone");check("como se conjuga el verbo correr".equals(LocalTools.reread(null,"como se conjuga el vervo correr")),"b and v");check(LocalTools.reread(null,"quien fue belgrano")==null&&LocalTools.reread(null,"que es un chatgpt")==null&&LocalTools.reread(null,"hola como andas")==null&&LocalTools.reread(null,"capital de uruguai")==null,"names and far words are left alone: "+LocalTools.reread(null,"capital de uruguai"));
  has("cuanot es 12 por 12","(Leí tu mensaje así: «cuanto es 12 por 12».)\n\nCalculadora local: 144.");has("que signifca efímero","Que dura poco tiempo");has("como se conjuga el vervo correr","yo corro");check(LocalTools.reply(null,"contame algo lindo de la vdia")==null,"nothing is made up when the corrected message has no tool either");
  check(LocalTools.near("captial","capital")&&LocalTools.near("vervo","verbo")&&LocalTools.near("signifca","significa")&&LocalTools.near("holaa","hola")&&!LocalTools.near("uruguai","uruguayo")&&!LocalTools.near("casa","pera"),"one slip only");
  check(Libs.status().contains("álgebra simbólica (Rhino y Algebrite) disponible"),"the state of the library is shown");
  System.out.println("Stage101AlgebraCheck OK ("+checks+" checks)");
 }
}
