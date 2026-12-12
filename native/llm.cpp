// libbananallm.so: the only door between Banana and the open models it downloads (GGUF files). It wraps llama.cpp (MIT) and its
// multimodal library mtmd, both unmodified; tools/native_build.sh says which commit. Java side: Llm.java.
//   open(model, mmproj|null, n_ctx, n_threads) -> handle (0 on failure; error() says why)
//   ask(handle, roles[], texts[], image|null, max_tokens, temperature, sink) -> the whole answer as UTF-8 bytes, null on failure
//       roles and texts are UTF-8 byte arrays ("system" | "user" | "assistant"); the image (a JPEG or PNG file, as bytes) goes with
//       the LAST user message. sink.piece(bytes) receives the answer as it is written, cut only at whole UTF-8 characters; when it
//       returns false the answer stops there.
//   count(handle, text) -> tokens of a text, to budget the context from Java
//   stop(handle) stops the running ask from another thread; close(handle) frees everything.
// One handle answers one question at a time (ask holds its mutex). Text-only questions keep the common beginning of the previous
// prompt in memory, so a conversation only pays for what is new.
#include <jni.h>
#include <atomic>
#include <mutex>
#include <string>
#include <vector>
#include <cstring>
#include "llama.h"
#include "chat.h"
#include "mtmd.h"
#include "mtmd-helper.h"

namespace {
struct Session {
    llama_model * model = nullptr;
    llama_context * ctx = nullptr;
    mtmd_context * vision = nullptr;
    llama_batch_ext * batch = nullptr;
    common_chat_templates_ptr templates;
    std::vector<llama_token> held;   // what the context memory holds now (text-only prompts), to reuse its beginning
    std::atomic<bool> halt{false};
    std::mutex busy;
};
std::mutex error_lock;
std::string last_error;
std::once_flag backend_once;

void fail(const std::string & why) { std::lock_guard<std::mutex> g(error_lock); last_error = why; }
void quiet(enum ggml_log_level, const char *, void *) {}

std::string bytes(JNIEnv * env, jbyteArray a) {
    if (!a) return std::string();
    jsize n = env->GetArrayLength(a);
    std::string s((size_t) n, '\0');
    if (n > 0) env->GetByteArrayRegion(a, 0, n, (jbyte *) &s[0]);
    return s;
}
jbyteArray array(JNIEnv * env, const std::string & s) {
    jbyteArray a = env->NewByteArray((jsize) s.size());
    if (a && !s.empty()) env->SetByteArrayRegion(a, 0, (jsize) s.size(), (const jbyte *) s.data());
    return a;
}
// Length of the longest beginning of s that ends at a whole UTF-8 character.
size_t whole(const std::string & s) {
    size_t n = s.size(), back = 0;
    while (back < 4 && back < n) {
        unsigned char c = (unsigned char) s[n - 1 - back];
        if ((c & 0xC0) == 0x80) { back++; continue; }
        size_t need = c < 0x80 ? 1 : (c >> 5) == 6 ? 2 : (c >> 4) == 14 ? 3 : (c >> 3) == 30 ? 4 : 1;
        return need > back + 1 ? n - 1 - back : n;
    }
    return n;
}
void release(Session * s) {
    if (!s) return;
    if (s->batch) llama_batch_ext_free(s->batch);
    if (s->vision) mtmd_free(s->vision);
    if (s->ctx) llama_free(s->ctx);
    if (s->model) llama_model_free(s->model);
    delete s;
}
bool feed(Session * s, const llama_token * tokens, int n, llama_pos at, int n_batch) {
    for (int done = 0; done < n;) {
        int take = n - done < n_batch ? n - done : n_batch;
        llama_batch_ext_clear(s->batch);
        for (int i = 0; i < take; i++) {
            int idx = llama_batch_ext_add_token(s->batch, 0, tokens[done + i]);
            if (idx < 0) return false;
            llama_pos pos = at + done + i;
            llama_batch_ext_set_pos(s->batch, idx, &pos);
        }
        llama_batch_ext_set_output_logits(s->batch, take - 1, true);
        if (llama_process(s->ctx, LLAMA_PROCESS_TYPE_DECODE, s->batch) != 0) return false;
        done += take;
    }
    return true;
}
}

