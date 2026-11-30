#ifndef WEBBROWSER_MACOS_MACOS_WRAPPER_H
#define WEBBROWSER_MACOS_MACOS_WRAPPER_H

#include <stdbool.h>
#include <stddef.h>
#include <stdint.h>

#ifdef __cplusplus
extern "C" {
#endif

int32_t webbrowserMacosLSOpenFromURLSpec(void* inLaunchSpec, void* outLaunchedURL);

#ifdef __cplusplus
}
#endif

#endif /* WEBBROWSER_MACOS_MACOS_WRAPPER_H */
