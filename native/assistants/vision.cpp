#include <jni.h>
#include <llama.h>
#include <mtmd.h>
#include <mtmd-helper.h>
#include <memory>
#include <string>
#include <vector>
#include <chrono>
namespace {
using Clock=std::chrono::steady_clock;
bool time_up(void *p) {return Clock::now()>=*static_cast<Clock::time_point*>(p);}
std::string str(JNIEnv* e,jbyteArray a){
    if(!a)return {};
    std::string s(e->GetArrayLength(a),'\0');
    if(!s.empty())e->GetByteArrayRegion(a,0,s.size(),reinterpret_cast<jbyte*>(&s[0]));
    return s;
}
}
extern "C" JNIEXPORT jbyteArray JNICALL
Java_com_bananalab_lite_LocalEngines_infer(JNIEnv* e,jclass,jbyteArray path,jbyteArray projection,
    jbyteArray prompt,jbyteArray pixels,jint w,jint h) {
    try {
        bool photo=pixels!=nullptr;
        auto modelpath=str(e,path),question=str(e,prompt);
        if(question.empty()||question.size()>12000||modelpath.empty())return nullptr;
        if(photo&&(w<1||h<1||w>1024||h>1024||e->GetArrayLength(pixels)!=w*h*3))return nullptr;
        auto end=Clock::now()+std::chrono::minutes(3);
        // Android and the host serialize this entry with chat and other models.
        llama_backend_init();
        auto mp=llama_model_default_params();
        mp.n_gpu_layers=0;
        std::unique_ptr<llama_model,decltype(&llama_model_free)> model(
            llama_model_load_from_file(modelpath.c_str(),mp),llama_model_free);
        if(!model)return nullptr;
        auto vocab=llama_model_get_vocab(model.get());
        auto cp=llama_context_default_params();
        cp.n_ctx=2048; cp.n_batch=512; cp.n_ubatch=512;
        cp.n_threads=cp.n_threads_batch=3;
        cp.abort_callback=time_up;cp.abort_callback_data=&end;
        std::unique_ptr<llama_context,decltype(&llama_free)> ctx(llama_init_from_model(model.get(),cp),llama_free);
        if(!ctx||!vocab)return nullptr;
        if(photo) {
            auto opt=mtmd_context_params_default();
            opt.use_gpu=false;opt.n_threads=3;opt.warmup=true; // b7229 allocates the graph workspace during warmup.
            std::unique_ptr<mtmd_context,decltype(&mtmd_free)> vision(
                mtmd_init_from_file(str(e,projection).c_str(),model.get(),opt),mtmd_free);
            if(!vision||!mtmd_support_vision(vision.get()))return nullptr;
            auto rgb=str(e,pixels);
            std::unique_ptr<mtmd_bitmap,decltype(&mtmd_bitmap_free)> bitmap(
                mtmd_bitmap_init(w,h,reinterpret_cast<const unsigned char*>(rgb.data())),mtmd_bitmap_free);
            std::unique_ptr<mtmd_input_chunks,decltype(&mtmd_input_chunks_free)> chunks(mtmd_input_chunks_init(),mtmd_input_chunks_free);
            if(!bitmap||!chunks)return nullptr;
            std::string chat=std::string("User: ")+mtmd_default_marker()+"\n"+question+"<end_of_utterance>\nAssistant:";
            mtmd_input_text text{chat.c_str(),true,true};
            const mtmd_bitmap* list[]={bitmap.get()};
            if(mtmd_tokenize(vision.get(),chunks.get(),&text,list,1)!=0||mtmd_helper_get_n_tokens(chunks.get())>1800)return nullptr;
            llama_pos past=0;
            if(mtmd_helper_eval_chunks(vision.get(),ctx.get(),chunks.get(),0,0,512,true,&past)!=0)return nullptr;
        } else {
            std::vector<llama_token> t(1800);
            int n=llama_tokenize(vocab,question.data(),question.size(),t.data(),t.size(),true,true);
            if(n<1)return nullptr;
            for(int i=0;i<n;i+=512) {
                int len=n-i>512?512:n-i;
                if(llama_decode(ctx.get(),llama_batch_get_one(t.data()+i,len)))return nullptr;
            }
        }
        std::unique_ptr<llama_sampler,decltype(&llama_sampler_free)> sampler(llama_sampler_init_greedy(),llama_sampler_free);
        if(!sampler)return nullptr;
        std::string answer;
        for(int i=0;i<160 && !time_up(&end);++i){
            auto token=llama_sampler_sample(sampler.get(),ctx.get(),-1);
            if(llama_vocab_is_eog(vocab,token))break;
            char piece[4096];
            int n=llama_token_to_piece(vocab,token,piece,sizeof(piece),0,true);
            if(n<0)return nullptr;
            answer.append(piece,n);
            if(answer.find("<end_function_call>")!=std::string::npos||answer.find("<end_of_utterance>")!=std::string::npos)break;
            if(llama_decode(ctx.get(),llama_batch_get_one(&token,1)))return nullptr;
        }
        auto out=e->NewByteArray(answer.size());
        if(out)e->SetByteArrayRegion(out,0,answer.size(),reinterpret_cast<const jbyte*>(answer.data()));
        return out;
    }catch(...){return nullptr;}
}
