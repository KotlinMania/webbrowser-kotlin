@file:OptIn(ExperimentalUnsignedTypes::class)

package io.github.kotlinmania.webbrowser.macos

import io.github.kotlinmania.corefoundation.url.CFURLRef
import io.github.kotlinmania.rustlang.core.ptr.ConstPtr
import io.github.kotlinmania.rustlang.core.ptr.MutPtr

private val macosNapiAddon: dynamic =
    js("(function() { if (typeof globalThis !== 'undefined' && typeof globalThis.__km_napi_webbrowser !== 'undefined') return globalThis.__km_napi_webbrowser; if (typeof process === 'undefined' || !process.versions || !process.versions.node) return null; var mod = process.getBuiltinModule ? process.getBuiltinModule('module') : (process.mainModule && process.mainModule.constructor); var req = (mod && mod.createRequire) ? mod.createRequire((process.cwd ? process.cwd() : '.') + '/package.json') : (process.mainModule ? process.mainModule.require : null); if (!req) return null; try { var pkg = req('@kotlinmania/webbrowser-native-bindings'); if (typeof globalThis !== 'undefined') globalThis.__km_napi_webbrowser = pkg; return pkg; } catch (_) {} var fs = req('fs'); var path = req('path'); var dir = process.cwd ? process.cwd() : '.'; var rels = ['webbrowser_native.node', 'build/node-ffi/webbrowser_native.node', 'build/node-ffi/release/webbrowser_native.node', 'build/node-ffi/debug/webbrowser_native.node', 'src/js/node-webbrowser/build/Release/webbrowser_native.node', 'src/js/node-webbrowser/build/Debug/webbrowser_native.node', 'src/js/node-webbrowser/dist/build/Release/webbrowser_native.node', 'src/js/node-webbrowser/dist/build/Debug/webbrowser_native.node']; for (var d = 0; d < 8; d++) { for (var i = 0; i < rels.length; i++) { var c = path.resolve(dir, rels[i]); if (fs.existsSync(c)) { var loaded = req(c); if (typeof globalThis !== 'undefined') globalThis.__km_napi_webbrowser = loaded; return loaded; } } var parent = path.dirname(dir); if (parent === dir) break; dir = parent; } if (typeof globalThis !== 'undefined') globalThis.__km_napi_webbrowser = null; return null; })()")

public actual fun lSCopyDefaultApplicationURLForURL(inURL: CFURLRef, inRoleMask: LSRolesMask, outError: MutPtr): CFURLRef =
    throw UnsupportedOperationException("Native FFI addon is not available")

public actual fun lSOpenFromURLSpec(inLaunchSpec: ConstPtr, outLaunchedURL: MutPtr): OSStatus =
    if (macosNapiAddon != null) (macosNapiAddon.webbrowserMacosLSOpenFromURLSpec(inLaunchSpec.rawAddress.toString(), outLaunchedURL.rawAddress.toString()) as Int) else throw UnsupportedOperationException("Native FFI addon is not available")
