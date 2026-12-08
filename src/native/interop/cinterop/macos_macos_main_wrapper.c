#ifndef _GNU_SOURCE
#define _GNU_SOURCE
#endif
#include "macos_macos_main_wrapper.h"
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

int32_t webbrowserMacosMacosMainExternLSOpenFromURLSpec(void* inLaunchSpec, void* outLaunchedURL) {
    typedef int32_t (*km_fn_t)(void*, void*);
    static km_fn_t km_fn_ptr = NULL;
#ifdef _WIN32
    if (km_fn_ptr == NULL) {
        HMODULE km_h_msvcrt = GetModuleHandleA("msvcrt.dll");
        if (km_h_msvcrt == NULL) km_h_msvcrt = LoadLibraryA("msvcrt.dll");
        if (km_h_msvcrt != NULL) km_fn_ptr = (km_fn_t)(void*)GetProcAddress(km_h_msvcrt, "LSOpenFromURLSpec");
        if (km_fn_ptr == NULL && km_h_msvcrt != NULL) km_fn_ptr = (km_fn_t)(void*)GetProcAddress(km_h_msvcrt, "_LSOpenFromURLSpec");
        if (km_fn_ptr == NULL) {
            HMODULE km_h_ucrt = GetModuleHandleA("ucrtbase.dll");
            if (km_h_ucrt == NULL) km_h_ucrt = LoadLibraryA("ucrtbase.dll");
            if (km_h_ucrt != NULL) km_fn_ptr = (km_fn_t)(void*)GetProcAddress(km_h_ucrt, "LSOpenFromURLSpec");
            if (km_fn_ptr == NULL && km_h_ucrt != NULL) km_fn_ptr = (km_fn_t)(void*)GetProcAddress(km_h_ucrt, "_LSOpenFromURLSpec");
        }
    }
#else
    if (km_fn_ptr == NULL) {
        km_fn_ptr = (km_fn_t)dlsym(RTLD_DEFAULT, "LSOpenFromURLSpec");
#ifdef __APPLE__
        if (km_fn_ptr == NULL) {
            static void* km_h_CoreServices = NULL;
            static bool km_h_CoreServices_init = false;
            if (!km_h_CoreServices_init) {
                km_h_CoreServices_init = true;
                km_h_CoreServices = dlopen("/System/Library/Frameworks/CoreServices.framework/CoreServices", RTLD_LAZY | RTLD_LOCAL);
            }
            if (km_h_CoreServices != NULL) km_fn_ptr = (km_fn_t)dlsym(km_h_CoreServices, "LSOpenFromURLSpec");
        }
#endif
    }
#endif
    if (km_fn_ptr != NULL) {
        return km_fn_ptr(inLaunchSpec, outLaunchedURL);
    }
    errno = ENOSYS;
    return -1;
}

