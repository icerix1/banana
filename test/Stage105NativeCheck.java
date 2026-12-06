package com.bananalab.lite;
import java.io.*;
import java.nio.file.*;
import java.util.*;
/** Banana 0.97: fuller Spanish spelling with Hunspell and reading of pasted Python, JavaScript and C with Tree-sitter, both in native code.
 *  The two libraries are built here for this machine from the same sources (HUNSPELL_DIR, TS_CORE, TS_PYTHON, TS_JAVASCRIPT, TS_C). */
public final class Stage105NativeCheck {
 static int checks;
 static void check(boolean ok,String what){checks++;if(!ok)throw new AssertionError(what);}
 static String env(String name){String v=System.getenv(name);if(v==null||!Files.isDirectory(Paths.get(v,"src")))throw new AssertionError(name+" must point to the sources (the folder holding src/) to build the library for this machine");return v;}
 static void build(List<String> command)throws Exception{Process p=new ProcessBuilder(command).redirectErrorStream(true).start();String log=new String(p.getInputStream().readAllBytes(),"UTF-8");check(p.waitFor()==0,"the library builds for this machine: "+log);}
 static void says(String q,String... parts){String out=LocalTools.reply(null,q);for(String part:parts)check(out!=null&&out.contains(part),q+" → "+out);}
 static String code(String message,String... parts){String out=Codigo.reply(message);for(String part:parts)check(out!=null&&out.contains(part),message+"\n→ "+out);return out;}
 static void notCode(String message){String out=Codigo.reply(message);check(out==null,"not code for the reader, but: "+message+"\n→ "+out);}
 public static void main(String[] args)throws Exception{
  final String r=args.length>0?args[0]:".";Path root=Paths.get(r);String home=System.getProperty("java.home"),hun=env("HUNSPELL_DIR"),core=env("TS_CORE"),py=env("TS_PYTHON"),js=env("TS_JAVASCRIPT"),c=env("TS_C");
  Path dir=Files.createTempDirectory("banana-native");Path spell=dir.resolve("libbananaspell.so"),syntax=dir.resolve("libbananasyntax.so");
  List<String> a=new ArrayList<>(Arrays.asList("g++","-O1","-fPIC","-shared","-w","-DHUNSPELL_STATIC","-I"+home+"/include","-I"+home+"/include/linux","-I"+hun+"/src/hunspell",root.resolve("native/spell.cpp").toString()));
  try(DirectoryStream<Path> all=Files.newDirectoryStream(Paths.get(hun,"src/hunspell"),"*.cxx")){List<String> names=new ArrayList<>();for(Path p:all)names.add(p.toString());Collections.sort(names);a.addAll(names);}a.add("-o");a.add(spell.toString());build(a);
  build(Arrays.asList("gcc","-O1","-fPIC","-shared","-w","-std=c11","-D_DEFAULT_SOURCE","-I"+home+"/include","-I"+home+"/include/linux","-I"+core+"/include","-I"+core+"/src",root.resolve("native/syntax.c").toString(),core+"/src/lib.c",py+"/src/parser.c",py+"/src/scanner.c",js+"/src/parser.c",js+"/src/scanner.c",c+"/src/parser.c","-o",syntax.toString()));
  System.setProperty("banana.spell",spell.toString());System.setProperty("banana.spell.dir",root.resolve("assets/ortografia").toString());System.setProperty("banana.syntax",syntax.toString());
  Packed.source=new Packed.Source(){public InputStream open(String path)throws IOException{return new FileInputStream(r+"/assets/"+path);}};
  try(InputStream in=new FileInputStream(r+"/assets/palabras/diccionario.txt")){Palabras.loadDictionary(in);}try(InputStream in=new FileInputStream(r+"/assets/palabras/ortografia.txt")){Palabras.loadSpelling(in);}

  // ---- Hunspell: loads, passes its own known case, and knows forms the list of most used words lacks
  check(Spell.ready(null)&&Spell.state.equals("activo"),"Hunspell loaded and passed its known case: "+Spell.state);
  for(String w:new String[]{"casa","vos","cantaríamos","desoxirribonucleico","ñandú","pingüino","condujiste","anduvieron","exuberante","rehúso","Córdoba"})check(Spell.ok(w),"valid: "+w);
  for(String w:new String[]{"kasa","haver","exhuberante","conduciste","andaron","murcielago","uvieron","haiga","xqzt"})check(!Spell.ok(w),"not valid: "+w);
  String[][] fixes={{"exhuberante","exuberante"},{"conduciste","condujiste"},{"uvieron","tuvieron"},{"murcielago","murciélago"},{"haver","haber"},{"desición","decisión"},{"exelente","excelente"},{"travez","través"}};
  for(String[] f:fixes)check(Spell.options(f[0]).contains(f[1]),f[0]+" → "+Spell.options(f[0]));
  check(!Spell.ok("")&&!Spell.ok("dos palabras")&&!Spell.ok("abc123")&&Spell.options("3x").isEmpty()&&!Spell.ok(null),"only single words of letters are looked up");
  StringBuilder longWord=new StringBuilder();for(int i=0;i<300;i++)longWord.append('a');check(!Spell.ok(longWord.toString())&&Spell.options(longWord.toString()).isEmpty(),"an absurdly long word is refused, not passed on");
  check(Spell.check(0,new byte[]{97})==-1&&Spell.suggest(0,new byte[]{97})==null&&Spell.check(1,null)==-1,"the native side refuses an empty handle or word");
  check(Spell.distance("conduciste","condujiste",2)==1&&Spell.distance("casa","perro",2)==3&&Spell.distance("","ab",2)==2,"letters apart");
  check(Spell.near("conduciste").contains("condujiste")&&Spell.near("conduciste").size()>1&&Spell.sure("conduciste")==null,"several close words: none is applied blindly: "+Spell.near("conduciste"));
  check("yuxtapusieron".equals(Spell.sure("yuxtapucieron"))&&Spell.sure("xqztwk")==null&&Spell.sure("kasa")==null&&Spell.near("xqztwk").isEmpty(),"a correction is applied without asking only when it is the one close word: "+Spell.sure("yuxtapucieron"));
  // how many valid forms the list misses: a sample of rarer verb forms that Hunspell accepts and Palabras does not know
  int rare=0;String[] forms={"condujiste","anduvieron","cupiéramos","satisficieron","yuxtapusieron","desoxirribonucleico","entreveraban","deshilachábamos","contraatacasen","reblandecieron"};for(String w:forms){check(Spell.ok(w),"valid rare form: "+w);if(!Palabras.known(w))rare++;}check(rare>=4,"Hunspell adds forms beyond the list: "+rare+" of "+forms.length);

  // ---- in the chat: «¿está bien escrito…?», corrections of a text, and no «fixing» of rare valid words when re-reading a message
  says("¿Está bien escrito yuxtapusieron?","está bien escrito","forma válida");
  says("¿Cómo se escribe conduciste?","También podría ser","condujiste");
  says("¿Cómo se escribe kasa?","Se escribe «casa».");
  says("¿Cómo se escribe satisfacieron?","Se escribe «satisficieron».");
  says("¿Cómo se escribe yuxtapucieron?","Se escribe «yuxtapusieron».");
  says("¿Está bien escrito casa?","«casa» está bien escrito.");
  says("¿Cómo se escribe murcielago?","murciélago");
  says("¿Se escribe exhuberante o exuberante?","exuberante");
  says("Corregí este texto: Ellos yuxtapucieron las piezas y satisfacieron despasio. Deshilachavamos xqztwk.","yuxtapucieron → yuxtapusieron","satisfacieron → satisficieron","despasio → despacio","Deshilachavamos (¿deshilachamos?), xqztwk.");
  { String out=LocalTools.reply(null,"Corregí este texto: El arbol esta aca.");check(out!=null&&out.contains("árbol → árbol")==false&&out.contains("arbol → árbol")&&out.contains("aca → acá"),"missing accents are still fixed: "+out); }
  { Palabras.Fix f=Palabras.correct("Yuxtapusieron todo.");check(f.changes.isEmpty()&&f.unknown.isEmpty(),"a rare valid word is neither changed nor listed as unknown: "+f.text+" "+f.unknown); }
  { String again=LocalTools.reread(null,"cuanto es la raiz de yuxtapusieron");check(again==null||again.contains("yuxtapusieron"),"re-reading does not touch a valid rare word: "+again); }

  // ---- Tree-sitter: loads and passes its own known case
  check(Syntax.ready&&Syntax.state.equals("activo"),"Tree-sitter loaded and passed its known case: "+Syntax.state);
  String python="import os, sys\nfrom math import sqrt\n\nclass Punto:\n    def __init__(self, x, y):\n        self.x = x\n        self.y = y\n    def mover(self, dx):\n        def dentro():\n            pass\n        self.x += dx\n\ndef área(r):\n    return 3.14 * r * r\n\nprint(\"año\", área(2))\n";
  Syntax.Report p=Syntax.parse(Syntax.PYTHON,python,3000);check(p!=null&&!p.late&&p.problems.isEmpty()&&p.lines==17&&p.nodes>40,"clean Python: "+(p==null?null:p.problems.size()+" "+p.lines+" "+p.nodes));
  check(p.items.size()==5&&p.items.get(0).kind=='C'&&p.items.get(0).name.equals("Punto")&&p.items.get(0).row==4&&p.items.get(1).kind=='M'&&p.items.get(1).name.equals("__init__")&&p.items.get(1).params.equals("(self, x, y)")&&p.items.get(1).depth==1&&p.items.get(3).kind=='F'&&p.items.get(3).name.equals("dentro")&&p.items.get(3).depth==2&&p.items.get(4).name.equals("área")&&p.items.get(4).row==13&&p.items.get(4).depth==0,"classes, methods, nested and top functions with their lines");
  check(p.imports.size()==2&&p.imports.get(0).equals("import os, sys")&&p.imports.get(1).equals("from math import sqrt"),"imports: "+p.imports);
  Syntax.Report broken=Syntax.parse(Syntax.PYTHON,"def suma(a, b):\n    return a + b\n\nprint(\"año\", suma(1, 2)\nx = 3\n",3000);check(broken!=null&&!broken.problems.isEmpty()&&broken.problems.get(0).row>=4&&broken.items.size()==1,"an unclosed parenthesis is found at or after its line, and the function above is still listed");
  Syntax.Report col=Syntax.parse(Syntax.JAVASCRIPT,"let año = \"ñandú\"; let y = f(1, ;\n",3000);check(col!=null&&col.problems.size()==1&&col.problems.get(0).row==1&&col.problems.get(0).column>=31&&col.problems.get(0).column<=33,"columns are counted in letters, not bytes: "+(col==null||col.problems.isEmpty()?null:col.problems.get(0).column));
  Syntax.Report j=Syntax.parse(Syntax.JAVASCRIPT,"import fs from \"fs\";\nclass Caja {\n  abrir(a, b) { return a }\n}\nfunction sumar(a, b) { return a + b }\nconst doble = x => x * 2;\nconst triple = function (z) { return 3 * z };\nfunction* serie() { yield 1 }\n",3000);
  check(j!=null&&j.problems.isEmpty()&&j.items.size()==6&&j.items.get(0).kind=='C'&&j.items.get(1).kind=='M'&&j.items.get(1).name.equals("abrir")&&j.items.get(2).name.equals("sumar")&&j.items.get(2).params.equals("(a, b)")&&j.items.get(3).name.equals("doble")&&j.items.get(3).params.equals("x")&&j.items.get(4).name.equals("triple")&&j.items.get(5).name.equals("serie")&&j.imports.size()==1,"JavaScript: class, method, function, arrow, function expression, generator");
  Syntax.Report k=Syntax.parse(Syntax.C,"#include <stdio.h>\n#include \"mio.h\"\nstruct punto { int x; int y; };\nenum color { ROJO, VERDE };\nstatic int *buscar(int *v, int n) { return v; }\nint main(void) {\n  printf(\"hola\\n\");\n  return 0;\n}\n",3000);
  check(k!=null&&k.problems.isEmpty()&&k.items.size()==4&&k.items.get(0).kind=='S'&&k.items.get(0).name.equals("punto")&&k.items.get(1).kind=='E'&&k.items.get(2).name.equals("buscar")&&k.items.get(2).params.equals("(int *v, int n)")&&k.items.get(3).name.equals("main")&&k.items.get(3).row==6&&k.imports.size()==2,"C: struct, enum, a function returning a pointer, main, includes");
  Syntax.Report semi=Syntax.parse(Syntax.C,"int main(void) {\n  int a = 1\n  return a;\n}\n",3000);check(semi!=null&&semi.problems.size()>=1&&semi.problems.get(0).row>=2&&semi.problems.get(0).row<=3,"a missing semicolon in C");
  // limits: an unknown language, empty text, a huge text and a text that cannot be read in the time given
  check(Syntax.read(3,new byte[]{65},100)==null&&Syntax.read(-1,new byte[]{65},100)==null&&Syntax.read(0,new byte[0],100)==null&&Syntax.read(0,null,100)==null&&Syntax.read(0,new byte[400001],100)==null,"the native side refuses what it should");
  StringBuilder big=new StringBuilder();for(int i=0;i<3000;i++)big.append("def f").append(i).append("(a, b):\n    return [a, b, {\"k\": (a + b) * ").append(i).append("}]\n");
  Syntax.Report many=Syntax.parse(Syntax.PYTHON,big.toString(),8000);check(many!=null&&!many.late&&many.problems.isEmpty()&&many.items.size()>=390&&many.items.size()<=400&&many.lines==6001,"a long file is read, and the list of definitions is capped: "+(many==null?null:many.items.size()));
  StringBuilder deep=new StringBuilder();for(int i=0;i<20000;i++)deep.append('(');Syntax.Report d=Syntax.parse(Syntax.PYTHON,"x = "+deep,8000);check(d!=null,"twenty thousand open parentheses do not break the reader");
  byte[] junk=new byte[5000];new Random(5).nextBytes(junk);for(int l=0;l<3;l++)check(Syntax.read(l,junk,2000)!=null,"random bytes are read as broken code, without failing");
  // two threads at once
  final String py2=python;final boolean[] fine={true};Thread[] ts=new Thread[4];for(int i=0;i<4;i++){ts[i]=new Thread(){public void run(){for(int n=0;n<60;n++){Syntax.Report q=Syntax.parse(Syntax.PYTHON,py2,3000);if(q==null||q.items.size()!=5||!Spell.ok("casa")||Spell.ok("kasa"))fine[0]=false;}}};ts[i].start();}for(Thread t:ts)t.join();check(fine[0],"four threads use both libraries at once");

  // ---- in the chat: pasted code
  String out=code("Revisá este código:\n"+python,"Leí ese código como Python","17 líneas","No encontré errores de sintaxis","clase Punto — línea 4","  · método __init__(self, x, y) — línea 5","    · función dentro() — línea 9","· función área(r) — línea 13","import os, sys","No lo ejecuto");
  code("def suma(a, b):\n    return a + b\n\nprint(suma(1, 2)\ny = 3\n","Python","problema","línea","función suma(a, b) — línea 1");
  code("¿Qué tiene mal este programa en C?\n#include <stdio.h>\nint main(void) {\n  printf(\"hola\")\n  return 0;\n}\n","Leí ese código como C:","falta «;»","función main(void) — línea 2","#include <stdio.h>");
  code("function saludar(nombre) {\n  console.log(\"hola \" + nombre);\n}\nconst doble = x => x * 2;\n","JavaScript (lo deduje","No encontré errores","función saludar(nombre)","función doble(x)");
  code("Mirá:\n```python\ndef f(x):\n  return x\n```\n¿está bien?","Leí ese código como Python:","función f(x) — línea 1");
  code("```js\nlet a = [1, 2;\n```","JavaScript","problema");
  code("```c\nint doble(int x) { return 2 * x; }\n```","Leí ese código como C:","función doble(int x)");
  code("function f(a) {\n  if (a > 1 {\n    return a;\n  }\n}","JavaScript","problema","línea 2");
  code("for i in range(3):\nprint(i)\n","Python","línea 2","más sangría");
  { String tidy=code("for i in range(3):\n    # nota\n\n    print(i)\nif i:\n\tpass\nd = {\"a\":\n1}\n","Python");check(tidy.contains("No encontré errores"),"indented bodies, a comment line and a dictionary over two lines are fine: "+tidy); }
  check(out.indexOf("Qué define")<out.indexOf("Usa de afuera"),"definitions first, then what it uses from outside");
  // what is not for it: ordinary text in several lines, one line, Java, HTML, SQL, a list, a poem with colons
  notCode("Hola, ¿cómo estás?\nTe quería preguntar algo.\nGracias.");
  notCode("print(\"hola\")");
  notCode("Lista de compras:\n- pan\n- leche\n- huevos");
  notCode("public class Hola {\n  public static void main(String[] a) {\n    System.out.println(\"hola\");\n  }\n}");
  notCode("<html>\n<body>\n<p>hola</p>\n</body>\n</html>");
  notCode("SELECT nombre FROM clientes\nWHERE edad > 30;");
  notCode("Tengo dos preguntas:\n¿cuánto es 2 + 2?\n¿y 3 por 3?");
  notCode("Si llueve mañana:\nme quedo en casa\ny si no, salgo.");
  notCode("x = 3\ny = 4");
  notCode(null);
  // the Android libraries of each kind are in the installer (ARM 64 and 32 bits, and x86-64 for emulators; not 32-bit x86), and the dictionaries too
  Path apk=root.resolve("out/BananaLab-Lite.apk");if(Files.isRegularFile(apk)){try(java.util.zip.ZipFile z=new java.util.zip.ZipFile(apk.toFile())){for(String abi:new String[]{"arm64-v8a","armeabi-v7a","x86_64"})for(String lib:new String[]{"libbananaspell.so","libbananasyntax.so"}){java.util.zip.ZipEntry e=z.getEntry("lib/"+abi+"/"+lib);check(e!=null&&e.getSize()>300000,"in the installer: lib/"+abi+"/"+lib);}}}
  for(String abi:new String[]{"arm64-v8a","armeabi-v7a","x86_64"})for(String lib:new String[]{"libbananaspell.so","libbananasyntax.so"}){byte[] b=Files.readAllBytes(root.resolve("native/lib/"+abi+"/"+lib));check(b.length>300000&&b[0]==0x7f&&b[1]=='E'&&b[4]==(abi.contains("64")?2:1)&&(b[18]&255)==(abi.equals("arm64-v8a")?183:abi.equals("armeabi-v7a")?40:abi.equals("x86_64")?62:3),"built for "+abi+": "+lib);}
  for(String n:new String[]{"es_AR.aff","es_AR.dic","es_ES.aff","es_ES.dic","PROCEDENCIA.txt"})check(Files.size(root.resolve("assets/ortografia/"+n))>500,"kept: "+n);
  System.out.println("Stage105NativeCheck OK ("+checks+" checks; rare valid forms the list lacks: "+rare+"/"+forms.length+")");
 }
}
