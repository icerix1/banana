// Runs the kernel on the processor it was compiled for (under qemu for ARM) and compares it with plain scalar code.
#include <stdio.h>
#include <stdlib.h>
#include <math.h>
#include "kernel.h"
int main() {
  unsigned seed = 12345; int checked = 0; double worst = 0;
  for (int m : {1, 2, 3, 4, 5, 7, 8, 15, 16, 17, 31, 64, 160, 480, 640, 4096, 4099}) {
    for (int offset = 0; offset < 4; offset++) {            // unaligned starts too
      float* row = static_cast<float*>(malloc(sizeof(float) * (m + 8))) + offset;
      float* out = static_cast<float*>(malloc(sizeof(float) * (m + 8))) + offset;
      float* want = static_cast<float*>(malloc(sizeof(float) * (m + 8)));
      for (int i = 0; i < m; i++) { seed = seed * 1664525u + 1013904223u; row[i] = (int)(seed >> 8 & 0xffff) / 32768.0f - 1; seed = seed * 1664525u + 1013904223u; out[i] = (int)(seed >> 8 & 0xffff) / 32768.0f - 1; }
      float guard = out[m] = 77.5f; float scale = 0.37f + offset;
      for (int i = 0; i < m; i++) { volatile float product = scale * row[i]; want[i] = out[i] + product; }
      banana_axpy(out, row, scale, m);
      for (int i = 0; i < m; i++) { double d = fabs((double)out[i] - want[i]); if (d > worst) worst = d; if (d > 1e-5) { printf("FAIL m=%d i=%d %g %g\n", m, i, out[i], want[i]); return 1; } }
      if (out[m] != guard) { printf("FAIL wrote past the end m=%d\n", m); return 1; }
      checked += m;
    }
  }
  printf("kernel OK: %d numbers, largest difference %g\n", checked, worst); return 0;
}
