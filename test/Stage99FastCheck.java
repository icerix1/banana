package com.bananalab.lite;
import java.io.*;import java.nio.file.*;import java.util.*;import java.util.zip.*;
/** Banana 0.93: the inner sums of the own Transformer in native code (Eigen). Same numbers as Java, checked on this machine through JNI;
 *  the ARM builds of the numeric kernel are checked apart under an emulator (VALIDACION-0.93.md). Needs EIGEN_DIR (eigen-3.4.0) and g++. */
public final class Stage99FastCheck {
 static int checks;
 static void check(boolean ok,String what){checks++;if(!ok)throw new AssertionError(what);}
 static float[] plain(float[] x,float[][] w,float[] b){float[] y=b.clone();for(int i=0;i<x.length;i++)for(int j=0;j<y.length;j++)y[j]+=x[i]*w[i][j];return y;}
 public static void main(String[] args)throws Exception{
  final String r=args.length>0?args[0]:".";Path root=Paths.get(r);String eigen=System.getenv("EIGEN_DIR");if(eigen==null||!Files.isDirectory(Paths.get(eigen,"Eigen")))throw new AssertionError("EIGEN_DIR must point to eigen-3.4.0 to build the library for this machine");
  Path lib=Files.createTempDirectory("banana-fast").resolve("libbananafast.so");String home=System.getProperty("java.home");Process build=new ProcessBuilder("g++","-O3","-fPIC","-shared","-fno-exceptions","-fno-rtti","-I"+home+"/include","-I"+home+"/include/linux","-I"+eigen,root.resolve("native/fast.cpp").toString(),"-o",lib.toString()).redirectErrorStream(true).start();String log=new String(build.getInputStream().readAllBytes(),"UTF-8");check(build.waitFor()==0,"the library builds for this machine: "+log);
  System.setProperty("banana.fast",lib.toString());check(Fast.ready&&Fast.state.equals("activo"),"loaded and passed its own known case: "+Fast.state);
  // Same numbers as the Java loop, for many shapes, with zeros in the input
  Random random=new Random(5);int compared=0;for(int[] shape:new int[][]{{1,1},{3,5},{160,480},{160,160},{160,640},{640,160},{160,4096},{37,53},{512,2048}}){int n=shape[0],m=shape[1];float[] x=new float[n],b=new float[m];float[][] w=new float[n][m];for(int i=0;i<n;i++){x[i]=random.nextInt(3)==0?0:random.nextFloat()*2-1;for(int j=0;j<m;j++)w[i][j]=random.nextFloat()*2-1;}for(int j=0;j<m;j++)b[j]=random.nextFloat();float[] want=plain(x,w,b),got=b.clone();check(Fast.linear(x,w,got)==0,"accepted "+n+"×"+m);for(int j=0;j<m;j++){if(Math.abs(got[j]-want[j])>1e-4f*(1+Math.abs(want[j])))throw new AssertionError("different sum at "+n+"×"+m+" ["+j+"]: "+got[j]+" / "+want[j]);compared++;}}checks++;
  // Wrong shapes are refused and nothing is written
  float[] y={1,2,3};check(Fast.linear(new float[2],new float[3][3],y)<0&&Fast.linear(new float[2],new float[][]{{1,1,1},{1,1}},y)<0&&Fast.linear(new float[2],new float[][]{{1,1,1},null},y)<0&&y[0]==1&&y[1]==2&&y[2]==3,"wrong shapes refused, output untouched");
  try{Fast.linear(null,new float[1][1],y);checks++;}catch(Throwable e){throw new AssertionError("null must be an error code, not a crash: "+e);}
  // The whole model gives the same answer with and without it
  Packed.reset();Packed.source=new Packed.Source(){public InputStream open(String p)throws IOException{return new FileInputStream(r+"/assets/"+p);}};BananaTransformer model;try(InputStream in=new FileInputStream(r+"/assets/lengua1/lengua1.bin")){model=BananaTransformer.container(in);}
  List<Integer> tokens=model.encode("el sol sale por el este y se pone por el oeste todos los dias",40);check(tokens.size()>8,"a sentence to read");float[][] both=new float[2][];long[] time=new long[2];
  for(int pass=0;pass<4;pass++){int k=pass%2;BananaTransformer.fast=k==1;long start=System.nanoTime();BananaTransformer.Session s=model.session();float[] logits=null;for(int t:tokens)logits=s.step(t);time[k]=System.nanoTime()-start;both[k]=logits;}
  BananaTransformer.fast=Fast.ready;float worst=0;int best0=0,best1=0;for(int i=0;i<both[0].length;i++){worst=Math.max(worst,Math.abs(both[0][i]-both[1][i]));if(both[0][i]>both[0][best0])best0=i;if(both[1][i]>both[1][best1])best1=i;}check(worst<1e-3f&&best0==best1,"the model predicts the same with native sums: largest difference "+worst);
  // The installer carries the four builds, and they are what they say
  int[][] machines={{183,2},{40,1},{62,2},{3,1}};String[] abis={"arm64-v8a","armeabi-v7a","x86_64","x86"};try(ZipFile apk=new ZipFile(root.resolve("out/BananaLab-Lite.apk").toFile())){for(int i=0;i<abis.length;i++){ZipEntry e=apk.getEntry("lib/"+abis[i]+"/libbananafast.so");check(e!=null,"in the installer: "+abis[i]);byte[] so;try(InputStream in=apk.getInputStream(e)){so=in.readAllBytes();}check(Arrays.equals(so,Files.readAllBytes(root.resolve("native/lib/"+abis[i]+"/libbananafast.so"))),"same bytes as the repository: "+abis[i]);check(so[0]==0x7f&&so[1]=='E'&&so[2]=='L'&&so[3]=='F'&&so[4]==machines[i][1]&&((so[18]&255)|(so[19]&255)<<8)==machines[i][0],"built for "+abis[i]);check(new String(so,"ISO-8859-1").contains("Java_com_bananalab_lite_Fast_linear"),"exports the function: "+abis[i]);check(so.length<40000,"small: "+so.length);}}
  String source=new String(Files.readAllBytes(root.resolve("src/com/bananalab/lite/BananaTransformer.java")),"UTF-8");check(source.contains("Fast.linear(x,w,y)==0)return y;for(int i=0;i<x.length;i++)"),"the Java loop stays as the fallback");
  Packed.source=null;Packed.reset();System.out.println("Stage99FastCheck OK ("+checks+" checks; "+compared+" sums compared; this machine: Java "+time[0]/1000000+" ms, native "+time[1]/1000000+" ms for "+tokens.size()+" tokens)");
 }
}
