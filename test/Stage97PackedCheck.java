package com.bananalab.lite;
import java.io.*;import java.nio.file.*;import java.util.*;import java.util.zip.*;
/** Banana 0.90: the installer keeps its files compressed with XZ (one by one or many together) and the app must read every one of them
 *  exactly as it is in the source tree. Also: Wikipedia cut in pieces read without copying, and the XZ reader inside the app's own code. */
public final class Stage97PackedCheck {
 static int checks;
 static void check(boolean ok,String what){checks++;if(!ok)throw new AssertionError(what);}
 static byte[] all(InputStream in)throws IOException{try(InputStream i=in){ByteArrayOutputStream o=new ByteArrayOutputStream();byte[] b=new byte[65536];int n;while((n=i.read(b))>0)o.write(b,0,n);return o.toByteArray();}}
 public static void main(String[] args)throws Exception{
  final Path root=Paths.get(args.length>0?args[0]:"."),plain=root.resolve("assets"),packed=root.resolve("out/assets-packed");
  check(Files.isRegularFile(packed.resolve(Packed.INDEX)),"the build wrote the list of packed files");
  Packed.reset();Packed.source=new Packed.Source(){public InputStream open(String path)throws IOException{Path p=packed.resolve(path);if(!Files.isRegularFile(p))throw new FileNotFoundException(path);return Files.newInputStream(p);}};
  // Every file of the source tree comes out byte for byte
  List<Path> files=new ArrayList<>();try(java.util.stream.Stream<Path> walk=Files.walk(plain)){for(Iterator<Path> i=walk.iterator();i.hasNext();){Path p=i.next();if(Files.isRegularFile(p))files.add(p);}}
  int inBundles=0,alone=0,asIs=0;long plainBytes=0;for(Path p:files){String name=plain.relativize(p).toString().replace(File.separatorChar,'/');byte[] want=Files.readAllBytes(p),got=all(Packed.open(null,name));plainBytes+=want.length;if(!Arrays.equals(want,got))throw new AssertionError("different bytes: "+name);checks++;if(!Packed.packed(null,name)){asIs++;check(Files.isRegularFile(packed.resolve(name)),"a file that is not packed is there as it is: "+name);}else if(Files.isRegularFile(packed.resolve(name+".xz")))alone++;else inBundles++;}
  check(files.size()>4000&&inBundles>4000&&alone>=15&&asIs>=20,"files "+files.size()+": "+inBundles+" in bundles, "+alone+" alone, "+asIs+" as they are");
  long packedBytes=0;try(java.util.stream.Stream<Path> walk=Files.walk(packed)){for(Iterator<Path> i=walk.iterator();i.hasNext();){Path p=i.next();if(Files.isRegularFile(p))packedBytes+=Files.size(p);}}
  check(packedBytes<plainBytes*0.62,"packed "+packedBytes+" of "+plainBytes);
  // What the device replaces when it rebuilds itself is never read from the list: a plain file wins
  check(Packed.packed(null,"code-map.json")||Files.isRegularFile(packed.resolve("code-map.json")),"the code map is in the installer");
  final byte[] fresh="{\"nuevo\":true}".getBytes("UTF-8");final Packed.Source before=Packed.source;Packed.source=new Packed.Source(){public InputStream open(String path)throws IOException{if(path.equals("code-map.json")||path.equals("app-source/Main.java"))return new ByteArrayInputStream(fresh);return before.open(path);}};
  check(Arrays.equals(all(Packed.open(null,"code-map.json")),fresh)&&Arrays.equals(all(Packed.open(null,"app-source/Main.java")),fresh),"a plain file put by a rebuild wins over the packed one");Packed.source=before;
  boolean one=Files.isRegularFile(packed.resolve("pixel-v2/character21.bin.xz"))||Files.isRegularFile(packed.resolve("pixel-v2/character21.bin")),other=Files.isRegularFile(packed.resolve("training/pixel-bank-base.bin.xz"))||Files.isRegularFile(packed.resolve("training/pixel-bank-base.bin"));check(one!=other,"two equal files are kept once");
  try{Packed.open(null,"no/existe.txt").close();check(false,"a missing file must fail");}catch(FileNotFoundException expected){checks++;}
  check(!Packed.packed(null,"java-tools/xz.jar")&&Files.isRegularFile(packed.resolve("java-tools/xz.jar")),"the XZ library file itself is never packed (a rebuilt app needs it to read the rest)");
  // The tools the app extracts are still the files their records describe
  for(String tool:new String[]{"javaparser","words","d8","page","compiler16","xz","apksig","source-lowerer","app-api","android-api"}){String info=new String(all(Packed.open(null,"java-tools/"+tool+"-provenance.json")),"UTF-8");java.security.MessageDigest d=java.security.MessageDigest.getInstance("SHA-256");StringBuilder hex=new StringBuilder();for(byte x:d.digest(all(Packed.open(null,"java-tools/"+tool+".jar"))))hex.append(String.format("%02x",x));check(info.contains("\"sha256\": \""+hex+"\"")||info.contains("\"sha256\":\""+hex+"\""),"identity of "+tool);}
  // Wikipedia in pieces, read through the same door, nothing copied
  check(Saber.ready(null),"the index of Wikipedia opens from the packed files");Saber.Article a=Saber.article("Jorge Luis Borges");check(a!=null&&a.title.equals("Jorge Luis Borges")&&a.text.contains("escritor"),"an article");check(Saber.article("Borges")!=null&&Saber.article("borges").title.equals("Jorge Luis Borges"),"another name leads to it");
  int pieces=0,lines=0;String last="";for(String row:new String(Files.readAllBytes(plain.resolve("saber/indice.txt")),"UTF-8").split("\n")){String[] p=row.split("\t");if(p.length<5)continue;pieces++;check(Files.size(plain.resolve("saber/"+p[1]))<3000000,"a piece is small: "+p[1]);String line=Saber.find(p[2]);check(line!=null&&line.startsWith(p[2]+"\t"),"the first line of each piece is found: "+p[2]);if(p[0].equals("A")){check(Integer.parseInt(p[3])==lines,"article numbers follow");lines+=Integer.parseInt(p[4]);}}
  check(pieces>=15&&lines>190000,"pieces "+pieces+", articles "+lines);check(!Files.exists(plain.resolve("saber/saber.xz")),"the single 26 MB file is gone");
  String[] probe={"argentina","fotosintesis","zurdo","a","zzzz","mercurio","onu","eeuu","perro","1984","ñandu"};for(String k:probe){String line=Saber.find(k);check(line==null||line.startsWith(k+"\t")&&line.split("\t",3).length==3,"a line as before: "+k);}
  // The installer
  Path apk=root.resolve("out/BananaLab-Lite.apk");try(ZipFile zip=new ZipFile(apk.toFile())){check(zip.getEntry("assets/"+Packed.INDEX)!=null&&zip.getEntry("assets/saber/indice.txt")!=null||zip.getEntry("assets/saber/indice.txt.xz")!=null,"the installer carries the list");check(zip.getEntry("assets/java-tools/xz.jar")!=null&&zip.getEntry("assets/saber/saber.xz")==null,"the library file is there, the old file is not");
   int entries=0,xz=0;for(Enumeration<? extends ZipEntry> e=zip.entries();e.hasMoreElements();){ZipEntry z=e.nextElement();entries++;if(z.getName().endsWith(".xz")){xz++;check(z.getMethod()==ZipEntry.STORED,"what is already XZ is not compressed again: "+z.getName());}}check(entries<400&&xz>30,"entries "+entries+", xz "+xz);
   String dex=new String(all(zip.getInputStream(zip.getEntry("classes.dex"))),"ISO-8859-1");check(dex.contains("Lorg/tukaani/xz/XZInputStream;")&&dex.contains("Lcom/bananalab/lite/Packed;"),"the XZ reader is part of the app's own code");
   check(Files.size(apk)<58000000,"installer under 58 MB (52 until 0.97; 0.98 drops the own language models and adds the engine for open models, three native builds): "+Files.size(apk));}
  String source=new String(Files.readAllBytes(root.resolve("src/com/bananalab/lite/Packed.java")),"UTF-8");int direct=0;try(DirectoryStream<Path> d=Files.newDirectoryStream(root.resolve("src/com/bananalab/lite"),"*.java")){for(Path p:d){String t=new String(Files.readAllBytes(p),"UTF-8");if(!p.getFileName().toString().equals("Packed.java")&&t.contains("getAssets()"))direct++;if(t.contains("import org.tukaani")||t.contains("org.tukaani.xz.XZInputStream(")||t.contains("new org.tukaani"))throw new AssertionError("XZ must be reached by name only (a rebuild on the device compiles without it): "+p);}}
  check(direct==0&&source.contains("Libs.xz()"),"every read of an installer file goes through Packed");
  Packed.source=null;Packed.reset();System.out.println("Stage97PackedCheck OK ("+checks+" checks)");
 }
}
