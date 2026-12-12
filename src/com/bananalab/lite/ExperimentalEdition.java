package com.bananalab.lite;

import java.util.Arrays;

/** Full profiles are selected in a build checkout by tools/full_experimental.py. */
final class ExperimentalEdition {
 static final boolean ENABLED=false;
 static final boolean EXTENDED=false;
 static final int COMPACT_COUNT=4;
 static final long TARGET_BYTES=EXTENDED?5000000000L:2500000000L;

 static OfflineModels.Pack[] packs(){
  OfflineModels.Pack[] all={
   new OfflineModels.Pack("deepseek","DeepSeek R1 Distill 1.5B IQ1_S","mradermacher/DeepSeek-R1-Distill-Qwen-1.5B-i1-GGUF","DeepSeek-R1-Distill-Qwen-1.5B.i1-IQ1_S.gguf","b9fc917f3e7a54d241e1bd5daba7d2950ebabf861e46e1bb4ddcd537ec26497e",513000000L),
   new OfflineModels.Pack("mistral","Ministral 3 3B IQ1_S","unsloth/Ministral-3-3B-Instruct-2512-GGUF","Ministral-3-3B-Instruct-2512-UD-IQ1_S.gguf","b9f4b1a36a158d0a51ee572dfa3c1cff72b1df68961441d56c5f86af18d88ecb",969000000L),
   new OfflineModels.Pack("llama","Llama 3.2 1B IQ2_XXS","ThomasBaruzier/Llama-3.2-1B-Instruct-GGUF","Llama-3.2-1B-Instruct-IQ2_XXS.gguf","feac51d374dd0f1050a978b137a88768299bd8dbe0d59757c77f2e765194040c",447000000L),
   new OfflineModels.Pack("qwen","Qwen3 1.7B IQ1_S","unsloth/Qwen3-1.7B-GGUF","Qwen3-1.7B-UD-IQ1_S.gguf","762cff2d202b1f0af82ba840ba4a66b16b6268d10d72b7ef5bfabda080051ad3",538000000L),
   new OfflineModels.Pack("coder","Qwen2.5 Coder 0.5B Q4_K_M","bartowski/Qwen2.5-Coder-0.5B-Instruct-GGUF","Qwen2.5-Coder-0.5B-Instruct-Q4_K_M.gguf","0128e77564e43d40682f82d7ebe8a9abdf0c24c8f55fa85629f8cc156b1b6560",398000000L),
   new OfflineModels.Pack("gemma","Gemma 3 270M IT Q4_K_M","unsloth/gemma-3-270m-it-GGUF","gemma-3-270m-it-Q4_K_M.gguf","b1baabd6b729e4041822220d3e648e00d99cac5df86b10dffb77bcccf0688e39",253000000L),
   new OfflineModels.Pack("math","Qwen2.5 Math 1.5B Q4_K_M","bartowski/Qwen2.5-Math-1.5B-Instruct-GGUF","Qwen2.5-Math-1.5B-Instruct-Q4_K_M.gguf","9614a50f03c897028920ca0dc4365da570bf587f9ee7768261216fe370b37e8e",986000000L),
   new OfflineModels.Pack("smol","SmolLM2 360M Instruct Q4_K_M","bartowski/SmolLM2-360M-Instruct-GGUF","SmolLM2-360M-Instruct-Q4_K_M.gguf","2fa3f013dcdd7b99f9b237717fa0b12d75bbb89984cc1274be1471a465bac9c2",271000000L)
  };
  return EXTENDED?all:Arrays.copyOf(all,COMPACT_COUNT);
 }
}
