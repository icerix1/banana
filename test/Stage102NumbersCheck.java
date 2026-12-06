package com.bananalab.lite;
import java.io.*;
/** Banana 0.95: statistics (Hipparchus behind the own bridge LibStats) and networks (JGraphT behind LibGraph) asked in Spanish. */
public final class Stage102NumbersCheck {
 static int checks;
 static void check(boolean ok,String what){checks++;if(!ok)throw new AssertionError(what);}
 static void has(String q,String... parts){String out=LocalTools.reply(null,q);for(String part:parts)check(out!=null&&out.contains(part),q+" → "+out);}
 static void none(String q){String a=Estadistica.reply(null,q),b=Grafos.reply(null,q);check(a==null&&b==null,q+" is for neither, but: "+a+b);}
 public static void main(String[] args)throws Exception{
  final String r=args[0];Packed.source=new Packed.Source(){public InputStream open(String path)throws IOException{return new FileInputStream(r+"/assets/"+path);}};
  check(Libs.stats()!=null,"Hipparchus opens: "+Libs.statsError);check(Libs.graph()!=null,"JGraphT opens: "+Libs.graphError);
  // lists of numbers as people type them
  check("3 5 8 10".equals(Estadistica.numbers("3, 5, 8, 10"))&&"2.5 3.1 4.8".equals(Estadistica.numbers("2,5; 3,1; 4,8"))&&"4 8 15".equals(Estadistica.numbers("4 8 15"))&&"1.5 2 3".equals(Estadistica.numbers("1,5, 2, 3"))&&"1 2 3".equals(Estadistica.numbers("1,2,3"))&&"1 2 3".equals(Estadistica.numbers("1, 2 y 3"))&&"-1.96 1.96".equals(Estadistica.numbers("-1,96 y 1,96")),"separators and decimal commas: "+Estadistica.numbers("1,5, 2, 3"));
  // one list (checked by hand: mean 6.5, sample deviation sqrt(29/3))
  has("promedio de 3, 5, 8, 10","Promedio (media): 6,5","Mediana: 6,5","Desvío estándar: 3,10913 (muestra) · 2,69258 (población)","Suma: 26","Hipparchus");has("mediana y desvío de 2,5; 3,1; 4,8; 2,9; 3,3","Promedio (media): 3,32","Mediana: 3,1");has("moda de 1, 2, 2, 3, 3, 3, 4","Moda: 3");has("estadísticas de 4 8 15 16 23 42","Promedio (media): 18","Varianza (muestra): 182");
  // two lists
  has("regresión lineal de x: 1 2 3 4 y: 3 5 7 9","r = 1 ","y = 2 · x + 1");has("correlación entre 1, 2, 3, 4, 5 y 2,1; 3,9; 6,2; 8,1; 9,8","r = 0,998805","y = 1,96 · x + 0,14","Spearman: 1");has("correlación entre 1, 2, 3 y 6, 4, 2","r = -1","y = -2 · x + 8");
  has("prueba t entre 5, 6, 7, 8, 9 y 1, 2, 3, 4, 5","t = 4","p = 0,00394977","difícil de explicar");has("¿hay diferencia significativa entre 10, 12, 11, 13 y 10, 11, 12, 12?","puede ser sólo azar");has("correlación entre 1, 2, 3 y 4, 5","misma cantidad");
  // tables (known values: 68.27 % within one deviation, 95 % within 1.96; C(10,3)/1024)
  has("probabilidad de que una normal con media 100 y desvío 15 sea menor que 120","90,8789 %");has("en una normal de media 0 y desvio 1, probabilidad de estar entre -1,96 y 1,96","95,0004 %");has("en una normal de media 0 y desvío 1, probabilidad de estar entre -1 y 1","68,2689 %");has("probabilidad de que una normal con media 10 y desvío 2 sea mayor que 10","50 %");
  has("probabilidad de sacar exactamente 3 caras en 10 tiradas","Exactamente 3: 11,7188 %","Lo que preguntaste («exactamente»): 11,7188 %");has("probabilidad de sacar al menos 2 seis en 5 dados","Al menos 2: 19,6245 %");has("probabilidad de acertar 7 de 10 preguntas con probabilidad 0,25","Exactamente 7: 0,30899 %");has("en una poisson de media 3, probabilidad de exactamente 5","Exactamente 5: 10,0819 %");
  // networks
  Grafos.Net net=Grafos.net("A-B 4, B-C 2; C -> D (1.5)");check(net!=null&&net.count==3&&net.directed&&net.weighted&&net.edges.toString().equals("A\tB\t4\nB\tC\t2\nC\tD\t1.5\n"),"links are read: "+(net==null?null:net.edges));check(Grafos.net("A-B, hola que tal")==null,"what is not a link is refused");
  has("camino más corto de A a D en A-B 4, B-C 2, A-C 7, C-D 1","A → B → C → D","Total: 7","JGraphT");has("¿Cuál es la ruta más corta entre Rosario y Salta? Rosario-Córdoba 400, Córdoba-Tucumán 550, Tucumán-Salta 300, Rosario-Santa_Fe 170, Santa_Fe-Salta 1100","Rosario → Córdoba → Tucumán → Salta","Total: 1250");has("camino de a a c en A-B, B-C","A → B → C","Pasos: 2");
  has("camino de A a Z en A-B, B-C","no aparece");has("camino de A a D en A-B, C-D","No hay forma de llegar");has("camino de C a A en A->B, B->C","No hay forma de llegar");has("camino de A a B en A-B -3","negativas");
  has("árbol de expansión mínima de A-B 4, B-C 2, A-C 7, C-D 1","A — B: 4","B — C: 2","C — D: 1","Costo total: 7");has("¿está conectado el grafo A-B, C-D, D-E?","2 partes separadas","· A, B","· C, D, E");has("¿está conectado el grafo A-B, B-C?","Sí: la red está toda conectada (3 puntos)");
  has("en qué orden hago las tareas: cimientos antes que paredes, paredes antes que techo, techo antes de pintura, plomería después de paredes","cimientos → paredes");String order=LocalTools.reply(null,"orden topológico de A>B, B>C, A>C, D>A");check(order.contains("D → A → B → C"),order);has("orden topológico de A>B, B>C, C>A","en círculo: A, B, C");
  has("cuántos colores necesita A-B, B-C, C-A, C-D","Alcanzan 3 colores");has("coloreá el grafo A-B, B-C, C-D","Alcanzan 2 colores");has("flujo máximo de S a T en S->A 10, S->B 5, A->T 7, B->T 8, A->B 3","Flujo máximo de S a T: 15");
  String tasks=LocalTools.reply(null,"en qué orden hago las tareas: cimientos antes que paredes, paredes antes que techo, techo antes de pintura, plomería después de paredes");check(tasks.indexOf("paredes")<tasks.indexOf("plomería")&&tasks.indexOf("techo")<tasks.indexOf("pintura"),"the order respects every condition: "+tasks);
  // ordinary sentences
  none("el promedio de edad en Argentina");none("tengo 3 perros y 5 gatos");none("la media de 2020 fue buena");none("el camino de Santiago es largo");none("lavate las manos antes de comer");none("hola, ¿cómo andás?");none("llegué a casa después de las 5");none("la probabilidad de lluvia es alta");
  check(Libs.status().contains("estadística (Hipparchus) disponible")&&Libs.status().contains("grafos (JGraphT) disponible"),"the state of the libraries is shown");
  System.out.println("Stage102NumbersCheck OK ("+checks+" checks)");
 }
}
