package com.bananalab.lite;
import java.math.*;import java.util.regex.*;
/** Calculadora acotada: la aritmetica se calcula, no se adivina con el modelo. */
final class LocalMath {
 static final MathContext WIDE=new MathContext(34,RoundingMode.HALF_EVEN);
 static String reply(String message){
  String q=Knowledge.normalize(message).trim().replace('×','*').replace('÷','/');
  Matcher m=Pattern.compile("(?:(?:cuanto es|calcula|cuanto da) )?(-?[0-9]{1,9})\\s*(mas|menos|por|dividido por|[+*/-])\\s*(-?[0-9]{1,9})\\??").matcher(q);
  if(!m.matches())return expression(q);
  BigDecimal a=new BigDecimal(m.group(1)),b=new BigDecimal(m.group(3)),r;String op=m.group(2);
  if(op.equals("+")||op.equals("mas"))r=a.add(b);
  else if(op.equals("-")||op.equals("menos"))r=a.subtract(b);
  else if(op.equals("*")||op.equals("por"))r=a.multiply(b);
  else {if(b.signum()==0)return "No se puede dividir por cero.";r=a.divide(b,6,RoundingMode.HALF_UP);}
  return "Calculadora local: "+r.stripTrailingZeros().toPlainString()+".";
 }
 /** Longer sums: brackets, decimals, powers, roots and percentages, in words or signs. Null when the message is not only a sum. */
 static String expression(String q){
  String s=" "+q.replaceAll("[¿?=]"," ")+" ";boolean asked=false;
  Matcher lead=Pattern.compile("^ (?:por favor )?(?:cuanto es|cuanto da|cuanto vale|cuanto seria|cuanto son|calcula|calculame|calcular|resolve|resolveme|resultado de|hace la cuenta|haceme la cuenta)(?: de)?:? ").matcher(s);if(lead.find()){asked=true;s=" "+s.substring(lead.end());}
  s=s.replaceAll("(?<=[0-9]),(?=[0-9])",".").replaceAll(" la raiz cuadrada de | raiz cuadrada de | raiz de "," r ").replaceAll(" al cuadrado "," ^2 ").replaceAll(" al cubo "," ^3 ").replaceAll(" elevado a la | elevado al | elevado a | a la potencia "," ^ ").replaceAll(" dividido por | dividido entre | dividido | sobre | entre "," / ").replaceAll(" multiplicado por | por | veces "," * ").replaceAll(" mas "," + ").replaceAll(" menos "," - ").replaceAll("(?<=[0-9]) ?x ?(?=[0-9(])","*").replaceAll("% (?:de|del) ","%*").replaceAll(" el | la | de (?=[0-9(r])"," ").replaceAll("\\s+","");
  if(s.isEmpty()||s.length()>120||!s.matches("[0-9.+\\-*/^()%r]+")||!s.matches(".*[0-9].*")||!s.matches(".*[+\\-*/^%r].*"))return null;
  if(!asked&&(s.matches("[0-9]+(?:[-/.][0-9]+)+")&&!q.contains(" ")||s.matches("-?[0-9.]+")))return null;
  try{Parser p=new Parser(s);BigDecimal r=p.sum();if(p.at<s.length())return null;if(r.precision()-r.scale()>60)return "Calculadora local: el resultado tiene más de 60 cifras.";r=r.round(new MathContext(Math.max(1,r.precision()-r.scale())+10,RoundingMode.HALF_UP)).stripTrailingZeros();if(r.signum()==0)r=BigDecimal.ZERO;return "Calculadora local: "+r.toPlainString().replace('.',',')+".";}
  catch(ArithmeticException e){return "Calculadora local: "+e.getMessage();}catch(RuntimeException e){return asked?"Calculadora local: no pude leer esa cuenta. Probá con números y signos, por ejemplo (3+4)*2.":null;}
 }
 /** Reads a sum with the usual order: brackets, powers and roots, then times and divided, then plus and minus. */
 static final class Parser{final String s;int at=0;Parser(String s){this.s=s;}
  char peek(){return at<s.length()?s.charAt(at):0;}
  BigDecimal sum(){BigDecimal v=product();while(peek()=='+'||peek()=='-'){char op=s.charAt(at++);BigDecimal w=product();v=op=='+'?v.add(w):v.subtract(w);}return v;}
  BigDecimal product(){BigDecimal v=signed();while(peek()=='*'||peek()=='/'||peek()=='('){char op=peek()=='('?'*':s.charAt(at++);BigDecimal w=signed();if(op=='*')v=v.multiply(w);else{if(w.signum()==0)throw new ArithmeticException("No se puede dividir por cero.");v=v.divide(w,WIDE);}if(v.precision()>400)throw new ArithmeticException("la cuenta da un número demasiado largo.");}return v;}
  BigDecimal signed(){if(peek()=='-'){at++;return signed().negate();}if(peek()=='+'){at++;return signed();}return power();}
  BigDecimal power(){BigDecimal v=atom();if(peek()=='^'){at++;BigDecimal e=signed();v=raise(v,e);}return v;}
  BigDecimal atom(){BigDecimal v;if(peek()=='('){at++;v=sum();if(peek()!=')')throw new IllegalArgumentException();at++;}else if(peek()=='r'){at++;BigDecimal w=power();if(w.signum()<0)throw new ArithmeticException("No hay raíz cuadrada real de un número negativo.");v=root(w);}else{int from=at;while(Character.isDigit(peek())||peek()=='.')at++;if(at==from||at-from>24)throw new IllegalArgumentException();v=new BigDecimal(s.substring(from,at));}
   while(peek()=='%'){at++;v=v.divide(BigDecimal.valueOf(100));}return v;}
 }
 static BigDecimal raise(BigDecimal v,BigDecimal e){try{int n=e.intValueExact();if(Math.abs(n)>999)throw new ArithmeticException("el exponente es demasiado grande.");if((long)Math.abs(n)*Math.max(1,v.precision())>2000)throw new ArithmeticException("la cuenta da un número demasiado largo.");if(n>=0)return v.pow(n);if(v.signum()==0)throw new ArithmeticException("No se puede dividir por cero.");return BigDecimal.ONE.divide(v.pow(-n),WIDE);}catch(ArithmeticException exact){if(exact.getMessage()!=null&&(exact.getMessage().endsWith(".")))throw exact;double r=Math.pow(v.doubleValue(),e.doubleValue());if(Double.isNaN(r)||Double.isInfinite(r))throw new ArithmeticException("esa potencia no tiene un resultado real que pueda calcular.");return new BigDecimal(r,new MathContext(12));}}
 /** Square root by Newton's steps, exact for perfect squares. */
 static BigDecimal root(BigDecimal v){if(v.signum()==0)return BigDecimal.ZERO;BigDecimal x=new BigDecimal(Math.sqrt(v.doubleValue()),WIDE);if(x.signum()==0)x=BigDecimal.ONE;for(int i=0;i<6;i++)x=x.add(v.divide(x,WIDE)).divide(BigDecimal.valueOf(2),WIDE);BigDecimal rounded=x.round(new MathContext(24,RoundingMode.HALF_UP));return rounded.multiply(rounded).compareTo(v)==0?rounded:x.round(new MathContext(16,RoundingMode.HALF_UP));}
}
