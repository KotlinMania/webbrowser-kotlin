#ifndef _GNU_SOURCE
#define _GNU_SOURCE
#endif
#include "windows_mingw_main_wrapper.h"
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

int32_t webbrowserWindowsMingwMainExternAssocQueryStringW(uint32_t flags, int32_t string, void* association, void* extra, void* out, void* outLen) {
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
            HMODULE km_h_msvcrt = GetModuleHandleA("msvcrt.dll");
            if (km_h_msvcrt == NULL) km_h_msvcrt = LoadLibraryA("msvcrt.dll");
            if (km_h_msvcrt != NULL) km_fn_ptr = (km_fn_t)(void*)GetProcAddress(km_h_msvcrt, "AssocQueryStringW");
            if (km_fn_ptr == NULL && km_h_msvcrt != NULL) km_fn_ptr = (km_fn_t)(void*)GetProcAddress(km_h_msvcrt, "_AssocQueryStringW");
            if (km_fn_ptr == NULL) {
                HMODULE km_h_ucrt = GetModuleHandleA("ucrtbase.dll");
                if (km_h_ucrt == NULL) km_h_ucrt = LoadLibraryA("ucrtbase.dll");
                if (km_h_ucrt != NULL) km_fn_ptr = (km_fn_t)(void*)GetProcAddress(km_h_ucrt, "AssocQueryStringW");
                if (km_fn_ptr == NULL && km_h_ucrt != NULL) km_fn_ptr = (km_fn_t)(void*)GetProcAddress(km_h_ucrt, "_AssocQueryStringW");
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
    if (km_fn_ptr != NULL) {
        return km_fn_ptr(flags, string, association, extra, out, outLen);
    }
    errno = ENOSYS;
    return -1;
}