extern "C" {

JNIEXPORT jstring JNICALL Java_com_bananalab_lite_Llm_error(JNIEnv * env, jclass) {
    std::lock_guard<std::mutex> g(error_lock);
    return env->NewStringUTF(last_error.c_str());
}

JNIEXPORT jlong JNICALL Java_com_bananalab_lite_Llm_open(JNIEnv * env, jclass, jbyteArray model_path, jbyteArray mmproj_path, jint n_ctx, jint n_threads) {
    try {
        std::call_once(backend_once, [] { llama_log_set(quiet, nullptr); mtmd_helper_log_set(quiet, nullptr); llama_backend_init(); });
        std::string path = bytes(env, model_path), mm = bytes(env, mmproj_path);
        Session * s = new Session();
        llama_model_params mp = llama_model_default_params();
        mp.n_gpu_layers = 0;
        s->model = llama_model_load_from_file(path.c_str(), mp);
        if (!s->model) { release(s); fail("no se pudo abrir el archivo del modelo"); return 0; }
        llama_context_params cp = llama_context_default_params();
        cp.n_ctx = n_ctx < 512 ? 512 : n_ctx;
        cp.n_batch = 512;
        cp.n_threads = n_threads < 1 ? 1 : n_threads;
        cp.n_threads_batch = cp.n_threads;
        cp.no_perf = true;
        s->ctx = llama_init_from_model(s->model, cp);
        if (!s->ctx) { release(s); fail("no alcanzó la memoria para preparar el modelo"); return 0; }
        s->batch = llama_batch_ext_init(s->ctx);
        s->templates = common_chat_templates_init(s->model, "");
        llama_set_abort_callback(s->ctx, [](void * data) { return ((Session *) data)->halt.load(); }, s);
        if (!mm.empty()) {
            mtmd_context_params vp = mtmd_context_params_default();
            vp.use_gpu = false;
            vp.print_timings = false;
            vp.n_threads = cp.n_threads;
            vp.warmup = false;
            s->vision = mtmd_init_from_file(mm.c_str(), s->model, vp);
            if (!s->vision) { release(s); fail("no se pudo abrir la parte de visión del modelo"); return 0; }
        }
        return (jlong) (intptr_t) s;
    } catch (const std::exception & e) { fail(std::string("error al abrir: ") + e.what()); return 0;
    } catch (...) { fail("error al abrir"); return 0; }
}

JNIEXPORT void JNICALL Java_com_bananalab_lite_Llm_close(JNIEnv *, jclass, jlong handle) {
    Session * s = (Session *) (intptr_t) handle;
    if (!s) return;
    s->halt.store(true);
    { std::lock_guard<std::mutex> g(s->busy); }
    release(s);
}

JNIEXPORT void JNICALL Java_com_bananalab_lite_Llm_stop(JNIEnv *, jclass, jlong handle) {
    Session * s = (Session *) (intptr_t) handle;
    if (s) s->halt.store(true);
}

JNIEXPORT jboolean JNICALL Java_com_bananalab_lite_Llm_sees(JNIEnv *, jclass, jlong handle) {
    Session * s = (Session *) (intptr_t) handle;
    return s && s->vision && mtmd_support_vision(s->vision) ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jint JNICALL Java_com_bananalab_lite_Llm_count(JNIEnv * env, jclass, jlong handle, jbyteArray text) {
    Session * s = (Session *) (intptr_t) handle;
    if (!s) return -1;
    std::string t = bytes(env, text);
    int n = llama_tokenize(llama_model_get_vocab(s->model), t.c_str(), (int32_t) t.size(), nullptr, 0, false, false);
    return n < 0 ? -n : n;
}

JNIEXPORT jbyteArray JNICALL Java_com_bananalab_lite_Llm_ask(JNIEnv * env, jclass, jlong handle, jobjectArray roles, jobjectArray texts,
        jbyteArray image, jint max_tokens, jfloat temperature, jobject sink) {
    Session * s = (Session *) (intptr_t) handle;
    if (!s || !roles || !texts) { fail("sin modelo abierto"); return nullptr; }
    std::lock_guard<std::mutex> g(s->busy);
    s->halt.store(false);
    try {
        jsize count = env->GetArrayLength(roles);
        if (count < 1 || env->GetArrayLength(texts) != count) { fail("mensajes mal formados"); return nullptr; }
        std::string picture = bytes(env, image);
        if (!picture.empty() && !s->vision) { fail("este modelo no mira imágenes"); return nullptr; }
        common_chat_templates_inputs in;
        in.add_generation_prompt = true;
        in.use_jinja = true;
        in.enable_thinking = false;
        int last_user = -1;
        for (jsize i = 0; i < count; i++) {
            common_chat_msg m;
            m.role = bytes(env, (jbyteArray) env->GetObjectArrayElement(roles, i));
            m.content = bytes(env, (jbyteArray) env->GetObjectArrayElement(texts, i));
            if (m.role == "user") last_user = (int) i;
            in.messages.push_back(m);
        }
        if (!picture.empty()) {
            if (last_user < 0) { fail("falta el mensaje que acompaña la imagen"); return nullptr; }
            in.messages[last_user].content = std::string(mtmd_default_marker()) + "\n" + in.messages[last_user].content;
        }
        common_chat_params made = common_chat_templates_apply(s->templates.get(), in);
        std::string prompt = made.prompt.str();
        const llama_vocab * vocab = llama_model_get_vocab(s->model);
        const int n_ctx = (int) llama_n_ctx(s->ctx), n_batch = (int) llama_n_batch(s->ctx);
        llama_memory_t memory = llama_get_memory(s->ctx);
        llama_pos past = 0;

        if (!picture.empty()) {
            llama_memory_clear(memory, true);
            s->held.clear();
            mtmd_helper_bitmap_wrapper wrap = mtmd_helper_bitmap_init_from_buf(s->vision, (const unsigned char *) picture.data(), picture.size(), false, mtmd_helper_init_opt_default());
            if (wrap.video_ctx) mtmd_helper_video_free(wrap.video_ctx);
            if (!wrap.bitmap) { fail("no se pudo leer la imagen"); return nullptr; }
            mtmd::bitmap bitmap(wrap.bitmap);
            mtmd::input_chunks chunks(mtmd_input_chunks_init());
            mtmd_input_text text;
            text.text = prompt.c_str();
            text.text_len = prompt.size();
            text.add_special = true;
            text.parse_special = true;
            const mtmd_bitmap * list[1] = { bitmap.ptr.get() };
            if (mtmd_tokenize(s->vision, chunks.ptr.get(), &text, list, 1) != 0) { fail("no se pudo preparar la imagen"); return nullptr; }
            if ((int) mtmd_helper_get_n_pos(chunks.ptr.get()) + 16 > n_ctx) { fail("contexto"); return nullptr; }
            if (mtmd_helper_eval_chunks(s->vision, s->ctx, chunks.ptr.get(), 0, 0, n_batch, true, &past) != 0) {
                llama_memory_clear(memory, true);
                fail(s->halt.load() ? "cancelado" : "no se pudo procesar la imagen");
                return nullptr;
            }
        } else {
            int n = -llama_tokenize(vocab, prompt.c_str(), (int32_t) prompt.size(), nullptr, 0, true, true);
            std::vector<llama_token> tokens((size_t) (n > 0 ? n : 0));
            if (n <= 0 || llama_tokenize(vocab, prompt.c_str(), (int32_t) prompt.size(), tokens.data(), n, true, true) < 0) { fail("no se pudo leer el mensaje"); return nullptr; }
            if (n + 16 > n_ctx) { fail("contexto"); return nullptr; }
            size_t same = 0;
            while (same < s->held.size() && same < tokens.size() && s->held[same] == tokens[same]) same++;
            if (same == tokens.size()) same--;   // the last token must be evaluated again to have its logits
            if (same == 0 || !llama_memory_seq_rm(memory, 0, (llama_pos) same, -1)) { llama_memory_clear(memory, true); same = 0; }
            s->held.assign(tokens.begin(), tokens.begin() + (long) same);
            if (!feed(s, tokens.data() + same, n - (int) same, (llama_pos) same, n_batch)) {
                llama_memory_clear(memory, true);
                s->held.clear();
                fail(s->halt.load() ? "cancelado" : "no se pudo procesar el mensaje");
                return nullptr;
            }
            s->held = tokens;
            past = n;
        }

        llama_sampler * sampler = llama_sampler_chain_init(llama_sampler_chain_default_params());
        if (temperature <= 0.0f) llama_sampler_chain_add(sampler, llama_sampler_init_greedy());
        else {
            llama_sampler_chain_add(sampler, llama_sampler_init_penalties(llama_vocab_n_tokens(vocab), 64, 1.08f, 0.0f, 0.0f));
            llama_sampler_chain_add(sampler, llama_sampler_init_top_k(40));
            llama_sampler_chain_add(sampler, llama_sampler_init_top_p(0.9f, 1));
            llama_sampler_chain_add(sampler, llama_sampler_init_min_p(0.05f, 1));
            llama_sampler_chain_add(sampler, llama_sampler_init_temp(temperature));
            llama_sampler_chain_add(sampler, llama_sampler_init_dist(LLAMA_DEFAULT_SEED));
        }
        jmethodID piece = nullptr;
        if (sink) piece = env->GetMethodID(env->GetObjectClass(sink), "piece", "([B)Z");
        std::string answer, pending;
        size_t sent = 0;
        bool ok = true;
        int limit = max_tokens < 1 ? 1 : max_tokens;
        for (int made_tokens = 0; made_tokens < limit; made_tokens++) {
            if (s->halt.load() || past + 1 >= n_ctx) break;
            llama_token token = llama_sampler_sample(sampler, s->ctx, -1);
            if (llama_vocab_is_eog(vocab, token)) break;
            char buf[256];
            int len = llama_token_to_piece(vocab, token, buf, sizeof(buf), 0, false);
            if (len > 0) answer.append(buf, (size_t) len);
            bool stopped = false;
            for (const std::string & stop : made.additional_stops) {
                size_t at = stop.empty() ? std::string::npos : answer.find(stop, sent > stop.size() ? sent - stop.size() : 0);
                if (at != std::string::npos) { answer.resize(at); stopped = true; break; }
            }
            size_t upto = whole(answer);
            if (piece && upto > sent && !stopped) {
                jbyteArray part = array(env, answer.substr(sent, upto - sent));
                jboolean more = env->CallBooleanMethod(sink, piece, part);
                env->DeleteLocalRef(part);
                if (env->ExceptionCheck()) { ok = false; break; }
                sent = upto;
                if (!more) break;
            }
            if (stopped) break;
            if (!feed(s, &token, 1, past, n_batch)) { ok = s->halt.load(); break; }
            if (picture.empty()) s->held.push_back(token);
            past++;
        }
        llama_sampler_free(sampler);
        if (!ok) { llama_memory_clear(memory, true); s->held.clear(); if (!env->ExceptionCheck()) fail("no se pudo completar la respuesta"); return nullptr; }
        answer.resize(whole(answer));
        return array(env, answer);
    } catch (const std::exception & e) {
        llama_memory_clear(llama_get_memory(s->ctx), true); s->held.clear();
        fail(std::string("error al responder: ") + e.what()); return nullptr;
    } catch (...) {
        llama_memory_clear(llama_get_memory(s->ctx), true); s->held.clear();
        fail("error al responder"); return nullptr;
    }
}

}
