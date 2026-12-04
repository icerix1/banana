package com.bananalab.tools;
import java.io.PrintWriter;import java.util.ArrayList;
import org.eclipse.jdt.internal.compiler.batch.FileSystem;import org.eclipse.jdt.internal.compiler.batch.Main;
/** Own bridge to the newer Eclipse compiler: above Java 8 it only accepts the classes of a whole JDK as the platform; here the platform is the given jar. */
public final class LibCompiler extends Main {
 private final String boot;
 private LibCompiler(PrintWriter out,PrintWriter err,String boot){super(out,err,false,null,null);this.boot=boot;}
 @Override protected ArrayList<FileSystem.Classpath> handleBootclasspath(ArrayList<String> given,String encoding){ArrayList<FileSystem.Classpath> list=new ArrayList<>();for(String part:boot.split(java.io.File.pathSeparator)){FileSystem.Classpath c=FileSystem.getClasspath(part,encoding,null,this.options,this.releaseVersion);if(c!=null)list.add(c);}return list;}
 public static boolean compile(String[] arguments,String boot,PrintWriter out,PrintWriter err){return new LibCompiler(out,err,boot).compile(arguments);}
}
