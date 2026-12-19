// Optional Discord Social SDK 1.10+ bridge. Link with the official Android SDK.
#define DISCORDPP_IMPLEMENTATION
#include "discordpp.h"
#include <jni.h>
#include <memory>
static std::shared_ptr<discordpp::Client> client;
static std::string readString(JNIEnv *env,jstring value) {
    const char *s=env->GetStringUTFChars(value,nullptr);
    std::string out(s);env->ReleaseStringUTFChars(value,s);return out;
}
extern "C" JNIEXPORT void JNICALL Java_io_github_boxhibi_nyxbox_Presence_publish(JNIEnv *env,jclass,jlong id,jstring title,jstring artist){
    if(!client){client=std::make_shared<discordpp::Client>();client->SetApplicationId(id);}
    discordpp::Activity activity;activity.SetType(discordpp::ActivityTypes::Listening);
    activity.SetDetails(readString(env,title));activity.SetState(readString(env,artist));
    client->UpdateRichPresence(activity,[](discordpp::ClientResult){});
}
extern "C" JNIEXPORT void JNICALL Java_io_github_boxhibi_nyxbox_Presence_clear(JNIEnv*,jclass){
    if(client)client->ClearRichPresence();
}
extern "C" JNIEXPORT void JNICALL Java_io_github_boxhibi_nyxbox_Presence_callbacks(JNIEnv*,jclass){discordpp::RunCallbacks();}
