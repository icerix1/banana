package com.bananalab.lite;
import android.content.Context;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;

/** Downloads a model's files, one model at a time. A download can be cut at any moment and goes on later from the byte it reached
 *  (file «….part»); a file only takes its final name after its whole SHA-256 matched the one in Modelos, so a damaged or altered
 *  file is never opened. In the app, ModelService runs this in the foreground with a visible notice. */
final class Descarga {
 /** Opens the address from a byte on. answer[0] receives the HTTP code: 206 when it continues from there, 200 when it starts over. */
 interface Opener { InputStream open(String url, long from, int[] answer) throws IOException; }
 interface Progress { void at(long done, long total); }
 static final Opener NETWORK = new Opener() {
  public InputStream open(String address, long from, int[] answer) throws IOException {
   HttpURLConnection h = (HttpURLConnection) new URL(address).openConnection();
   h.setConnectTimeout(20000); h.setReadTimeout(60000); h.setInstanceFollowRedirects(true);
   h.setRequestProperty("User-Agent", "Banana"); h.setRequestProperty("Accept-Encoding", "identity");
   if (from > 0) h.setRequestProperty("Range", "bytes=" + from + "-");
   answer[0] = h.getResponseCode();
   if (answer[0] == 416) { h.disconnect(); return null; }
   if (answer[0] != 200 && answer[0] != 206) { h.disconnect(); throw new IOException("el servidor respondió " + answer[0]); }
   return h.getInputStream();
  }
 };
 static volatile String running = "", note = "";
 static volatile long done, total;
 static volatile boolean stop;
 static volatile Thread worker;

