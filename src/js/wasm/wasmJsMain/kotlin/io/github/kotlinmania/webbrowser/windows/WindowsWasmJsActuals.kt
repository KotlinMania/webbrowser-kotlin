@file:OptIn(ExperimentalUnsignedTypes::class, ExperimentalWasmJsInterop::class)

package io.github.kotlinmania.webbrowser.windows

import io.github.kotlinmania.rustlang.core.ptr.ConstPtr
import io.github.kotlinmania.rustlang.core.ptr.MutPtr

@JsFun("() => { if (typeof globalThis.__km_napi_webbrowser !== 'undefined') return globalThis.__km_napi_webbrowser !== null; if (typeof process === 'undefined' || !process.versions || !process.versions.node) { globalThis.__km_napi_webbrowser = null; return false; } var mod = process.getBuiltinModule ? process.getBuiltinModule('module') : (process.mainModule && process.mainModule.constructor); var req = (mod && mod.createRequire) ? mod.createRequire((process.cwd ? process.cwd() : '.') + '/package.json') : (process.mainModule ? process.mainModule.require : null); if (!req) { globalThis.__km_napi_webbrowser = null; return false; } try { globalThis.__km_napi_webbrowser = req('@kotlinmania/webbrowser-native-bindings'); return true; } catch (_) {} var fs = req('fs'); var path = req('path'); var dir = process.cwd ? process.cwd() : '.'; var rels = ['webbrowser_native.node', 'build/node-ffi/webbrowser_native.node', 'build/node-ffi/release/webbrowser_native.node', 'build/node-ffi/debug/webbrowser_native.node', 'src/js/node-webbrowser/build/Release/webbrowser_native.node', 'src/js/node-webbrowser/build/Debug/webbrowser_native.node', 'src/js/node-webbrowser/dist/build/Release/webbrowser_native.node', 'src/js/node-webbrowser/dist/build/Debug/webbrowser_native.node']; for (var d = 0; d < 8; d++) { for (var i = 0; i < rels.length; i++) { var c = path.resolve(dir, rels[i]); if (fs.existsSync(c)) { globalThis.__km_napi_webbrowser = req(c); return true; } } var parent = path.dirname(dir); if (parent === dir) break; dir = parent; } globalThis.__km_napi_webbrowser = null; return false; }")
private external fun initWindowsNapiAddon(): Boolean

private val windowsNapiAvailable: Boolean = initWindowsNapiAddon()

@JsFun("(p0, p1, p2, p3, p4, p5) => globalThis.__km_napi_webbrowser.webbrowserWindowsAssocQueryStringW(p0, p1, p2, p3, p4, p5)")
private external fun wasmWebbrowserWindowsAssocQueryStringW(p0: Int, p1: Int, p2: String, p3: String, p4: String, p5: String): Int

public actual fun assocQueryStringW(flags: UInt, string: Int, association: ConstPtr, extra: ConstPtr, out: MutPtr, outLen: MutPtr): Int =
    if (windowsNapiAvailable) wasmWebbrowserWindowsAssocQueryStringW(flags.toInt(), string, association.rawAddress.toString(), extra.rawAddress.toString(), out.rawAddress.toString(), outLen.rawAddress.toString()) else throw UnsupportedOperationException("Native FFI addon is not available")
