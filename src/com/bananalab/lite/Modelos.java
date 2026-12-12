package com.bananalab.lite;
import android.content.Context;
import android.content.SharedPreferences;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The open models Banana can download and use: which files, from where, how much they weigh and what phone they need. Banana
 *  ships none of them: each one is downloaded once, on request, from its publisher's page on Hugging Face, checked against the
 *  SHA-256 written here and kept in the app's own folder. Every entry was read from the publisher's page on 12/12/2026; all are
 *  Apache-2.0. A model with an «eye» file (mmproj) also looks at images. */
final class Modelos {
 static final class Model {
  final String id, name, about, licence, url, sha, eyeUrl, eyeSha;
  final long size, eyeSize;
  /** Gigabytes of memory the phone should have, counting what Android itself uses. */
  final int ram;
  final boolean code;
  Model(String id, String name, String about, int ram, boolean code, String url, long size, String sha, String eyeUrl, long eyeSize, String eyeSha) {
   this.id = id; this.name = name; this.about = about; this.licence = "Apache-2.0"; this.ram = ram; this.code = code;
   this.url = url; this.size = size; this.sha = sha; this.eyeUrl = eyeUrl; this.eyeSize = eyeSize; this.eyeSha = eyeSha;
  }
  boolean sees() { return eyeUrl != null; }
  long total() { return size + eyeSize; }
  File file(Context c) { return new File(dir(c), id + ".gguf"); }
  File eye(Context c) { return eyeUrl == null ? null : new File(dir(c), id + "-ojo.gguf"); }
  /** Whole and checked: a download only gets its final name after its SHA-256 matched. */
  boolean installed(Context c) { File f = file(c), e = eye(c); return f.isFile() && f.length() == size && (e == null || e.isFile() && e.length() == eyeSize); }
 }
 private static final String HF = "https://huggingface.co/";
 static final Model[] ALL = {
  new Model("qwen-0.8", "Qwen 3.5 0.8B", "el más liviano: responde rápido en casi cualquier teléfono, pero se equivoca seguido", 3, false,
   HF + "ggml-org/Qwen3.5-0.8B-GGUF/resolve/main/Qwen3.5-0.8B-Q4_0.gguf", 563036064L, "57d1997790d1744fba5b40a7317df71ea5e2acee28c47e78f0cce39c0703f8cf",
   HF + "ggml-org/Qwen3.5-0.8B-GGUF/resolve/main/mmproj-Qwen3.5-0.8B-Q8_0.gguf", 115923616L, "6c956be1be0cedf25f0c0452c0ec3d084608a5207ffca064f28ced88ace4d84d"),
  new Model("qwen-2", "Qwen 3.5 2B", "equilibrado para teléfonos de 6 GB", 6, false,
   HF + "unsloth/Qwen3.5-2B-GGUF/resolve/main/Qwen3.5-2B-Q4_K_M.gguf", 1280835840L, "aaf42c8b7c3cab2bf3d69c355048d4a0ee9973d48f16c731c0520ee914699223",
   HF + "unsloth/Qwen3.5-2B-GGUF/resolve/main/mmproj-F16.gguf", 668227264L, "7035e9cb8d7c6a9681d07eef9a364783e86ea4cd73faab2eabb4f43a101830c7"),
  new Model("qwen-4", "Qwen 3.5 4B", "el recomendado para teléfonos de 8 GB o más: razona y escribe bastante mejor", 8, false,
   HF + "ggml-org/Qwen3.5-4B-GGUF/resolve/main/Qwen3.5-4B-Q4_K_M.gguf", 3032091584L, "217002fa8008ef4fc6d548353a3aebef055a96e6ff8e0e2c0953ef8254a89c14",
   HF + "ggml-org/Qwen3.5-4B-GGUF/resolve/main/mmproj-Qwen3.5-4B-Q8_0.gguf", 366894560L, "5a5ba634d46f9888599963bfc52194eadf099e1efdbee46d71957d911cf62654"),
  new Model("gemma-e2", "Gemma 4 E2B", "de Google, pensado para teléfonos; buen castellano", 8, false,
   HF + "ggml-org/gemma-4-E2B-it-GGUF/resolve/main/gemma-4-E2B-it-Q4_0.gguf", 2841481184L, "8e30dff3ac4c8434c49a7036fa15564bdbb6044e42bf04550bf1a096ad7e6a52",
   HF + "ggml-org/gemma-4-E2B-it-GGUF/resolve/main/mmproj-gemma-4-E2B-it-Q8_0.gguf", 557368096L, "042cc2561806cd3b5cb5efb25cab76911e3100c43cc09d854904f921924b1429"),
  new Model("gemma-e4", "Gemma 4 E4B", "el más capaz de la lista; pide un teléfono de 12 GB", 12, false,
   HF + "ggml-org/gemma-4-E4B-it-GGUF/resolve/main/gemma-4-E4B-it-Q4_0.gguf", 4590807392L, "a555b900214b477d8880e7832e0b8925e139b0159640036b09fe472b6f2097f2",
   HF + "ggml-org/gemma-4-E4B-it-GGUF/resolve/main/mmproj-gemma-4-E4B-it-Q8_0.gguf", 559874848L, "9257f21a0f5358204b4a612cff83fad2e56412f4f607f0049331ce60c0cf9d34"),
  new Model("coder-1.5", "Qwen 2.5 Coder 1.5B", "especialista en código, liviano", 4, true,
   HF + "Qwen/Qwen2.5-Coder-1.5B-Instruct-GGUF/resolve/main/qwen2.5-coder-1.5b-instruct-q4_k_m.gguf", 1117320768L, "cc324af070c2ecbfd324a30884d2f951a7ff756aba85cb811a6ec436933bb046", null, 0, null),
  new Model("coder-7", "Qwen 2.5 Coder 7B", "especialista en código, el más capaz; pide un teléfono de 12 GB", 12, true,
   HF + "Qwen/Qwen2.5-Coder-7B-Instruct-GGUF/resolve/main/qwen2.5-coder-7b-instruct-q4_k_m.gguf", 4683073536L, "509287f78cb4d4cf6b3843734733b914b2c158e43e22a7f4bf5e963800894d3c", null, 0, null),
 };

