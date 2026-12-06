// Banana: spelling with Hunspell 1.7.2 (used here under MPL 1.1; the library itself is not modified).
// Words go in and out as UTF-8 bytes. One dictionary per handle; Java calls are serialised by Spell.java.
#include <jni.h>
#include <string>
#include <vector>
#include "hunspell.hxx"
static bool text(JNIEnv* env, jbyteArray a, std::string& out) {
  if (!a) return false;
  const jsize n = env->GetArrayLength(a);
  if (n <= 0 || n > 200) return false;
  out.resize(static_cast<size_t>(n));
  env->GetByteArrayRegion(a, 0, n, reinterpret_cast<jbyte*>(&out[0]));
  return true;
}
extern "C" JNIEXPORT jlong JNICALL Java_com_bananalab_lite_Spell_open(JNIEnv* env, jclass, jstring aff, jstring dic) {
  if (!aff || !dic) return 0;
  const char* a = env->GetStringUTFChars(aff, nullptr);
  const char* d = env->GetStringUTFChars(dic, nullptr);
  Hunspell* h = nullptr;
  try { if (a && d) h = new Hunspell(a, d); } catch (...) { h = nullptr; }
  if (a) env->ReleaseStringUTFChars(aff, a);
  if (d) env->ReleaseStringUTFChars(dic, d);
  return reinterpret_cast<jlong>(h);
}
extern "C" JNIEXPORT jint JNICALL Java_com_bananalab_lite_Spell_check(JNIEnv* env, jclass, jlong handle, jbyteArray word) {
  std::string w;
  if (!handle || !text(env, word, w)) return -1;
  try { return reinterpret_cast<Hunspell*>(handle)->spell(w) ? 1 : 0; } catch (...) { return -2; }
}
extern "C" JNIEXPORT jbyteArray JNICALL Java_com_bananalab_lite_Spell_suggest(JNIEnv* env, jclass, jlong handle, jbyteArray word) {
  std::string w, all;
  if (!handle || !text(env, word, w)) return nullptr;
  try {
    const std::vector<std::string> list = reinterpret_cast<Hunspell*>(handle)->suggest(w);
    for (size_t i = 0; i < list.size() && i < 12; i++) { if (i) all += '\n'; all += list[i]; }
  } catch (...) { return nullptr; }
  jbyteArray out = env->NewByteArray(static_cast<jsize>(all.size()));
  if (out && !all.empty()) env->SetByteArrayRegion(out, 0, static_cast<jsize>(all.size()), reinterpret_cast<const jbyte*>(all.data()));
  return out;
}
extern "C" JNIEXPORT void JNICALL Java_com_bananalab_lite_Spell_close(JNIEnv*, jclass, jlong handle) {
  if (handle) delete reinterpret_cast<Hunspell*>(handle);
}
