@file:OptIn(ExperimentalUnsignedTypes::class, ExperimentalWasmJsInterop::class)

package io.github.kotlinmania.webbrowser.macos

import io.github.kotlinmania.corefoundation.url.CFURLRef
import io.github.kotlinmania.rustlang.core.ptr.ConstPtr
import io.github.kotlinmania.rustlang.core.ptr.MutPtr

@JsFun("() => { if (typeof globalThis.__km_napi_webbrowser !== 'undefined') return globalThis.__km_napi_webbrowser !== null; if (typeof process === 'undefined' || !process.versions || !process.versions.node) { globalThis.__km_napi_webbrowser = null; return false; } var mod = process.getBuiltinModule ? process.getBuiltinModule('module') : (process.mainModule && process.mainModule.constructor); var req = (mod && mod.createRequire) ? mod.createRequire((process.cwd ? process.cwd() : '.') + '/package.json') : (process.mainModule ? process.mainModule.require : null); if (!req) { globalThis.__km_napi_webbrowser = null; return false; } try { globalThis.__km_napi_webbrowser = req('@kotlinmania/webbrowser-native-bindings'); return true; } catch (_) {} var fs = req('fs'); var path = req('path'); var dir = process.cwd ? process.cwd() : '.'; var rels = ['webbrowser_native.node', 'build/node-ffi/webbrowser_native.node', 'build/node-ffi/release/webbrowser_native.node', 'build/node-ffi/debug/webbrowser_native.node', 'src/js/node-webbrowser/build/Release/webbrowser_native.node', 'src/js/node-webbrowser/build/Debug/webbrowser_native.node', 'src/js/node-webbrowser/dist/build/Release/webbrowser_native.node', 'src/js/node-webbrowser/dist/build/Debug/webbrowser_native.node']; for (var d = 0; d < 8; d++) { for (var i = 0; i < rels.length; i++) { var c = path.resolve(dir, rels[i]); if (fs.existsSync(c)) { globalThis.__km_napi_webbrowser = req(c); return true; } } var parent = path.dirname(dir); if (parent === dir) break; dir = parent; } globalThis.__km_napi_webbrowser = null; return false; }")
private external fun initMacosNapiAddon(): Boolean

private val macosNapiAvailable: Boolean = initMacosNapiAddon()

@JsFun("(p0, p1) => globalThis.__km_napi_webbrowser.webbrowserMacosLSOpenFromURLSpec(p0, p1)")
private external fun wasmWebbrowserMacosLSOpenFromURLSpec(p0: String, p1: String): Int

public actual fun lSCopyDefaultApplicationURLForURL(inURL: CFURLRef, inRoleMask: LSRolesMask, outError: MutPtr): CFURLRef =
    throw UnsupportedOperationException("Native FFI addon is not available")

public actual fun lSOpenFromURLSpec(inLaunchSpec: ConstPtr, outLaunchedURL: MutPtr): OSStatus =
    if (macosNapiAvailable) wasmWebbrowserMacosLSOpenFromURLSpec(inLaunchSpec.rawAddress.toString(), outLaunchedURL.rawAddress.toString()) else throw UnsupportedOperationException("Native FFI addon is not available")
