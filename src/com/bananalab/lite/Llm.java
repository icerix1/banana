package com.bananalab.lite;
/** The native door to the open models Banana downloads (GGUF files run by llama.cpp, see native/llm.cpp). Nothing here knows which
 *  model it is; Modelos chooses the files and Cerebro writes the prompts. When the library does not load, ready is false and the
 *  app says so instead of answering. */
final class Llm {
 /** Receives the answer while it is being written, in whole UTF-8 characters. Returning false stops the answer there. */
 interface Sink { boolean piece(byte[] utf8); }
 static volatile String state = "sin probar";
 static final boolean ready = start();
 static native long open(byte[] model, byte[] mmproj, int context, int threads);
 static native byte[] ask(long handle, byte[][] roles, byte[][] texts, byte[] image, int maxTokens, float temperature, Sink sink);
 static native int count(long handle, byte[] text);
 static native boolean sees(long handle);
 static native void stop(long handle);
 static native void close(long handle);
 static native String error();
 static byte[] utf(String s) { try { return s == null ? null : s.getBytes("UTF-8"); } catch (java.io.UnsupportedEncodingException e) { throw new IllegalStateException(e); } }
 static String text(byte[] b) { try { return b == null ? null : new String(b, "UTF-8"); } catch (java.io.UnsupportedEncodingException e) { throw new IllegalStateException(e); } }
 /** arm64 phones from 2018 on (dot product and half floats) get the faster build; the rest, and every failure to tell, the plain one. */
 static boolean modern() {
  try {
   boolean arm64 = false; for (String abi : android.os.Build.SUPPORTED_ABIS) { arm64 = "arm64-v8a".equals(abi); break; }
   if (!arm64) return false;
   try (java.io.BufferedReader in = new java.io.BufferedReader(new java.io.FileReader("/proc/cpuinfo"))) {
    String line; while ((line = in.readLine()) != null) if (line.startsWith("Features")) { String f = " " + line.substring(line.indexOf(':') + 1) + " "; return f.contains(" asimddp ") && f.contains(" fphp ") && f.contains(" asimdhp "); }
   }
  } catch (Throwable ignored) {}
  return false;
 }
 private static boolean start() {
  try { String path = System.getProperty("banana.llm"); if (path != null) System.load(path); else System.loadLibrary(modern() ? "bananallm82" : "bananallm"); }
  catch (Throwable e) { state = "no cargó (" + e.getClass().getSimpleName() + ")"; return false; }
  try { if (open(utf("/no/existe.gguf"), null, 512, 1) != 0 || error().isEmpty()) { state = "cargó pero la prueba no coincide"; return false; } }
  catch (Throwable e) { state = "cargó pero falló la prueba (" + e.getClass().getSimpleName() + ")"; return false; }
  state = "activo"; return true;
 }
}
