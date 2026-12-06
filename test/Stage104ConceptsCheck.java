package com.bananalab.lite;
import java.io.*;
/** Banana 0.96: how words relate, from the Spanish WordNet (with Princeton's links) and the Spanish part of ConceptNet kept in the app. */
public final class Stage104ConceptsCheck {
 static int checks;
 static void check(boolean ok,String what){checks++;if(!ok)throw new AssertionError(what);}
 static void has(String q,String... parts){String out=LocalTools.reply(null,q);for(String part:parts)check(out!=null&&out.contains(part),q+" → "+out);}
 static void none(String q){String out=Conceptos.reply(null,q);check(out==null,q+" is not for it, but: "+out);}
 public static void main(String[] args)throws Exception{
  final String r=args[0];Packed.source=new Packed.Source(){public InputStream open(String path)throws IOException{return new FileInputStream(r+"/assets/"+path);}};
  check(Conceptos.ready(null),"the two files open");
  // the files are in the order the reader needs, and every link points to a line that exists
  int lines=0,meanings=0;try(BufferedReader in=new BufferedReader(new InputStreamReader(new FileInputStream(r+"/assets/conceptos/sinsets.txt"),"UTF-8"))){while(in.readLine()!=null)meanings++;}String before="";
  try(BufferedReader in=new BufferedReader(new InputStreamReader(new FileInputStream(r+"/assets/conceptos/lemas.txt"),"UTF-8"))){String s;while((s=in.readLine())!=null){lines++;String[] p=s.split("\t",-1);check(p.length==6,"six fields: "+s);String k=Palabras.key(p[0]);check(k.compareTo(before)>=0,"sorted: "+before+" then "+k);before=k;for(int id:Conceptos.ids(p[1]))check(id>=0&&id<meanings,"a meaning that exists: "+s);}}
  check(lines>130000&&meanings>32000,"sizes: "+lines+" words, "+meanings+" meanings");for(int i=0;i<meanings;i+=37){Conceptos.Meaning m=new Conceptos.Meaning(i);check(m.names.length>0&&!m.name().isEmpty(),"a name at "+i);for(int[] l:new int[][]{m.up,m.down,m.whole,m.parts,m.group,m.members})for(int id:l)check(id>=0&&id<meanings&&id!=i,"links of "+i);}
  // is a kind of: walking the links, both ways, and from ConceptNet when WordNet lacks the word
  has("¿un animal es un perro?","Al revés: «perro» es un tipo de «animal»","WordNet");has("¿Un perro es un mamífero?","Sí: «perro» figura como un tipo de «mamífero»","ConceptNet");has("¿una guitarra es un instrumento?","Sí: guitarra → instrumento de cuerda → instrumento","MCR 3.0");has("¿es la manzana una fruta?","Sí: manzana → fruta");has("¿una guitarra es un animal?","No me consta","que no figure no prueba que no lo sea");has("¿Buenos Aires es una ciudad?","Sí:");
  // kinds, parts, what is shared, related words
  has("¿qué tipo de cosa es un perro?","· perro → animal","Según ConceptNet, es: animal");has("a qué categoría pertenece la naranja","naranja → color","fruta");has("tipos de fruta","Tipos de «fruta»","manzana","uva","pera");has("¿qué tipos de árboles hay?","Tipos de «árbol»");has("ejemplos de instrumentos","Tipos de «instrumento»");
  has("partes de la mano","Partes de «mano»: palma");has("¿qué partes tiene un auto?","Partes de «auto»","techo");has("¿qué tienen en común una guitarra y un piano?","tienen en común que son: instrumento de cuerda","· guitarra → instrumento de cuerda","· piano → instrumento de cuerda");has("en qué se parecen el amor y una piedra","No encuentro algo específico en común");
  has("palabras relacionadas con perro","cachorro","perrera","ConceptNet 5.7 (CC BY-SA 4.0)");has("de dónde deriva panadero","«panadero» deriva de: pan.");
  // ordinary sentences, and words it does not have
  none("mi hermano es un genio");none("¿Juan es un buen tipo?");none("hola, ¿cómo andás?");none("¿una zzyzx es un qwfp?");none("tipos de zzyzx");none("¿qué partes tiene la felicidad?");none("el perro es un animal");
  System.out.println("Stage104ConceptsCheck OK ("+checks+" checks)");
 }
}
