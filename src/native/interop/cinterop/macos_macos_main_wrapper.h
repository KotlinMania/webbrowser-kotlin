#ifndef WEBBROWSER_MACOS_MACOS_MAIN_MACOS_MACOS_MAIN_WRAPPER_H
#define WEBBROWSER_MACOS_MACOS_MAIN_MACOS_MACOS_MAIN_WRAPPER_H

#include <stdbool.h>
#include <stddef.h>
#include <stdint.h>

#ifdef __cplusplus
extern "C" {
#endif

int32_t webbrowserMacosMacosMainExternLSOpenFromURLSpec(void* inLaunchSpec, void* outLaunchedURL);

#ifdef __cplusplus
}
#endif

#endif /* WEBBROWSER_MACOS_MACOS_MAIN_MACOS_MACOS_MAIN_WRAPPER_H */
