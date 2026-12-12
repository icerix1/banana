package com.bananalab.lite;

/** Specialized assets do not participate in the text council. */
final class FullExtras {
 static final boolean INCLUDED=false;
 static final boolean DIRECT=false;
 static final OfflineModels.Pack[] FILES={
  new OfflineModels.Pack("whisper","Whisper Base Q5","ggerganov/whisper.cpp","ggml-base-q5_1.bin","422f1ae452ade6f30a004d7e5c6a43195e4433bc370bf23fac9cc591f01a8898",59700000L),
  new OfflineModels.Pack("e5","Multilingual E5 Small INT8","Xenova/multilingual-e5-small","onnx/model_quantized.onnx","f80102d3f2a1229f387d3c81909990d8945513e347b0eab049f7de3c6f98c193",118000000L),
  new OfflineModels.Pack("vision","SmolVLM 256M Q4","Mungert/SmolVLM-256M-Instruct-GGUF","SmolVLM-256M-Instruct-q4_k_m.gguf","f30cd2828abe9f42c606e95fc5c97eb4660bc7340c20dbfcce3c7cb04efd1cfc",117000000L),
  new OfflineModels.Pack("projector","Proyector visual de SmolVLM","Mungert/SmolVLM-256M-Instruct-GGUF","SmolVLM-256M-Instruct-q8_0.mmproj","1f0a81b8fa88671e1f4a3094356667775452a1d47c6c7214070fcab606ee51f9",104000000L),
  new OfflineModels.Pack("function","FunctionGemma 270M Q4","unsloth/functiongemma-270m-it-GGUF","functiongemma-270m-it-Q4_K_M.gguf","7474135cf63b5de86bd29d2feb92c644d48e9df5e1ac31550662af373c67d0fc",253000000L)
 };
 static OfflineModels.Pack get(String id){
  for(OfflineModels.Pack p:FILES)if(p.id.equals(id))return p;
  throw new IllegalArgumentException(id);
 }
}
