package com.bananalab.lite;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import java.util.zip.Inflater;
import org.json.*;

/** BNC1 indexed, bounded, reversible block decoder. No native code or model execution. */
final class NeuralArchive implements Closeable {
 static final int BLOCK=1<<20, MAX_HEADER=16<<20, MAX_BLOCKS=32768;
 static final class Member {
  final String name,sha;final long size;final int[] blocks;
  Member(JSONObject j,int chunks)throws Exception{
   name=j.getString("name");sha=j.getString("sha256");size=j.getLong("size");
   if(name.isEmpty()||name.equals(".")||name.equals("..")||name.contains("/")||name.contains("\\")||!validHash(sha)||size<0)throw new IOException("Miembro BNC inválido.");
   JSONArray a=j.getJSONArray("blocks");if(a.length()>MAX_BLOCKS)throw new IOException("Demasiados bloques.");
   blocks=new int[a.length()];for(int i=0;i<blocks.length;i++){blocks[i]=a.getInt(i);if(blocks[i]<0||blocks[i]>=chunks)throw new IOException("Referencia BNC inválida.");}
  }
 }
 static final class Chunk{
  final long offset;final int stored,size;final String codec,transform,sha;
  Chunk(JSONObject j)throws Exception{
   offset=j.getLong("offset");stored=j.getInt("stored");size=j.getInt("size");
   codec=j.getString("codec");transform=j.getString("transform");sha=j.getString("sha256");
   if(offset<0||stored<=0||stored>size||size>BLOCK||!validHash(sha)||!Arrays.asList("raw","zlib","xz","rans").contains(codec)||!Arrays.asList("none","delta","shuffle16","bits").contains(transform))throw new IOException("Bloque BNC inválido.");
  }
 }
 final RandomAccessFile in;final long base;final Chunk[] chunks;final List<Member> members=new ArrayList<>();
 NeuralArchive(File file)throws Exception{
  in=new RandomAccessFile(file,"r");
  try{
   if(in.readInt()!=0x424e4331)throw new IOException("No es un archivo BNC1.");
   int n=in.readInt();if(n<=0||n>MAX_HEADER||n>in.length()-8)throw new IOException("Cabecera BNC inválida.");
   byte[] h=new byte[n];in.readFully(h);
   JSONObject j=new JSONObject(new String(h,StandardCharsets.UTF_8));
   if(j.getInt("version")!=1||j.getInt("block_size")!=BLOCK)throw new IOException("Versión BNC incompatible.");
   base=in.getFilePointer();JSONArray a=j.getJSONArray("chunks");if(a.length()>MAX_BLOCKS)throw new IOException("Demasiados bloques.");
   chunks=new Chunk[a.length()];long offset=0;
   for(int i=0;i<chunks.length;i++){Chunk c=new Chunk(a.getJSONObject(i));if(c.offset!=offset)throw new IOException("Offset BNC inválido.");offset+=c.stored;chunks[i]=c;}
   if(offset!=in.length()-base)throw new IOException("Tamaño BNC inválido.");
   JSONArray files=j.getJSONArray("files");if(files.length()==0||files.length()>32)throw new IOException("Cantidad de miembros inválida.");
   Set<String> names=new HashSet<>();
   for(int i=0;i<files.length();i++){
    Member m=new Member(files.getJSONObject(i),chunks.length);long total=0;
    for(int b:m.blocks)total+=chunks[b].size;
    if(total!=m.size||!names.add(m.name))throw new IOException("Miembro BNC inconsistente.");
    members.add(m);
   }
  }catch(Exception e){in.close();throw e;}
 }
 static boolean validHash(String s){return s.matches("[a-f0-9]{64}");}
 static String hex(byte[] b){StringBuilder s=new StringBuilder();for(byte x:b)s.append(String.format(Locale.ROOT,"%02x",x&255));return s.toString();}
 static byte[] inverse(byte[] data,String kind)throws IOException{
  if(kind.equals("none"))return data;
  if(kind.equals("delta")){int v=0;for(int i=0;i<data.length;i++){v^=data[i]&255;data[i]=(byte)v;}return data;}
  if(kind.equals("shuffle16")){
   byte[] out=data.clone();int n=data.length/16*16,stride=n/16;
   for(int j=0;j<16;j++)for(int i=0;i<stride;i++)out[i*16+j]=data[j*stride+i];
   return out;
  }
  if(kind.equals("bits")){
   for(int p=0;p+8<=data.length;p+=8){
    long x=0;for(int i=0;i<8;i++)x|=(long)(data[p+i]&255)<<(8*i);
    long t=(x^(x>>>7))&0x00AA00AA00AA00AAL;x^=t^(t<<7);
    t=(x^(x>>>14))&0x0000CCCC0000CCCCL;x^=t^(t<<14);
    t=(x^(x>>>28))&0x00000000F0F0F0F0L;x^=t^(t<<28);
    for(int i=0;i<8;i++)data[p+i]=(byte)(x>>>(8*i));
   }
   return data;
  }
  throw new IOException("Transformación BNC desconocida.");
 }
 private static byte[] inflate(byte[] raw,int size)throws Exception{
  Inflater d=new Inflater();try{
   d.setInput(raw);byte[] out=new byte[size+1];int n=0;
   while(!d.finished()&&n<out.length){int k=d.inflate(out,n,out.length-n);if(k==0&&!d.finished())throw new IOException("Bloque zlib inválido.");n+=k;}
   if(n!=size||!d.finished()||d.getRemaining()!=0)throw new IOException("Tamaño zlib inválido.");
   return Arrays.copyOf(out,size);
  }finally{d.end();}
 }
 private static byte[] unxz(byte[] raw,int size)throws Exception{
  Class<?> seekable=Libs.xz();if(seekable==null)throw new IOException("XZ no disponible.");
  Class<?> cls=seekable.getClassLoader().loadClass("org.tukaani.xz.XZInputStream");
  try(InputStream stream=(InputStream)cls.getConstructor(InputStream.class,int.class).newInstance(new ByteArrayInputStream(raw),65536)){
   byte[] data=new byte[size];new DataInputStream(stream).readFully(data);
   if(stream.read()!=-1)throw new IOException("Bloque XZ demasiado grande.");
   return data;
  }
 }
 private static byte[] unrans(byte[] raw,int size)throws IOException{
  final long low=1L<<23;
  if(raw.length<516)throw new IOException("Tabla rANS truncada.");
  int[] freq=new int[256],starts=new int[256],table=new int[4096];int at=0;
  for(int i=0;i<256;i++){
   int f=((raw[i*2]&255)<<8)|(raw[i*2+1]&255);
   if(f>4096-at)throw new IOException("Frecuencia rANS inválida.");
   freq[i]=f;starts[i]=at;Arrays.fill(table,at,at+f,i);at+=f;
  }
  long x=0;for(int i=512;i<516;i++)x=(x<<8)|(raw[i]&255);
  if(at!=4096||x<low||x>=low*256)throw new IOException("Estado rANS inválido.");
  int p=516;byte[] out=new byte[size];
  for(int i=0;i<size;i++){
   int slot=(int)(x&4095),symbol=table[slot];out[i]=(byte)symbol;
   x=(long)freq[symbol]*(x>>>12)+slot-starts[symbol];
   while(x<low){if(p>=raw.length)throw new IOException("Bloque rANS truncado.");x=(x<<8)|(raw[p++]&255);}
  }
  if(p!=raw.length||x!=low)throw new IOException("Estado final rANS inválido.");
  return out;
 }
 private byte[] block(Chunk c)throws Exception{
  in.seek(base+c.offset);byte[] raw=new byte[c.stored];in.readFully(raw);
  byte[] plain=c.codec.equals("raw")?raw:c.codec.equals("zlib")?inflate(raw,c.size):c.codec.equals("rans")?unrans(raw,c.size):unxz(raw,c.size);
  if(plain.length!=c.size)throw new IOException("Tamaño BNC incorrecto.");
  plain=inverse(plain,c.transform);
  if(!hex(MessageDigest.getInstance("SHA-256").digest(plain)).equals(c.sha))throw new IOException("SHA-256 de bloque incorrecto.");
  return plain;
 }
 Member member(String sha)throws IOException{
  for(Member m:members)if(m.sha.equals(sha))return m;
  throw new IOException("El archivo BNC no contiene el modelo esperado.");
 }
 void restore(Member m,OutputStream out,OfflineModels.Progress progress)throws Exception{
  MessageDigest digest=MessageDigest.getInstance("SHA-256");long total=0;boolean first=true;
  for(int index:m.blocks){
   if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
   byte[] data=block(chunks[index]);
   if(first){first=false;if(data.length<4||data[0]!=71||data[1]!=71||data[2]!=85||data[3]!=70)throw new IOException("El miembro no es GGUF.");}
   digest.update(data);if(out!=null)out.write(data);total+=data.length;
   if(progress!=null)progress.update(total);
  }
  if(first||total!=m.size||!hex(digest.digest()).equals(m.sha))throw new IOException("SHA-256 del modelo incorrecto.");
 }
 public void close()throws IOException{in.close();}
}
