#include <jni.h>
#include <whisper.h>
#include <memory>
#include <string>
#include <vector>
#include <chrono>
namespace {
using Clock = std::chrono::steady_clock;
bool abort_late(void *p) { return Clock::now() >= *static_cast<Clock::time_point*>(p); }
}
extern "C" JNIEXPORT jbyteArray JNICALL
Java_com_bananalab_lite_LocalEngines_speech(JNIEnv *env, jclass, jbyteArray file, jfloatArray samples, jboolean spanish) {
    try {
        const int n=env->GetArrayLength(samples);
        if(n<4000 || n>16000*120)return nullptr;
        std::vector<float> pcm(n);
        env->GetFloatArrayRegion(samples,0,n,pcm.data());
        std::string path(env->GetArrayLength(file),'\0');
        if(path.empty())return nullptr;
        env->GetByteArrayRegion(file,0,path.size(),reinterpret_cast<jbyte*>(&path[0]));
        auto cfg=whisper_context_default_params();
        cfg.use_gpu=false;
        std::unique_ptr<whisper_context,decltype(&whisper_free)> ctx(
            whisper_init_from_file_with_params(path.c_str(),cfg),whisper_free);
        if(!ctx)return nullptr;
        auto end=Clock::now()+std::chrono::minutes(4);
        auto p=whisper_full_default_params(WHISPER_SAMPLING_GREEDY);
        p.n_threads=3;
        p.translate=false;
        p.language=spanish?"es":"auto";
        p.no_context=true;
        p.no_timestamps=true;
        p.print_progress=p.print_realtime=p.print_timestamps=p.print_special=false;
        p.suppress_blank=true;
        p.abort_callback=abort_late;
        p.abort_callback_user_data=&end;
        if(whisper_full(ctx.get(),p,pcm.data(),n)!=0)return nullptr;
        std::string text;
        for(int i=0;i<whisper_full_n_segments(ctx.get());i++) {
            const char* segment=whisper_full_get_segment_text(ctx.get(),i);
            if(segment)text.append(segment);
        }
        auto out=env->NewByteArray(text.size());
        if(out)env->SetByteArrayRegion(out,0,text.size(),reinterpret_cast<const jbyte*>(text.data()));
        return out;
    }catch(...){return nullptr;}
}
