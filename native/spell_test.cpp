// Hunspell without Java, to try it on other processors (qemu): spell_test es_AR.aff es_AR.dic prints "ok" when the known cases come out as expected.
#include <stdio.h>
#include <string>
#include <vector>
#include "hunspell.hxx"
static bool offers(Hunspell& h, const char* wrong, const char* right) { for (const std::string& s : h.suggest(wrong)) if (s == right) return true; return false; }
// A static Android program for ARM64 needs its thread-local block aligned to 64 bytes; this variable asks for that.
__thread volatile char aligned_block __attribute__((aligned(64), used)) = 1;
int main(int argc, char** argv) {
  aligned_block = 1;
  if (argc < 3) return 2;
  Hunspell h(argv[1], argv[2]);
  bool fine = h.spell("casa") && h.spell("cantaríamos") && h.spell("murciélago") && !h.spell("kasa") && !h.spell("murcielago") && offers(h, "kasa", "casa") && offers(h, "murcielago", "murciélago") && offers(h, "exhuberante", "exuberante");
  puts(fine ? "ok" : "FAILED");
  return fine ? 0 : 1;
}
