package com.bananalab.lite;
import java.io.*;import java.nio.file.*;
/** Prints tales from the storyteller exactly as the app would write them. Usage: NarradorSamples raiz [tema…] */
public final class NarradorSamples{
 public static void main(String[] a)throws Exception{BananaTransformer n;try(InputStream in=Files.newInputStream(Paths.get(a[0],"assets/"+Narrador.ASSET))){n=BananaTransformer.container(in);}String[] topics=a.length>1?java.util.Arrays.copyOfRange(a,1,a.length):new String[]{"gato pelota","dragon","oso miel rio","luna",""};long seed=1;for(String t:topics){long start=System.nanoTime();String tale=Narrador.write(n,t,seed++);System.out.println("["+t+"] ("+(System.nanoTime()-start)/1000000+" ms)\n"+tale+"\n");}}
}
