#ifndef WEBBROWSER_WINDOWS_WINDOWS_WRAPPER_H
#define WEBBROWSER_WINDOWS_WINDOWS_WRAPPER_H

#include <stdbool.h>
#include <stddef.h>
#include <stdint.h>

#ifdef __cplusplus
extern "C" {
#endif

int32_t webbrowserWindowsAssocQueryStringW(uint32_t flags, int32_t string, void* association, void* extra, void* out, void* outLen);

#ifdef __cplusplus
}
#endif

#endif /* WEBBROWSER_WINDOWS_WINDOWS_WRAPPER_H */