 static File part(File whole) { return new File(whole.getPath() + ".part"); }
 static long partial(Context c, Modelos.Model m) { long n = part(m.file(c)).length(); if (m.eye(c) != null) n += part(m.eye(c)).length(); if (n > 0 && m.file(c).isFile()) n += m.file(c).length(); return n; }
 static boolean forget(Context c, Modelos.Model m) { boolean had = part(m.file(c)).delete(); if (m.eye(c) != null) had |= part(m.eye(c)).delete(); return had; }
 static String sha(File f) throws Exception {
  MessageDigest d = MessageDigest.getInstance("SHA-256");
  try (InputStream in = new FileInputStream(f)) { byte[] b = new byte[1 << 16]; for (int n; (n = in.read(b)) > 0;) { d.update(b, 0, n); if (stop || Thread.currentThread().isInterrupted()) throw new IOException("cancelado"); } }
  StringBuilder s = new StringBuilder(); for (byte x : d.digest()) s.append(String.format("%02x", x)); return s.toString();
 }
 /** One file: goes on from what «.part» already holds, checks size and SHA-256, renames. */
 static void file(String url, File whole, long size, String sha, Opener opener, Progress progress, long before, long all) throws Exception {
  if (whole.isFile() && whole.length() == size) { progress.at(before + size, all); return; }
  whole.delete();
  File part = part(whole);
  if (part.length() > size) part.delete();
  for (int attempt = 0; part.length() < size; attempt++) {
   long from = part.length(); int[] answer = {0};
   try (InputStream in = opener.open(url, from, answer)) {
    if (in == null) { part.delete(); continue; }
    try (RandomAccessFile out = new RandomAccessFile(part, "rw")) {
     if (answer[0] == 200) { out.setLength(0); from = 0; }
     out.seek(from);
     byte[] b = new byte[1 << 16]; long at = from;
     for (int n; (n = in.read(b)) > 0;) {
      if (at + n > size) throw new IOException("el archivo es más grande de lo esperado");
      out.write(b, 0, n); at += n; progress.at(before + at, all);
      if (stop || Thread.currentThread().isInterrupted()) throw new InterruptedException("cancelado");
     }
    }
   } catch (InterruptedException cancelled) { throw cancelled;
   } catch (IOException cut) { if (part.length() <= from && attempt >= 4) throw cut; if (stop) throw new InterruptedException("cancelado"); Thread.sleep(Math.min(30000, 2000L * (attempt + 1))); }
   if (attempt >= 40) throw new IOException("la conexión se cortó demasiadas veces");
  }
  note = "Comprobando el archivo…";
  if (!sha(part).equals(sha)) { part.delete(); throw new IOException("el archivo descargado no coincide con el publicado; lo borré"); }
  if (!part.renameTo(whole)) throw new IOException("no pude guardar el archivo");
 }
 /** Both files of a model. Blocks until done; throws InterruptedException when cancelled (what was downloaded stays). */
 static void fetch(Context c, Modelos.Model m, Opener opener, Progress progress) throws Exception {
  file(m.url, m.file(c), m.size, m.sha, opener, progress, 0, m.total());
  if (m.eyeUrl != null) file(m.eyeUrl, m.eye(c), m.eyeSize, m.eyeSha, opener, progress, m.size, m.total());
 }
 static String status(Context c) {
  Modelos.Model m = Modelos.byId(running);
  if (m == null) return note.isEmpty() ? "No hay una descarga en curso." : note;
  return "Descargando " + m.name + ": " + Modelos.size(done) + " de " + Modelos.size(total) + (total > 0 ? " (" + (done * 100 / total) + " %)" : "") + ". " + note;
 }
 static boolean cancel(Context c) {
  boolean was = !running.isEmpty();
  stop = true; Thread t = worker; if (t != null) t.interrupt();
  Modelos.prefs(c).edit().remove("pendiente").apply();
  return was;
 }
 /** Runs in the calling thread (the service's worker, or a host check). */
 static void run(Context c, Modelos.Model m, Opener opener, final Progress seen) {
  running = m.id; done = Descarga.partial(c, m); total = m.total(); stop = false; note = ""; worker = Thread.currentThread();
  try {
   fetch(c, m, opener, new Progress() { public void at(long d, long t) { done = d; total = t; if (seen != null) seen.at(d, t); } });
   Modelos.prefs(c).edit().remove("pendiente").apply();
   note = "Terminé de descargar " + m.name + ". Ya lo puedo usar.";
  } catch (InterruptedException cancelled) { note = "Descarga de " + m.name + " en pausa en " + Modelos.size(partial(c, m)) + ".";
  } catch (Throwable failed) { note = "No pude terminar la descarga de " + m.name + ": " + (failed.getMessage() == null ? failed.getClass().getSimpleName() : failed.getMessage()) + ". Lo que bajó queda guardado; pedila de nuevo para seguir.";
  } finally { running = ""; worker = null; Thread.interrupted(); }
 }
 /** What the chat answers to «descargá …»; in the app it starts the foreground service. */
 static String start(Context c, Modelos.Model m, boolean mobileData) {
  if (m.installed(c)) return m.name + " ya está descargado." + (Modelos.active(c, m.code) == m ? "" : " Para usarlo decí «usá " + m.name + "».");
  if (!running.isEmpty()) return running.equals(m.id) ? status(c) : "Ya estoy descargando " + Modelos.byId(running).name + ". Cuando termine pedime este, o decí «cancelá la descarga».";
  long need = m.total() - partial(c, m) + (64L << 20), free = Modelos.dir(c).getUsableSpace();
  if (free < need) return "No hay lugar: " + m.name + " necesita " + Modelos.size(need) + " libres y quedan " + Modelos.size(free) + ".";
  String warn = Modelos.fits(c, m) ? "" : "\nAviso: pide " + m.ram + " GB de memoria y este teléfono tiene " + Modelos.gigas(c) + "; puede andar lento o cerrarse.";
  if (c instanceof Modelos.Provider) return "Descarga de " + m.name + " pedida (" + Modelos.size(m.total()) + ")." + warn;
  try {
   android.net.ConnectivityManager net = (android.net.ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE);
   android.net.NetworkInfo info = net == null ? null : net.getActiveNetworkInfo();
   if (info == null || !info.isConnected()) return "No hay conexión. Cuando la haya, pedime de nuevo «descargá " + m.name + "».";
   if (net.isActiveNetworkMetered() && !mobileData) return "Estás con datos móviles y " + m.name + " pesa " + Modelos.size(m.total()) + ". Conectate a Wi-Fi y pedímelo de nuevo, o decí «descargá " + m.name + " con datos».";
   Modelos.prefs(c).edit().putString("pendiente", m.id).putBoolean("datos", mobileData).apply();
   android.content.Intent service = new android.content.Intent(c, ModelService.class);
   if (android.os.Build.VERSION.SDK_INT >= 26) c.startForegroundService(service); else c.startService(service);
  } catch (Throwable e) { return "No pude empezar la descarga: " + e.getClass().getSimpleName() + "."; }
  return "Empecé a descargar " + m.name + " (" + Modelos.size(m.total()) + ") desde la página de su autor en Hugging Face. Sigue aunque cierres Banana; el avance está en el aviso de arriba y en «estado de la descarga». Si se corta, continúa desde donde quedó." + warn;
 }
}
