package com.bananalab.lite;
import java.util.*;
/** Small functions Banana knows how to write: each one is real code of the app (so it can be used at once) and, read back from
 *  the app's own source, the text of a class it can add to its code. Every function takes text and returns text, and has cases
 *  that are checked when the app is built. The lines that start with « static String fn_» are copied as they are. */
final class FunctionLibrary{
 static long[] ints(String input){java.util.regex.Matcher m=java.util.regex.Pattern.compile("-?\\d{1,12}").matcher(input);long[] out=new long[200];int n=0;while(m.find()){if(n==out.length)throw new IllegalArgumentException("Hasta 200 números.");out[n++]=Long.parseLong(m.group());}return java.util.Arrays.copyOf(out,n);}
 static long one(String input,long low,long high){long[] a=ints(input);if(a.length!=1||a[0]<low||a[0]>high)throw new IllegalArgumentException("Necesito un número entre "+low+" y "+high+".");return a[0];}
 static String decimal(double v){if(Double.isNaN(v)||Double.isInfinite(v))throw new IllegalArgumentException("El resultado no es un número.");String s=String.format(java.util.Locale.ROOT,"%.2f",v);if(s.endsWith(".00"))return s.substring(0,s.length()-3);if(s.endsWith("0"))return s.substring(0,s.length()-1);return s;}
 static String join(long[] a){StringBuilder out=new StringBuilder();for(int i=0;i<a.length;i++){if(i>0)out.append(", ");out.append(a[i]);}return out.toString();}
 static String fn_promedio(String input){long[] a=ints(input);if(a.length==0)throw new IllegalArgumentException("Necesito al menos un número.");double sum=0;for(long v:a)sum+=v;return decimal(sum/a.length);}
 static String fn_mediana(String input){long[] a=ints(input);if(a.length==0)throw new IllegalArgumentException("Necesito al menos un número.");java.util.Arrays.sort(a);int n=a.length;return n%2==1?Long.toString(a[n/2]):decimal((a[n/2-1]+a[n/2])/2.0);}
 static String fn_producto(String input){long[] a=ints(input);if(a.length==0)throw new IllegalArgumentException("Necesito al menos un número.");java.math.BigInteger p=java.math.BigInteger.ONE;for(long v:a)p=p.multiply(java.math.BigInteger.valueOf(v));return p.toString();}
 static String fn_ordenar_desc(String input){long[] a=ints(input);java.util.Arrays.sort(a);for(int i=0;i<a.length/2;i++){long t=a[i];a[i]=a[a.length-1-i];a[a.length-1-i]=t;}return join(a);}
 static String fn_ordenar(String input){long[] a=ints(input);java.util.Arrays.sort(a);return join(a);}
 static String fn_sin_duplicados(String input){long[] a=ints(input);java.util.LinkedHashSet<Long> seen=new java.util.LinkedHashSet<Long>();for(long v:a)seen.add(v);long[] out=new long[seen.size()];int n=0;for(long v:seen)out[n++]=v;return join(out);}
 static String fn_rango(String input){long[] a=ints(input);if(a.length==0)throw new IllegalArgumentException("Necesito al menos un número.");long low=a[0],high=a[0];for(long v:a){low=Math.min(low,v);high=Math.max(high,v);}return Long.toString(high-low);}
 static String fn_segundo_mayor(String input){long[] a=ints(input);java.util.TreeSet<Long> set=new java.util.TreeSet<Long>();for(long v:a)set.add(v);if(set.size()<2)throw new IllegalArgumentException("Necesito al menos dos números distintos.");set.pollLast();return Long.toString(set.last());}
 static String fn_invertir_lista(String input){long[] a=ints(input);for(int i=0;i<a.length/2;i++){long t=a[i];a[i]=a[a.length-1-i];a[a.length-1-i]=t;}return join(a);}
 static String fn_factorial(String input){long n=one(input,0,20),r=1;for(long i=2;i<=n;i++)r*=i;return Long.toString(r);}
 static String fn_fibonacci(String input){long n=one(input,0,90),a=0,b=1;for(long i=0;i<n;i++){long t=a+b;a=b;b=t;}return Long.toString(a);}
 static String fn_primo(String input){long n=one(input,0,1000000000000L);if(n<2)return "no";for(long d=2;d*d<=n;d++)if(n%d==0)return "no";return "sí";}
 static String fn_mcd(String input){long[] a=ints(input);if(a.length<2)throw new IllegalArgumentException("Necesito al menos dos números.");long g=0;for(long v:a){long x=Math.abs(v),y=g;while(y!=0){long t=x%y;x=y;y=t;}g=x;}return Long.toString(g);}
 static String fn_mcm(String input){long[] a=ints(input);if(a.length<2)throw new IllegalArgumentException("Necesito al menos dos números.");java.math.BigInteger l=java.math.BigInteger.ONE;for(long v:a){if(v==0)return "0";java.math.BigInteger b=java.math.BigInteger.valueOf(Math.abs(v));l=l.multiply(b).divide(l.gcd(b));}return l.toString();}
 static String fn_potencia(String input){long[] a=ints(input);if(a.length!=2||a[1]<0||a[1]>1000)throw new IllegalArgumentException("Necesito la base y un exponente entre 0 y 1000.");return java.math.BigInteger.valueOf(a[0]).pow((int)a[1]).toString();}
 static String fn_suma_digitos(String input){long n=Math.abs(one(input,-999999999999L,999999999999L)),s=0;while(n>0){s+=n%10;n/=10;}return Long.toString(s);}
 static String fn_binario(String input){return Long.toBinaryString(one(input,0,999999999999L));}
 static String fn_tabla(String input){long n=one(input,-1000000,1000000);StringBuilder out=new StringBuilder();for(int i=1;i<=10;i++){if(i>1)out.append(", ");out.append(n).append("×").append(i).append("=").append(n*i);}return out.toString();}
 static String fn_par(String input){return one(input,-999999999999L,999999999999L)%2==0?"par":"impar";}
 static String fn_vocales(String input){int n=0;String s=java.text.Normalizer.normalize(input.toLowerCase(java.util.Locale.ROOT),java.text.Normalizer.Form.NFD);for(int i=0;i<s.length();i++)if("aeiou".indexOf(s.charAt(i))>=0)n++;return Integer.toString(n);}
 static String fn_palabras(String input){String s=input.trim();return s.isEmpty()?"0":Integer.toString(s.split("\\s+").length);}
 static String fn_palindromo(String input){String s=java.text.Normalizer.normalize(input.toLowerCase(java.util.Locale.ROOT),java.text.Normalizer.Form.NFD).replaceAll("[^a-z0-9]","");if(s.isEmpty())throw new IllegalArgumentException("Necesito un texto con letras.");return new StringBuilder(s).reverse().toString().equals(s)?"sí":"no";}
 static String fn_capitalizar(String input){StringBuilder out=new StringBuilder();boolean start=true;for(int i=0;i<input.length();i++){char ch=input.charAt(i);out.append(start?Character.toUpperCase(ch):ch);start=Character.isWhitespace(ch);}return out.toString();}
 static String fn_invertir_palabras(String input){String[] w=input.trim().split("\\s+");StringBuilder out=new StringBuilder();for(int i=w.length-1;i>=0;i--){if(out.length()>0)out.append(' ');out.append(w[i]);}return out.toString();}
 static String fn_sin_espacios(String input){return input.replaceAll("\\s+","");}
 static String fn_caracteres(String input){return Integer.toString(input.codePointCount(0,input.length()));}
 static String fn_palabra_larga(String input){String best="";for(String w:input.trim().split("[^\\p{L}\\p{N}]+"))if(w.length()>best.length())best=w;if(best.isEmpty())throw new IllegalArgumentException("Necesito un texto con palabras.");return best;}
 static String fn_sin_vocales(String input){return input.replaceAll("[aeiouáéíóúüAEIOUÁÉÍÓÚÜ]","");}
 static String fn_iniciales(String input){StringBuilder out=new StringBuilder();for(String w:input.trim().split("[^\\p{L}\\p{N}]+"))if(!w.isEmpty())out.append(Character.toUpperCase(w.charAt(0)));if(out.length()==0)throw new IllegalArgumentException("Necesito un texto con palabras.");return out.toString();}
 static String fn_invertir_texto(String input){return new StringBuilder(input).reverse().toString();}
 static String fn_mayusculas(String input){return input.toUpperCase(java.util.Locale.ROOT);}
 static String fn_minusculas(String input){return input.toLowerCase(java.util.Locale.ROOT);}
 static String fn_celsius_fahrenheit(String input){return decimal(one(input,-100000,100000)*9/5.0+32);}
 static String fn_fahrenheit_celsius(String input){return decimal((one(input,-100000,100000)-32)*5/9.0);}
 static String fn_km_millas(String input){return decimal(one(input,0,1000000000)*0.621371);}
 static String fn_millas_km(String input){return decimal(one(input,0,1000000000)*1.609344);}
 /** name · what it does · words of a request that ask for it (first match wins, so the narrower ones come first) · "numeros" or "texto" · cases as input → output. */
 static final String[][] TABLE={
  {"promedio","calcula el promedio de una lista de números","promedio|media aritmetica","numeros","4, 8, 15→9","1, 2→1.5","-3, 3, 6→2","7→7"},
  {"mediana","calcula la mediana de una lista de números","mediana","numeros","5, 1, 9→5","4, 1, 3, 2→2.5","7→7"},
  {"producto","multiplica todos los números de una lista","producto|multiplic\\w+ (?:todos|los numeros|la lista|una lista|los valores)","numeros","2, 3, 4→24","5, 0, 9→0","-2, 7→-14"},
  {"ordenar_desc","ordena una lista de mayor a menor","orden\\w+ .*(?:mayor a menor|descendente|decreciente)","numeros","3, 1, 2→3, 2, 1","5, -1, 5→5, 5, -1"},
  {"ordenar","ordena una lista de menor a mayor","orden\\w+","numeros","3, 1, 2→1, 2, 3","5, -1, 5→-1, 5, 5"},
  {"sin_duplicados","quita los números repetidos de una lista","duplicad|repetid","numeros","1, 2, 1, 3, 2→1, 2, 3","4, 4, 4→4"},
  {"rango","calcula la diferencia entre el mayor y el menor","rango|diferencia entre el (?:mayor|maximo|mas grande) y el (?:menor|minimo|mas chico)","numeros","4, 8, 15→11","-2, 3→5","6→0"},
  {"segundo_mayor","busca el segundo número más grande","segundo (?:numero )?(?:mayor|mas grande|maximo)","numeros","4, 8, 15→8","9, 9, 3→3"},
  {"invertir_lista","da vuelta el orden de una lista","inv\\w+ (?:el orden de )?(?:la|una) lista|da\\w* vuelta (?:la|una) lista","numeros","1, 2, 3→3, 2, 1","7→7"},
  {"factorial","calcula el factorial de un número (hasta 20)","factorial","numeros","5→120","0→1","20→2432902008176640000"},
  {"fibonacci","calcula el número de Fibonacci en una posición (hasta 90)","fibonacci","numeros","10→55","0→0","1→1","90→2880067194370816120"},
  {"primo","dice si un número es primo","primo","numeros","7→sí","9→no","1→no","97→sí"},
  {"mcd","calcula el máximo común divisor","mcd|maximo comun divisor","numeros","12, 18→6","7, 5→1","0, 9→9","12, 18, 30→6"},
  {"mcm","calcula el mínimo común múltiplo","mcm|minimo comun multiplo","numeros","4, 6→12","3, 5→15","4, 6, 10→60"},
  {"potencia","eleva un número a una potencia","potencia|elev\\w+","numeros","2, 10→1024","5, 0→1","-3, 3→-27"},
  {"suma_digitos","suma los dígitos de un número","sum\\w+ (?:de )?(?:los |sus )?digitos","numeros","1234→10","-907→16","0→0"},
  {"binario","escribe un número en binario","binario","numeros","10→1010","0→0","255→11111111"},
  {"tabla","escribe la tabla de multiplicar de un número","tabla de multiplicar|tabla del","numeros","3→3×1=3, 3×2=6, 3×3=9, 3×4=12, 3×5=15, 3×6=18, 3×7=21, 3×8=24, 3×9=27, 3×10=30"},
  {"par","dice si un número es par o impar","par o impar|es par|es impar","numeros","4→par","7→impar","0→par","-3→impar"},
  {"vocales","cuenta las vocales de un texto","cont\\w+ (?:las )?vocales|cuantas vocales","texto","Banana→3","Ñandú veloz→4","xyz→0"},
  {"palabras","cuenta las palabras de un texto","cont\\w+ (?:las )?palabras|cuantas palabras","texto","hola qué tal→3","  uno  →1","→0"},
  {"palindromo","dice si un texto se lee igual al derecho y al revés","palindromo|capicua","texto","Anita lava la tina→sí","banana→no","Dábale arroz a la zorra el abad→sí"},
  {"capitalizar","pone en mayúscula la primera letra de cada palabra","capitaliz|mayuscula inicial|primera letra (?:de cada palabra )?en mayuscula","texto","hola qué tal→Hola Qué Tal","ñandú→Ñandú"},
  {"invertir_palabras","da vuelta el orden de las palabras","inv\\w+ (?:el orden de )?las palabras|da\\w* vuelta las palabras","texto","uno dos tres→tres dos uno","sola→sola"},
  {"sin_espacios","quita los espacios de un texto","quit\\w+ (?:los )?espacios|sin espacios","texto","a b  c→abc"," hola →hola"},
  {"caracteres","cuenta los caracteres de un texto","cont\\w+ (?:los )?caracteres|cont\\w+ (?:las )?letras|cuantas letras|cuantos caracteres|longitud|el largo de","texto","hola→4","ñandú→5","→0"},
  {"palabra_larga","busca la palabra más larga de un texto","palabra mas larga","texto","el murciélago duerme→murciélago","a bb→bb"},
  {"sin_vocales","quita las vocales de un texto","quit\\w+ (?:las )?vocales|sin vocales","texto","Banana→Bnn","murciélago→mrclg"},
  {"iniciales","arma las iniciales de un texto","iniciales|sigla","texto","Organización de las Naciones Unidas→ODLNU","banana lab→BL"},
  {"invertir_texto","da vuelta un texto letra por letra","inv\\w+ (?:el |un |una )?(?:texto|frase|palabra|cadena)|al reves|da\\w* vuelta (?:el |un )?texto","texto","hola→aloh","ñandú→údnañ","→"},
  {"mayusculas","pasa un texto a mayúsculas","(?:a|en) mayusculas","texto","hola Ñandú→HOLA ÑANDÚ"},
  {"minusculas","pasa un texto a minúsculas","(?:a|en) minusculas","texto","HOLA Ñandú→hola ñandú"},
  {"celsius_fahrenheit","convierte grados Celsius a Fahrenheit","celsius a fahrenheit|centigrados a fahrenheit","numeros","100→212","0→32","-40→-40","37→98.6"},
  {"fahrenheit_celsius","convierte grados Fahrenheit a Celsius","fahrenheit a (?:celsius|centigrados)","numeros","212→100","32→0","100→37.78"},
  {"km_millas","convierte kilómetros a millas","kilometros a millas|km a millas","numeros","10→6.21","0→0"},
  {"millas_km","convierte millas a kilómetros","millas a (?:kilometros|km)","numeros","10→16.09","1→1.61"},
 };
 static String[] row(String name){for(String[] r:TABLE)if(r[0].equals(name))return r;return null;}
 /** The function a request in words asks for (normalised: lower case, no accents); null when none does. */
 static String[] wanted(String normalized){for(String[] r:TABLE)if(java.util.regex.Pattern.compile("(?:^| )(?:"+r[2]+")").matcher(normalized).find())return r;return null;}
 /** Runs a function of the library on some input. */
 static String run(String name,String input){switch(name){
  case "promedio":return fn_promedio(input);case "mediana":return fn_mediana(input);case "producto":return fn_producto(input);case "ordenar_desc":return fn_ordenar_desc(input);case "ordenar":return fn_ordenar(input);case "sin_duplicados":return fn_sin_duplicados(input);case "rango":return fn_rango(input);case "segundo_mayor":return fn_segundo_mayor(input);case "invertir_lista":return fn_invertir_lista(input);
  case "factorial":return fn_factorial(input);case "fibonacci":return fn_fibonacci(input);case "primo":return fn_primo(input);case "mcd":return fn_mcd(input);case "mcm":return fn_mcm(input);case "potencia":return fn_potencia(input);case "suma_digitos":return fn_suma_digitos(input);case "binario":return fn_binario(input);case "tabla":return fn_tabla(input);case "par":return fn_par(input);
  case "vocales":return fn_vocales(input);case "palabras":return fn_palabras(input);case "palindromo":return fn_palindromo(input);case "capitalizar":return fn_capitalizar(input);case "invertir_palabras":return fn_invertir_palabras(input);case "sin_espacios":return fn_sin_espacios(input);case "caracteres":return fn_caracteres(input);case "palabra_larga":return fn_palabra_larga(input);case "sin_vocales":return fn_sin_vocales(input);case "iniciales":return fn_iniciales(input);
  case "invertir_texto":return fn_invertir_texto(input);case "mayusculas":return fn_mayusculas(input);case "minusculas":return fn_minusculas(input);case "celsius_fahrenheit":return fn_celsius_fahrenheit(input);case "fahrenheit_celsius":return fn_fahrenheit_celsius(input);case "km_millas":return fn_km_millas(input);case "millas_km":return fn_millas_km(input);default:throw new IllegalArgumentException("No tengo esa función.");}}
 static String className(String name){StringBuilder out=new StringBuilder("Funcion");for(String part:name.split("_"))out.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));return out.toString();}
 /** The source of a class of its own holding one function, cut out of this very file's text: the function's line and the helper lines it uses. */
 static String source(String librarySource,String name){String[] r=row(name);if(r==null)throw new IllegalArgumentException("No tengo esa función.");StringBuilder helpers=new StringBuilder();String body=null;for(String line:librarySource.split("\n")){if(line.startsWith(" static String fn_"+name+"(String input)"))body=line;}if(body==null)throw new IllegalStateException("No encontré el código de la función en mis fuentes.");
  for(String line:librarySource.split("\n"))for(String helper:new String[]{"ints","one","decimal","join"})if(line.startsWith(" static ")&&line.contains(" "+helper+"(")&&line.indexOf(" "+helper+"(")<line.indexOf('{')&&(body.contains(helper+"(")||helper.equals("ints")&&body.contains("one(")))helpers.append(line).append('\n');
  return "package com.bananalab.lite;\n/** "+Character.toUpperCase(r[1].charAt(0))+r[1].substring(1)+". Escrita por Banana a partir de su biblioteca de funciones. */\nfinal class "+className(name)+"{\n"+helpers+body.replace(" static String fn_"+name+"(String input)"," static String calcular(String input)")+"\n}\n";}
 /** The source of a class that applies several functions one after another, the first one first. */
 static String pipeline(String librarySource,String className,String[] names,String about){Set<String> lines=new LinkedHashSet<String>();StringBuilder call=new StringBuilder("input");for(String name:names){String one=source(librarySource,name);for(String line:one.split("\n"))if(line.startsWith(" static ")&&!line.startsWith(" static String calcular("))lines.add(line);for(String line:librarySource.split("\n"))if(line.startsWith(" static String fn_"+name+"(String input)"))lines.add(line);call.insert(0,"fn_"+name+"(").append(')');}StringBuilder out=new StringBuilder("package com.bananalab.lite;\n/** "+about.replace("*/"," ")+" */\nfinal class "+className+"{\n");for(String line:lines)out.append(line).append('\n');return out.append(" static String calcular(String input){return ").append(call).append(";}\n}\n").toString();}
}
