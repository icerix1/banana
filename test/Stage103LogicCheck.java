package com.bananalab.lite;
import java.io.*;
/** Banana 0.95: answers deduced from facts and rules (tuProlog behind the own bridge LibRules) and whole numbers found under conditions (Choco Solver behind LibSolve). */
public final class Stage103LogicCheck {
 static int checks;
 static void check(boolean ok,String what){checks++;if(!ok)throw new AssertionError(what);}
 static void has(String q,String... parts){String out=LocalTools.reply(null,q);for(String part:parts)check(out!=null&&out.contains(part),q+" → "+out);}
 static void none(String q){String a=Reglas.reply(null,q),b=Restricciones.reply(null,q);check(a==null&&b==null,q+" is for neither, but: "+a+b);}
 public static void main(String[] args)throws Exception{
  final String r=args[0];Packed.source=new Packed.Source(){public InputStream open(String path)throws IOException{return new FileInputStream(r+"/assets/"+path);}};
  check(Libs.rules()!=null,"tuProlog opens: "+Libs.rulesError);check(Libs.solve()!=null,"Choco opens: "+Libs.solveError);
  // rules
  has("padre(juan, ana). padre(ana, luis). padre(ana, sol). abuelo(X,Z) :- padre(X,Y), padre(Y,Z). ?- abuelo(juan, Q).","Sí. Respuestas","· Q = luis","· Q = sol","tuProlog");has("prolog: mortal(X) :- humano(X). humano(socrates). ?- mortal(socrates).","Sí: «mortal(socrates)» se cumple.");has("prolog: humano(socrates). ?- mortal(platon)","No: con esos hechos y reglas no se puede demostrar");
  has("Hechos:\npadre(juan, ana).\nReglas:\nhijo(X,Y) :- padre(Y,X).\nPregunta: hijo(ana, Quien)","· Quien = juan");has("?- X is 2+3*4.","· X = 14");has("?- member(X,[a,b,c]).","· X = a","· X = c");has("prolog","Por ejemplo:");has("prolog: padre(juan ana). ?- padre(X,Y).","No pude leer los hechos y reglas en el renglón 1");has("prolog: p(a). ?- p(","No pude leer la pregunta");
  long t=System.currentTimeMillis();has("prolog: bucle :- bucle. ?- bucle.","la corté");check(System.currentTimeMillis()-t<12000,"an endless rule is stopped in time");
  // what could reach outside the app is not there
  Class<?> rules=Libs.rules();java.lang.reflect.Method run=rules.getMethod("run",String.class,String.class,int.class,int.class);for(String goal:new String[]{"java_object('java.lang.String',[],O).","text_from_file('/etc/hostname',T).","load_library('alice.tuprolog.lib.OOLibrary').","load_library('alice.tuprolog.lib.IOLibrary').","consult('/etc/hostname')."}){String out=(String)run.invoke(null,"a.\n",goal,3,4000);check(out.equals("no")||out.startsWith("!"),goal+" must not work: "+out);}
  for(String name:new String[]{"OOLibrary","IOLibrary","SocketLibrary","ThreadLibrary","JavaLibrary","ISOIOLibrary"}){boolean there=true;try{Class.forName("alice.tuprolog.lib."+name,false,rules.getClassLoader());}catch(ClassNotFoundException e){there=false;}check(!there,name+" is left out");}
  // conditions
  has("encontrá x e y enteros entre 0 y 20 tales que x + y = 10 y x * y = 21","Cumplen todo estas 2 combinaciones","x = 7, y = 3","x = 3, y = 7","Busqué números enteros entre 0 y 20.","Choco Solver");has("buscá dos números x e y entre 1 y 50 tales que x - y = 5 y x + y = 21","Hay una sola combinación","x = 13, y = 8");
  has("maximizá 3x + 2y con x + y <= 10, x <= 6, x e y entre 0 y 10","El máximo de 3*x+2*y es 26, con x = 6, y = 4.");has("minimizá x + y con x * y = 36, x e y entre 1 y 36","El mínimo de x+y es 12, con x = 6, y = 6.");has("encontrá x, y, z entre 1 y 20 tales que x^2 + y^2 = z^2 y x < y","x = 3, y = 4, z = 5","mostré 5");
  has("encontrá x tal que x^2 = 16","x = -4","x = 4","el rango que uso si no me decís otro");has("hay x entre 1 y 5 tal que x mayor que 7","No hay ninguna combinación");has("encontrá x entre 0 y 10 tal que 0 < x < 3","· x = 1\n· x = 2");has("buscá números a, b, c del 1 al 9, distintos, con a + b + c = 6","todos distintos");
  has("SEND + MORE = MONEY","9567 + 1085 = 10652","Es la única solución");has("resolvé el sudoku 530070000600195000098000060800060003400803001700020006060000280000419005000080079","5 3 4  6 7 8  9 1 2","3 4 5  2 8 6  1 7 9");has("resolvé el sudoku 53..7....6..195....98....6.8...6...3","necesito las 81 casillas");has("resolvé el sudoku 550070000600195000098000060800060003400803001700020006060000280000419005000080079","no tiene solución");
  String queens=LocalTools.reply(null,"ubicá 8 reinas");check(queens!=null&&queens.startsWith("8 reinas en un tablero de 8×8"),"eight queens: "+queens);String[] rows=queens.split("\n");int[] col=new int[8];for(int i=0;i<8;i++)col[i]=rows[i+1].replace(" ","").indexOf('R');for(int i=0;i<8;i++)check(col[i]>=0&&rows[i+1].replace(" ","").length()==8,"row "+i+" has a queen");for(int i=0;i<8;i++)for(int j=i+1;j<8;j++)check(col[i]!=col[j]&&Math.abs(col[i]-col[j])!=j-i,"queens "+i+" and "+j+" do not attack");has("ubicá 3 reinas","No se pueden ubicar 3 reinas");
  // the bridge refuses what it cannot read, and stops in time
  java.lang.reflect.Method solve=Libs.solve().getMethod("run",String.class,int.class,int.class);check("!unknown z".equals(solve.invoke(null,"var x 0 5\ncon x+z=3",3,2000)),"unknown names");check("none".equals(solve.invoke(null,"var x 0 5\ncon x>7",3,2000)),"nothing fits");check("!range".equals(solve.invoke(null,"var x 0 9000000",3,2000)),"ranges have a limit");
  // ordinary sentences
  none("encontrá la salida del laberinto");none("hay algo que quieras decirme");none("dame x");none("decime si 2 + 2 = 4");none("hola, ¿cómo andás?");none("YO + TU = AMOR ETERNO");none("el sudoku es un juego japonés?");none("me gustan las reinas del ajedrez");
  check(Libs.status().contains("reglas lógicas (tuProlog) disponible")&&Libs.status().contains("restricciones (Choco Solver) disponible"),"the state of the libraries is shown");
  System.out.println("Stage103LogicCheck OK ("+checks+" checks)");
 }
}
