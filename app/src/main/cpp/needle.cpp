#include <jni.h>
#include <android/asset_manager.h>
#include <android/asset_manager_jni.h>
#include "cactus.h"
#include <mutex>

extern "C" JNIEXPORT jstring JNICALL
Java_io_github_boxhibi_nyxbox_Hibi_infer(JNIEnv* env,jclass,jobject assets,jstring tools,jstring request) {
    static std::mutex serial;
    std::lock_guard<std::mutex> guard(serial);
    static AAsset* weights=nullptr;
    if (!weights) {
        auto mgr=AAssetManager_fromJava(env,assets);
        auto file=AAssetManager_open(mgr,"needle3.cact",AASSET_MODE_BUFFER);
        if(!file)return nullptr;
        auto data=static_cast<const unsigned char*>(AAsset_getBuffer(file));
        if(!data||cactus_load(data,AAsset_getLength(file))<0){AAsset_close(file);return nullptr;}
        // The engine references the memory-mapped archive until process exit.
        weights=file;
        cactus_set_threads(2);
    }
    cactus_reset();
    auto schema=env->GetStringUTFChars(tools,nullptr);
    if(!schema)return nullptr;
    int ok=cactus_init(nullptr,schema,nullptr);
    env->ReleaseStringUTFChars(tools,schema);
    if(ok<0)return nullptr;
    auto query=env->GetStringUTFChars(request,nullptr);
    if(!query)return nullptr;
    char result[16384]={};
    int n=cactus_complete(query,nullptr,0,96,result,sizeof(result));
    env->ReleaseStringUTFChars(request,query);
    if(n<0||n>=sizeof(result))return nullptr;
    return env->NewStringUTF(result);
}
