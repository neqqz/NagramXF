// Entry point of libexterahook.so: the exteraHook runtime (static, from exteraGram's hook-core) registers
// its natives from here. The Java side loads this library only when a plugin first asks for a partial hook.
#include <jni.h>

jint ExteraHookJniOnLoad(JavaVM *vm);
void ExteraHookJniOnUnload(JavaVM *vm);

JNIEXPORT jint JNI_OnLoad(JavaVM *vm, void *reserved) {
    (void) reserved;
    return ExteraHookJniOnLoad(vm);
}

JNIEXPORT void JNI_OnUnload(JavaVM *vm, void *reserved) {
    (void) reserved;
    ExteraHookJniOnUnload(vm);
}
