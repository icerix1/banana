// The same reader without Java, to try it on other processors (qemu): prints "ok" when the known cases come out as expected.
#define BANANA_NO_JNI
#include "syntax.c"
static int has(const char* all, const char* part) { return strstr(all, part) != NULL; }
static char* run(int lang, const char* code) { size_t n = 0; char* out = banana_syntax(lang, code, strlen(code), 2000, &n); if (out) out[n ? n - 1 : 0] = 0; return out; }
// A static Android program for ARM64 needs its thread-local block aligned to 64 bytes; this variable asks for that.
__thread volatile char aligned_block __attribute__((aligned(64), used)) = 1;
int main(void) {
  aligned_block = 1;
  char* good = run(0, "class A:\n  def f(self, x):\n    return x\n");
  char* bad = run(0, "def f(:\n  return 1\n");
  char* js = run(1, "const f = (a) => a + 1;\nlet y = f(1, ;\n");
  char* c = run(2, "#include <stdio.h>\nint main(void){printf(\"hola\")\n return 0;}\n");
  int fine = good && bad && js && c && !has(good, "\nE\t") && has(good, "\nD\t1\tC\t0\t6\t7\t") && has(good, "\nD\t2\tM\t1\t15\t16\t") && has(bad, "\nE\t1\t")
    && has(js, "\nD\t1\tF\t0\t6\t7\t") && has(js, "\nE\t2\t") && has(c, "\nI\t1\t0\t") && has(c, "\nD\t2\tF\t0\t23\t27\t") && has(c, "\nE\t2\t");
  if (!fine) printf("%s\n--\n%s\n--\n%s\n--\n%s\n", good ? good : "(null)", bad ? bad : "(null)", js ? js : "(null)", c ? c : "(null)");
  puts(fine ? "ok" : "FAILED");
  return fine ? 0 : 1;
}