 /** Host checks give their own folder and memory through this. */
 interface Provider { File models(); long memory(); }
 static SharedPreferences prefs(Context c) { return c.getSharedPreferences("banana-modelos", 0); }
 static File dir(Context c) {
  File d;
  if (c instanceof Provider) d = ((Provider) c).models();
  else { d = c.getExternalFilesDir(null); d = new File(d != null ? d : c.getFilesDir(), "modelos"); }
  if (!d.isDirectory()) d.mkdirs();
  return d;
 }
 /** Total memory of the device in bytes. */
 static long memory(Context c) {
  if (c instanceof Provider) return ((Provider) c).memory();
  try {
   android.app.ActivityManager.MemoryInfo info = new android.app.ActivityManager.MemoryInfo();
   ((android.app.ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE)).getMemoryInfo(info);
   return info.totalMem;
  } catch (Throwable e) { return 4L << 30; }
 }
 /** Phones report a little less than what the box says (a «8 GB» phone gives about 7,4), so the comparison rounds up. */
 static int gigas(Context c) { return (int) Math.ceil(memory(c) / (double) (1L << 30) - 0.05); }
 static boolean fits(Context c, Model m) { return gigas(c) >= m.ram; }
 static Model byId(String id) { for (Model m : ALL) if (m.id.equals(id)) return m; return null; }
 static List<Model> installed(Context c) { List<Model> out = new ArrayList<>(); for (Model m : ALL) if (m.installed(c)) out.add(m); return out; }

