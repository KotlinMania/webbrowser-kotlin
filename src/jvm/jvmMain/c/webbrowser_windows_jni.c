#ifndef _GNU_SOURCE
#define _GNU_SOURCE
#endif
#include <stdbool.h>
#include <stdint.h>
#if defined(__has_include)
#  if __has_include(<jni.h>)
#    include <jni.h>
#    define KM_HAS_JNI_H 1
#  endif
#endif
#ifndef KM_HAS_JNI_H
typedef uint8_t jboolean;
typedef int8_t jbyte;
typedef uint16_t jchar;
typedef int16_t jshort;
typedef int32_t jint;
typedef int64_t jlong;
typedef float jfloat;
typedef double jdouble;
typedef jint jsize;
typedef void* jobject;
typedef jobject jclass;
typedef jobject jstring;
typedef jobject jthrowable;
typedef jobject jarray;
typedef jarray jbyteArray;
struct JNINativeInterface_;
typedef const struct JNINativeInterface_* JNIEnv;
struct JNINativeInterface_ {
    const char* (*GetStringUTFChars)(JNIEnv*, jstring, jboolean*);
    void (*ReleaseStringUTFChars)(JNIEnv*, jstring, const char*);
};
#ifdef _WIN32
#  define JNIEXPORT __declspec(dllexport)
#  define JNICALL __stdcall
#else
#  define JNIEXPORT __attribute__((visibility("default")))
#  define JNICALL
#endif
#endif
#include <stddef.h>
#include <stdint.h>
#include <stdlib.h>
#include <errno.h>
#ifdef _WIN32
#ifndef WIN32_LEAN_AND_MEAN
#define WIN32_LEAN_AND_MEAN
#endif
#include <windows.h>
#else
#include <dlfcn.h>
#ifndef RTLD_DEFAULT
#define RTLD_DEFAULT ((void*)0)
#endif
#endif

JNIEXPORT jint JNICALL Java_io_github_kotlinmania_webbrowser_windows_WindowsJniBridge_webbrowserWindowsAssocQueryStringW(JNIEnv* km_env, jclass km_clazz, jint flags, jint string, jlong association, jlong extra, jlong out, jlong outLen) {
    (void)km_env;
    (void)km_clazz;
#ifdef _WIN32
    typedef int32_t (__stdcall *km_fn_t)(uint32_t, int32_t, void*, void*, void*, void*);
#else
    typedef int32_t (*km_fn_t)(uint32_t, int32_t, void*, void*, void*, void*);
#endif
    static km_fn_t km_fn_ptr = NULL;
#ifdef _WIN32
    if (km_fn_ptr == NULL) {
        HMODULE km_h_shlwapi = GetModuleHandleA("shlwapi.dll");
        if (km_h_shlwapi == NULL) km_h_shlwapi = LoadLibraryA("shlwapi.dll");
        if (km_h_shlwapi != NULL) km_fn_ptr = (km_fn_t)(void*)GetProcAddress(km_h_shlwapi, "AssocQueryStringW");
        if (km_fn_ptr == NULL && km_h_shlwapi != NULL) km_fn_ptr = (km_fn_t)(void*)GetProcAddress(km_h_shlwapi, "_AssocQueryStringW");
        if (km_fn_ptr == NULL) {
            HMODULE km_h_ucrt = GetModuleHandleA("ucrtbase.dll");
            if (km_h_ucrt == NULL) km_h_ucrt = LoadLibraryA("ucrtbase.dll");
            if (km_h_ucrt != NULL) km_fn_ptr = (km_fn_t)(void*)GetProcAddress(km_h_ucrt, "AssocQueryStringW");
            if (km_fn_ptr == NULL && km_h_ucrt != NULL) km_fn_ptr = (km_fn_t)(void*)GetProcAddress(km_h_ucrt, "_AssocQueryStringW");
            if (km_fn_ptr == NULL) {
                HMODULE km_h_msvcrt = GetModuleHandleA("msvcrt.dll");
                if (km_h_msvcrt == NULL) km_h_msvcrt = LoadLibraryA("msvcrt.dll");
                if (km_h_msvcrt != NULL) km_fn_ptr = (km_fn_t)(void*)GetProcAddress(km_h_msvcrt, "AssocQueryStringW");
                if (km_fn_ptr == NULL && km_h_msvcrt != NULL) km_fn_ptr = (km_fn_t)(void*)GetProcAddress(km_h_msvcrt, "_AssocQueryStringW");
            }
        }
    }
#else
    if (km_fn_ptr == NULL) {
        km_fn_ptr = (km_fn_t)dlsym(RTLD_DEFAULT, "AssocQueryStringW");
#ifdef __APPLE__
        if (km_fn_ptr == NULL) {
            static void* km_h_shlwapi = NULL;
            static bool km_h_shlwapi_init = false;
            if (!km_h_shlwapi_init) {
                km_h_shlwapi_init = true;
                km_h_shlwapi = dlopen("/usr/lib/libshlwapi.dylib", RTLD_LAZY | RTLD_LOCAL);
            }
            if (km_h_shlwapi != NULL) km_fn_ptr = (km_fn_t)dlsym(km_h_shlwapi, "AssocQueryStringW");
        }
#elif defined(__linux__) && !defined(__ANDROID__)
        if (km_fn_ptr == NULL) {
            static void* km_h_shlwapi = NULL;
            static bool km_h_shlwapi_init = false;
            if (!km_h_shlwapi_init) {
                km_h_shlwapi_init = true;
                km_h_shlwapi = dlopen("libshlwapi.so", RTLD_LAZY | RTLD_LOCAL);
            }
            if (km_h_shlwapi != NULL) km_fn_ptr = (km_fn_t)dlsym(km_h_shlwapi, "AssocQueryStringW");
        }
#endif
    }
#endif
    int32_t km_res;
    if (km_fn_ptr != NULL) {
        km_res = km_fn_ptr((uint32_t)flags, (int32_t)string, (void*)(uintptr_t)association, (void*)(uintptr_t)extra, (void*)(uintptr_t)out, (void*)(uintptr_t)outLen);
    } else {
        errno = ENOSYS;
        km_res = -1;
    }
    return (jint)km_res;
}

