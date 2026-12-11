// Lets the MapLibre test map draw the 3D landmarks inside the map's own drawing (a MapLibre "custom layer"), so they move exactly with the
// map, sit under the map's labels and can be hidden by the map's buildings. All the drawing is done by the app's Kotlin code
// (LandmarkLayer): this file only passes MapLibre's calls on to it, on MapLibre's drawing thread.
//
// The interface below is MapLibre Native's own (include/mbgl/style/layers/custom_layer.hpp), copied exactly: MapLibre calls these
// methods through this layout, and owns (and finally deletes) the object.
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
};

class CustomLayerHost {
public:
    virtual ~CustomLayerHost() = default;
    virtual void initialize() = 0;
    virtual void render(const CustomLayerRenderParameters&) = 0;
    // (slot 4: "contextLost()" in the old interface; MapLibre 13.8 calls it on every frame, inside the frame, so it is declared here as
    // its drawing step, taking the render parameters)
    virtual void drawStep(const CustomLayerRenderParameters*) = 0;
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
    void initialize() override { call(onInit); }
    // On a phone, MapLibre 13.8 (OpenGL) called both this method and the next one on every frame, passed only zeros here, and
    // nothing drawn here showed: its interface has gained a step, so this slot is an earlier per-frame step (before the map's frame is
    // drawn). It is only counted; its argument is not read.
    void render(const mbgl::style::CustomLayerRenderParameters&) override { gFirstCalls++; }
    // ...and this slot, in the old interface "context lost", is where MapLibre now draws the layer, inside the map's frame. It is
    // read as taking the same render parameters as the step before (the app checks the numbers against the map's camera and only
    // uses them if they agree; otherwise the landmarks are placed from the camera the app copies, which can trail the map by a frame).
    void drawStep(const mbgl::style::CustomLayerRenderParameters* pp) override {
        JNIEnv* e = env();
        if (!e || !obj || !onRender) return;
        double v[24] = {0};
        // (only read if it looks like a real pointer; otherwise zeros go across and the app uses its own camera)
        if (pp != nullptr && (reinterpret_cast<uintptr_t>(pp) & 7) == 0 && reinterpret_cast<uintptr_t>(pp) > 0x10000) {
            const auto& p = *pp;
            v[0] = p.width; v[1] = p.height; v[2] = p.latitude; v[3] = p.longitude; v[4] = p.zoom; v[5] = p.bearing; v[6] = p.pitch; v[7] = p.fieldOfView;
            for (int i = 0; i < 16; i++) v[8 + i] = p.projectionMatrix[i];
        }
        e->SetDoubleArrayRegion(buf, 0, 24, v);
        e->CallVoidMethod(obj, onRender, buf);
        if (e->ExceptionCheck()) { e->ExceptionDescribe(); e->ExceptionClear(); }
    }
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