 /** The model that answers: the one the person chose if it is installed, else the most capable installed one this phone can hold
  *  (any installed one when none fits). For code, a code specialist when there is one. null when nothing is installed. */
 static Model active(Context c, boolean code) {
  if (code) {
   Model chosen = byId(prefs(c).getString("codigo", ""));
   if (chosen != null && chosen.installed(c)) return chosen;
   Model best = null;
   for (Model m : ALL) if (m.code && m.installed(c) && fits(c, m)) best = m;
   if (best != null) return best;
  }
  Model chosen = byId(prefs(c).getString("general", ""));
  if (chosen != null && chosen.installed(c)) return chosen;
  Model best = null, any = null;
  for (Model m : ALL) if (!m.code && m.installed(c)) { any = m; if (fits(c, m)) best = m; }
  if (best == null) best = any;
  if (best == null) for (Model m : ALL) if (m.installed(c)) best = m;
  return best;
 }
 /** A model that looks at images: the active one when it can, else the most capable installed one that can. */
 static Model seeing(Context c) {
  Model main = active(c, false);
  if (main != null && main.sees()) return main;
  Model best = null;
  for (Model m : ALL) if (m.sees() && m.installed(c) && (best == null || fits(c, m))) best = m;
  return best;
 }
 /** What to download first on this phone. */
 static Model suggested(Context c) { Model best = ALL[0]; for (Model m : ALL) if (!m.code && fits(c, m)) best = m; return best.id.equals("gemma-e2") ? byId("qwen-4") : best; }

 static String size(long bytes) { return bytes >= 1000000000L ? String.format(Locale.ROOT, "%.1f GB", bytes / 1e9).replace('.', ',') : Math.round(bytes / 1e6) + " MB"; }
 static String line(Context c, Model m) {
  Model general = active(c, false), code = active(c, true);
  String state = m.installed(c) ? (m == general ? "EN USO" : m == code ? "EN USO para código" : "descargado") : Descarga.partial(c, m) > 0 ? "descarga a medias (" + size(Descarga.partial(c, m)) + ")" : "sin descargar";
  return "· " + m.name + " — " + size(m.total()) + " — " + m.about + (m.sees() ? "; mira imágenes" : "") + ". " + (fits(c, m) ? "" : "Pide " + m.ram + " GB de memoria y este teléfono tiene " + gigas(c) + ". ") + "[" + state + "]";
 }
 static String list(Context c) {
  StringBuilder b = new StringBuilder("Modelos que puedo usar. Corren en el teléfono, sin conexión una vez descargados; no vienen en el instalador.\n");
  for (Model m : ALL) b.append('\n').append(line(c, m));
  Model s = suggested(c);
  b.append("\n\nMotor: ").append(Llm.state).append(". Memoria de este teléfono: ").append(gigas(c)).append(" GB. Lugar libre: ").append(size(dir(c).getUsableSpace())).append('.');
  if (installed(c).isEmpty()) b.append("\nTodavía no hay ninguno descargado, así que no puedo conversar ni leer por vos. Para este teléfono conviene «descargá ").append(s.name).append("».");
  else b.append("\nPara sumar otro: «descargá ").append(s.name).append("». Para elegir: «usá …». Para borrar: «borrá el modelo …».");
  b.append("\nLas descargas esperan Wi-Fi salvo que digas «descargá … con datos».");
  return b.toString();
 }
 /** The model a message names: «qwen 3.5 4b», «qwen 4», «gemma e4», «coder 7», or its id. */
 static Model named(String text) {
  String q = ChatLanguage.normalize(text);
  if (q.contains("coder")) return q.matches(".*\\b7b?\\b.*") ? byId("coder-7") : q.matches(".*\\b1 5b?\\b.*") ? byId("coder-1.5") : null;
  if (q.matches(".*\\bqwen(?: 3 5)? 0 8b?\\b.*")) return byId("qwen-0.8");
  if (q.matches(".*\\bqwen(?: 3 5)? 2b?\\b.*")) return byId("qwen-2");
  if (q.matches(".*\\bqwen(?: 3 5)? 4b?\\b.*")) return byId("qwen-4");
  if (q.matches(".*\\bgemma(?: 4)? e ?2b?\\b.*")) return byId("gemma-e2");
  if (q.matches(".*\\bgemma(?: 4)? e ?4b?\\b.*")) return byId("gemma-e4");
  return null;
 }
 private static final Pattern GET = Pattern.compile("(?:descarga|descargame|baja|bajame|instala|instalame|consegui|trae|traeme)(?: el| un)?(?: modelo)? (.+?)( (?:con|usando) (?:los |mis )?datos(?: moviles)?)?");
 private static final Pattern USE = Pattern.compile("(?:usa|elegi|activa|cambia a|pasa a|quiero usar)(?: el)?(?: modelo)? (.+?)( para (?:el )?codigo| para programar)?");
 private static final Pattern DROP = Pattern.compile("(?:borra|elimina|desinstala|saca)(?: el)? modelo (.+)");

