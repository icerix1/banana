package com.bananalab.lite;

/** Experimental edition, intentionally separate from the standard Q4 catalog. */
final class ExperimentalEdition {
 static final boolean ENABLED=false; // build.sh changes this only during an explicit experimental build
 static final long TARGET_BYTES=2500000000L;
 static OfflineModels.Pack[] packs(){return new OfflineModels.Pack[]{
  new OfflineModels.Pack("deepseek","DeepSeek R1 Distill 1.5B IQ1_S","mradermacher/DeepSeek-R1-Distill-Qwen-1.5B-i1-GGUF","DeepSeek-R1-Distill-Qwen-1.5B.i1-IQ1_S.gguf","b9fc917f3e7a54d241e1bd5daba7d2950ebabf861e46e1bb4ddcd537ec26497e",513000000L),
  new OfflineModels.Pack("mistral","Ministral 3 3B IQ1_S","unsloth/Ministral-3-3B-Instruct-2512-GGUF","Ministral-3-3B-Instruct-2512-UD-IQ1_S.gguf","b9f4b1a36a158d0a51ee572dfa3c1cff72b1df68961441d56c5f86af18d88ecb",969000000L),
  new OfflineModels.Pack("llama","Llama 3.2 1B IQ2_XXS","ThomasBaruzier/Llama-3.2-1B-Instruct-GGUF","Llama-3.2-1B-Instruct-IQ2_XXS.gguf","feac51d374dd0f1050a978b137a88768299bd8dbe0d59757c77f2e765194040c",447000000L),
  new OfflineModels.Pack("qwen","Qwen3 1.7B IQ1_S","unsloth/Qwen3-1.7B-GGUF","Qwen3-1.7B-UD-IQ1_S.gguf","762cff2d202b1f0af82ba840ba4a66b16b6268d10d72b7ef5bfabda080051ad3",538000000L)
 };}
}
