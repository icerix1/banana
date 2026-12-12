#include <jni.h>
#include <llama.h>
#include <algorithm>
#include <chrono>
#include <memory>
#include <mutex>
#include <string>
#include <vector>

// Only a single model/context may exist at once. Java uses UTF-8 byte arrays,
// not JNI modified UTF-8, to preserve accents and other Unicode text.
namespace {
std::mutex gate;
std::once_flag backend;
struct Deadline { std::chrono::steady_clock::time_point end; };
bool expired(void * p) {
    return std::chrono::steady_clock::now() >= static_cast<Deadline *>(p)->end;
}
bool loading(float, void * p) { return !expired(p); }
std::string bytes(JNIEnv * env, jbyteArray a) {
    if (!a) return {};
    std::string s(env->GetArrayLength(a), '\0');
    if (!s.empty()) env->GetByteArrayRegion(a, 0, s.size(), reinterpret_cast<jbyte *>(&s[0]));
    return s;
}
jbyteArray output(JNIEnv * env, const std::string & s) {
    if (s.empty()) return nullptr;
    auto a = env->NewByteArray(s.size());
    if (a) env->SetByteArrayRegion(a, 0, s.size(), reinterpret_cast<const jbyte *>(s.data()));
    return a;
}
}
extern "C" JNIEXPORT jbyteArray JNICALL
Java_com_bananalab_lite_OfflineModels_00024Native_generate(JNIEnv * env, jclass,
    jbyteArray pathBytes, jbyteArray promptBytes, jint context, jint maxTokens, jint threads, jboolean compactKV) {
    std::lock_guard<std::mutex> lock(gate);
    try {
        const std::string path = bytes(env,pathBytes), user = bytes(env,promptBytes);
        if (path.empty() || user.empty() || path.find('\0') != std::string::npos ||
            user.find('\0') != std::string::npos || user.size() > 48000) return nullptr;
        context = std::max(512, std::min(4096, int(context)));
        maxTokens = std::max(1, std::min(512, int(maxTokens)));
        threads = std::max(1, std::min(4, int(threads)));
        Deadline deadline{std::chrono::steady_clock::now() + std::chrono::minutes(3)};
        std::call_once(backend, []{ llama_backend_init(); });
        auto mp = llama_model_default_params();
        mp.n_gpu_layers = 0;
        mp.use_mmap = true;
        mp.use_mlock = false;
        mp.progress_callback = loading;
        mp.progress_callback_user_data = &deadline;
        std::unique_ptr<llama_model, decltype(&llama_model_free)> model(
            llama_model_load_from_file(path.c_str(),mp), llama_model_free);
        if (!model || expired(&deadline)) return nullptr;
        const llama_vocab * vocab = llama_model_get_vocab(model.get());
        const char * tmpl = llama_model_chat_template(model.get(),nullptr);
        if (!vocab || !tmpl) return nullptr;
        llama_chat_message msg{"user",user.c_str()};
        int n = llama_chat_apply_template(tmpl,&msg,1,true,nullptr,0);
        if (n <= 0 || n > 65536) return nullptr;
        std::vector<char> format(n+1);
        int formatted = llama_chat_apply_template(tmpl,&msg,1,true,format.data(),format.size());
        if (formatted <= 0 || formatted > n) return nullptr;
        int need = llama_tokenize(vocab,format.data(),formatted,nullptr,0,true,true);
        if (need >= 0 || -need > context - maxTokens) return nullptr;
        std::vector<llama_token> tokens(-need);
        int actual = llama_tokenize(vocab,format.data(),formatted,tokens.data(),tokens.size(),true,true);
        if (actual <= 0) return nullptr;
        tokens.resize(actual);
        auto cp = llama_context_default_params();
        cp.n_ctx = context;
        cp.n_batch = 256;
        cp.n_ubatch = 128;
        cp.n_threads = threads;
        cp.n_threads_batch = threads;
        cp.abort_callback = expired;
        cp.abort_callback_data = &deadline;
        // Optional experimental KV quantization, not TurboQuant. Default path is unchanged.
        if (compactKV) {
            cp.type_k = GGML_TYPE_Q8_0;
            cp.type_v = GGML_TYPE_Q8_0;
            cp.flash_attn_type = LLAMA_FLASH_ATTN_TYPE_ENABLED;
        }
        std::unique_ptr<llama_context,decltype(&llama_free)> ctx(llama_init_from_model(model.get(),cp),llama_free);
        if (!ctx && compactKV && !expired(&deadline)) {
            auto defaults = llama_context_default_params();
            cp.type_k = defaults.type_k;
            cp.type_v = defaults.type_v;
            cp.flash_attn_type = defaults.flash_attn_type;
            ctx.reset(llama_init_from_model(model.get(),cp));
        }
        if (!ctx) return nullptr;
        std::unique_ptr<llama_sampler,decltype(&llama_sampler_free)> sampler(
            llama_sampler_init_greedy(), llama_sampler_free);
        if (!sampler) return nullptr;
        for (int pos=0; pos<actual;) {
            int count = std::min(256,actual-pos);
            if (expired(&deadline) || llama_decode(ctx.get(),llama_batch_get_one(tokens.data()+pos,count))) return nullptr;
            pos+=count;
        }
        std::string result;
        for (int i=0;i<maxTokens;i++) {
            if (expired(&deadline)) break;
            llama_token t = llama_sampler_sample(sampler.get(),ctx.get(),-1);
            if (llama_vocab_is_eog(vocab,t)) break;
            std::vector<char> piece(256);
            int written=llama_token_to_piece(vocab,t,piece.data(),piece.size(),0,false);
            if (written<0 && -written<65536) {
                piece.resize(-written);
                written=llama_token_to_piece(vocab,t,piece.data(),piece.size(),0,false);
            }
            if (written<0) return nullptr;
            result.append(piece.data(),written);
            if (result.size()>24000) break;
            if (i+1<maxTokens && llama_decode(ctx.get(),llama_batch_get_one(&t,1))) return nullptr;
        }
        return output(env,result);
    } catch (...) { return nullptr; }
}