 /** Chat commands about models; null when the message is not one. */
 static BananaEngine.Result handle(Context c, String message) throws Exception {
  String q = ChatLanguage.normalize(message).replaceAll("[.!?¿¡]+$", "").trim();
  if (q.matches("(?:mis |los |ver |mostrame (?:los )?|que )?modelos(?: disponibles| descargados| tenes| hay| de ia)?|estado de(?:l| los) modelos?|que modelo (?:usas|estas usando|tenes)|con que modelo (?:respondes|funcionas)"))
   return MobileCore.say(c, list(c), "modelos");
  if (q.matches("(?:estado|como va|progreso) de la descarga|como va la descarga|cuanto falta(?: para (?:que termine )?la descarga)?")) return MobileCore.say(c, Descarga.status(c), "modelos");
  if (q.matches("(?:cancela|frena|para|pausa|deten|detene) la descarga(?: del modelo)?")) { boolean was = Descarga.cancel(c); return MobileCore.say(c, was ? "Frené la descarga. Lo que ya bajó queda guardado: si la pedís de nuevo, sigue desde ahí." : "No hay una descarga en curso.", "modelos"); }
  if (q.matches("descarga(?:me)? (?:un|el|algun) modelo|descarga(?:me)? el (?:modelo )?recomendado|baja(?:me)? (?:un|el) modelo")) return MobileCore.say(c, Descarga.start(c, suggested(c), false), "modelos");
  if (q.matches("libera (?:la )?memoria(?: del modelo)?|cerra el modelo|descarga el modelo de la memoria")) { Cerebro.release(); return MobileCore.say(c, "Cerré el modelo. Se vuelve a abrir con la próxima pregunta.", "modelos"); }
  Matcher drop = DROP.matcher(q);
  if (drop.matches()) {
   Model m = named(drop.group(1));
   if (m == null) return MobileCore.say(c, "No reconozco ese modelo. Escribí «modelos» para ver los nombres.", "modelos");
   Cerebro.release(); Descarga.cancel(c);
   boolean had = m.file(c).delete(); if (m.eye(c) != null) had |= m.eye(c).delete(); had |= Descarga.forget(c, m);
   return MobileCore.say(c, had ? "Borré " + m.name + " y recuperé " + size(m.total()) + "." : m.name + " no estaba descargado.", "modelos");
  }
  Matcher get = GET.matcher(q);
  if (get.matches()) { Model m = named(get.group(1)); if (m != null) return MobileCore.say(c, Descarga.start(c, m, get.group(2) != null), "modelos"); if (get.group(1).matches(".*\\b(?:qwen|gemma|coder|modelo)\\b.*")) return MobileCore.say(c, "No reconozco ese modelo. Escribí «modelos» para ver los nombres.", "modelos"); }
  Matcher use = USE.matcher(q);
  if (use.matches()) {
   Model m = named(use.group(1));
   if (m == null) return null;
   if (!m.installed(c)) return MobileCore.say(c, m.name + " todavía no está descargado. Decí «descargá " + m.name + "».", "modelos");
   boolean code = use.group(2) != null || m.code;
   prefs(c).edit().putString(code ? "codigo" : "general", m.id).apply();
   Cerebro.release();
   return MobileCore.say(c, "Listo: uso " + m.name + (code ? " para código." : " para conversar y leer.") + (fits(c, m) ? "" : " Este teléfono tiene menos memoria de la que pide: puede andar lento o cerrarse; si pasa, elegí uno más chico."), "modelos");
  }
  return null;
 }
}
