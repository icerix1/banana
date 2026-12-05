// Banana: the inner loop of the own Transformer (y += x·W) with Eigen's vector kernels (NEON on ARM, SSE on x86).
// Same order of operations as BananaTransformer.linear; rows whose input is zero (half of them after ReLU) are skipped.
// The weights stay in Java as float[][]: nothing is copied or cached here, so on-device training never sees stale numbers.
#include <jni.h>
#include <stdlib.h>
#include "kernel.h"
extern "C" JNIEXPORT jint JNICALL Java_com_bananalab_lite_Fast_linear(JNIEnv* env, jclass, jfloatArray x, jobjectArray w, jfloatArray y) {
  if (!x || !w || !y) return -1;
  const jsize n = env->GetArrayLength(x), m = env->GetArrayLength(y);
  if (n <= 0 || m <= 0 || n > 65536 || m > 1048576 || env->GetArrayLength(w) != n) return -2;
  float* in = static_cast<float*>(malloc(sizeof(float) * (static_cast<size_t>(n) + m)));
  if (!in) return -3;
  float* out = in + n;
  env->GetFloatArrayRegion(x, 0, n, in);
  env->GetFloatArrayRegion(y, 0, m, out);
  jint bad = 0;
  for (jsize i = 0; i < n && !bad; i++) {
    const float scale = in[i];
    jfloatArray row = static_cast<jfloatArray>(env->GetObjectArrayElement(w, i));
    if (!row || env->GetArrayLength(row) != m) { bad = -4; if (row) env->DeleteLocalRef(row); break; }
    if (scale != 0.0f) {
      void* p = env->GetPrimitiveArrayCritical(row, nullptr);
      if (!p) bad = -5;
      else {
        banana_axpy(out, static_cast<const float*>(p), scale, m);
        env->ReleasePrimitiveArrayCritical(row, p, JNI_ABORT);
      }
    }
    env->DeleteLocalRef(row);
  }
  if (!bad) env->SetFloatArrayRegion(y, 0, m, out);
  free(in);
  return bad;
}
