package com.bananalab.lite;
import android.content.Context;
import java.io.*;import java.lang.ref.SoftReference;import java.util.*;
/** Every file the app reads from its installer goes through here. The build keeps some of them compressed with XZ (one by one, or many small
 *  ones together in a bundle; a file equal to another one is kept once) and lists them in «packed.idx.xz»; what comes out of open() is byte for byte the file of the source tree.
 *  A file that is in the installer as it is always wins, so an installer rebuilt on the device with new files needs no new list. */
final class Packed {
 interface Source{InputStream open(String path)throws IOException;}
 /** Set by host checks to read from a folder; null on the device. */
 static Source source;
 static final String INDEX="packed.idx.xz";
 private static Map<String,int[]> where;private static final Map<String,String> copies=new HashMap<>();private static final Set<String> streams=new HashSet<>();private static final List<String> bundles=new ArrayList<>();private static final Map<Integer,SoftReference<byte[]>> loaded=new HashMap<>();
 static InputStream raw(Context c,String path)throws IOException{return source!=null?source.open(path):c.getAssets().open(path);}
 /** XZ for Java, from the app's own code or, in an installer rebuilt on the device, from its library file. */
 static InputStream xz(InputStream in)throws IOException{Class<?> seekable=Libs.xz();if(seekable==null){in.close();throw new IOException("Descompresor XZ no disponible: "+Libs.xzError);}try{return (InputStream)seekable.getClassLoader().loadClass("org.tukaani.xz.XZInputStream").getConstructor(InputStream.class,int.class).newInstance(new BufferedInputStream(in,65536),-1);}catch(java.lang.reflect.InvocationTargetException e){in.close();throw new IOException("XZ: "+e.getCause());}catch(Exception e){in.close();throw new IOException("XZ: "+e);}}
 static synchronized void reset(){where=null;copies.clear();streams.clear();bundles.clear();loaded.clear();}
 private static synchronized Map<String,int[]> index(Context c){if(where!=null)return where;Map<String,int[]> m=new HashMap<>(8192);List<String> names=new ArrayList<>();Map<String,String> same=new HashMap<>();Set<String> flowing=new HashSet<>();
  try(BufferedReader r=new BufferedReader(new InputStreamReader(xz(raw(c,INDEX)),"UTF-8"),65536)){String s;while((s=r.readLine())!=null){String[] p=s.split("\t");if(p[0].equals("d")&&p.length==3)same.put(p[1],p[2]);else if(p[0].equals("x")&&p.length==2)m.put(p[1],new int[]{-1,0,0});else if(p[0].equals("b")&&p.length>=2){names.add(p[1]);if(p.length>2&&p[2].equals("stream"))flowing.add(p[1]);}else if(p[0].equals("f")&&p.length==4&&!names.isEmpty())m.put(p[1],new int[]{names.size()-1,Integer.parseInt(p[2]),Integer.parseInt(p[3])});}}catch(FileNotFoundException none){m.clear();names.clear();}catch(Throwable e){return new HashMap<>();}
  bundles.clear();bundles.addAll(names);copies.clear();copies.putAll(same);streams.clear();streams.addAll(flowing);where=m;return m;}
 private static byte[] bundle(Context c,int id)throws IOException{synchronized(loaded){SoftReference<byte[]> held=loaded.get(id);byte[] all=held==null?null:held.get();if(all!=null)return all;}ByteArrayOutputStream out=new ByteArrayOutputStream(1<<20);byte[] b=new byte[65536];int n;try(InputStream in=xz(raw(c,bundles.get(id)))){while((n=in.read(b))>0)out.write(b,0,n);}byte[] all=out.toByteArray();synchronized(loaded){loaded.put(id,new SoftReference<>(all));}return all;}
 /** A few large files that resemble each other share one stream: this reads through it up to the wanted one, without holding it in memory. */
 private static final class Part extends InputStream{final InputStream in;long skip,left;Part(InputStream in,long skip,long left){this.in=in;this.skip=skip;this.left=left;}
  private void start()throws IOException{byte[] b=null;while(skip>0){long n=in.skip(skip);if(n<=0){if(b==null)b=new byte[65536];n=in.read(b,0,(int)Math.min(b.length,skip));if(n<0)throw new IOException("Paquete dañado.");}skip-=n;}}
  public int read()throws IOException{byte[] one=new byte[1];return read(one,0,1)<0?-1:one[0]&255;}
  public int read(byte[] b,int off,int len)throws IOException{start();if(left<=0)return -1;if(len==0)return 0;int n=in.read(b,off,(int)Math.min(len,left));if(n<0)throw new IOException("Paquete dañado.");left-=n;return n;}
  public int available(){return (int)Math.min(left,Integer.MAX_VALUE);}
  public void close()throws IOException{in.close();}}
 static boolean packed(Context c,String path){return index(c).containsKey(path)||copies.containsKey(path);}
 static InputStream open(Context c,String path)throws IOException{int[] w=index(c).get(path);String same=copies.get(path);if(w==null&&same==null)return raw(c,path);try{return raw(c,path);}catch(IOException absent){}
  if(w==null)return open(c,same);
  if(w[0]<0)return xz(raw(c,path+".xz"));String name;synchronized(Packed.class){name=bundles.get(w[0]);}if(streams.contains(name))return new Part(xz(raw(c,name)),w[1],w[2]);byte[] all=bundle(c,w[0]);if(w[1]<0||w[2]<0||w[1]+w[2]>all.length)throw new IOException("Paquete dañado: "+path);return new ByteArrayInputStream(all,w[1],w[2]);}
}
