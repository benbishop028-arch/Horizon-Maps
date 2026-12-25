// Lets the MapLibre test map draw the 3D landmarks inside the map's own drawing (a MapLibre "custom layer"), so they move exactly with the
// map, sit under the map's labels and can be hidden by the map's buildings. All the drawing is done by the app's Kotlin code
// (LandmarkLayer): this file only passes MapLibre's calls on to it, on MapLibre's drawing thread.
//
// The interface below is MapLibre Native's own (13.8: include/mln/style/layers/custom_layer_host.hpp), copied exactly: MapLibre calls
// these methods through this layout, and owns (and finally deletes) the object. Every step must be here, in order: an earlier copy
// left out one, so MapLibre's "remove the layer" call landed past the end of the list and crashed the app the first time the layer
// was removed (switching the map between day and night colours).
#include <jni.h>
#include <array>
#include <cstdint>
#include <android/log.h>

namespace mbgl {
namespace style {

struct CustomLayerRenderParameters {
    double width;
    double height;
    double latitude;
    double longitude;
    double zoom;
    double bearing;
    double pitch;
    double fieldOfView;
    std::array<double, 16> projectionMatrix;
    std::array<double, 16> nearClippedProjectionMatrix;
};

class CustomLayerHost {
public:
    virtual ~CustomLayerHost() = default;
    // (its argument: MapLibre's set-up details, not used here)
    virtual void initialize(const void* initParameters) = 0;
    // (just before the map's layers are drawn; its first argument is MapLibre's graphics context, not used here)
    virtual void preRender(const void* context, const CustomLayerRenderParameters&) {}
    virtual void render(const CustomLayerRenderParameters&) = 0;
    virtual void contextLost() = 0;
    virtual void deinitialize() = 0;
};

} // namespace style
} // namespace mbgl

namespace {

JavaVM* gVm = nullptr;
long long gFirstCalls = 0;   // calls to the first per-frame method (see Host::render)

JNIEnv* env() {
    if (!gVm) return nullptr;
    JNIEnv* e = nullptr;
    jint r = gVm->GetEnv(reinterpret_cast<void**>(&e), JNI_VERSION_1_6);
    if (r == JNI_EDETACHED) {
        if (gVm->AttachCurrentThread(&e, nullptr) != JNI_OK) return nullptr;
    } else if (r != JNI_OK) {
        return nullptr;
    }
    return e;
}

class Host final : public mbgl::style::CustomLayerHost {
public:
    Host(JNIEnv* e, jobject target) {
        obj = e->NewGlobalRef(target);
        jclass c = e->GetObjectClass(target);
        onInit = e->GetMethodID(c, "nativeInit", "()V");
        onRender = e->GetMethodID(c, "nativeRender", "([D)V");
        onLost = e->GetMethodID(c, "nativeContextLost", "()V");
        onDeinit = e->GetMethodID(c, "nativeDeinit", "()V");
        e->DeleteLocalRef(c);
        jdoubleArray a = e->NewDoubleArray(24);
        buf = static_cast<jdoubleArray>(e->NewGlobalRef(a));
        e->DeleteLocalRef(a);
    }
    ~Host() override {
        JNIEnv* e = env();
        if (e) {
            if (obj) e->DeleteGlobalRef(obj);
            if (buf) e->DeleteGlobalRef(buf);
        }
    }
    void initialize(const void*) override { call(onInit); }
    // (the step before the map's frame is drawn: only counted, for the status box)
    void preRender(const void*, const mbgl::style::CustomLayerRenderParameters&) override { gFirstCalls++; }
    // drawing, inside the map's frame (the app checks the numbers against the map's camera and only uses them if they agree;
    // otherwise the landmarks are placed from the camera the app copies, which can trail the map by a frame)
    void render(const mbgl::style::CustomLayerRenderParameters& p) override {
        JNIEnv* e = env();
        if (!e || !obj || !onRender) return;
        double v[24] = {0};
        v[0] = p.width; v[1] = p.height; v[2] = p.latitude; v[3] = p.longitude; v[4] = p.zoom; v[5] = p.bearing; v[6] = p.pitch; v[7] = p.fieldOfView;
        for (int i = 0; i < 16; i++) v[8 + i] = p.projectionMatrix[i];
        e->SetDoubleArrayRegion(buf, 0, 24, v);
        e->CallVoidMethod(obj, onRender, buf);
        if (e->ExceptionCheck()) { e->ExceptionDescribe(); e->ExceptionClear(); }
    }
    // (the graphics context was destroyed: MapLibre calls initialize again afterwards, not deinitialize)
    void contextLost() override { call(onLost); }
    void deinitialize() override { call(onDeinit); }

private:
    void call(jmethodID m) {
        JNIEnv* e = env();
        if (!e || !obj || !m) return;
        e->CallVoidMethod(obj, m);
        if (e->ExceptionCheck()) { e->ExceptionDescribe(); e->ExceptionClear(); }
    }
    jobject obj = nullptr;
    jdoubleArray buf = nullptr;
    jmethodID onInit = nullptr, onRender = nullptr, onLost = nullptr, onDeinit = nullptr;
};

} // namespace

extern "C" JNIEXPORT jint JNI_OnLoad(JavaVM* vm, void*) {
    gVm = vm;
    return JNI_VERSION_1_6;
}

// A new host for the Kotlin object [target]; the returned pointer is handed to MapLibre's CustomLayer, which then owns it.
extern "C" JNIEXPORT jlong JNICALL Java_com_headunit_launcher_LandmarkLayer_createHost(JNIEnv* e, jclass, jobject target) {
    auto* h = new Host(e, target);
    return reinterpret_cast<jlong>(static_cast<mbgl::style::CustomLayerHost*>(h));
}

// How many times MapLibre called the first per-frame method (for the status box).
extern "C" JNIEXPORT jlong JNICALL Java_com_headunit_launcher_LandmarkLayer_firstCalls(JNIEnv*, jclass) {
    return static_cast<jlong>(gFirstCalls);
}
