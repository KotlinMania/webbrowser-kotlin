@file:OptIn(ExperimentalUnsignedTypes::class)

package io.github.kotlinmania.webbrowser.macos

import io.github.kotlinmania.corefoundation.url.CFURLRef
import io.github.kotlinmania.rustlang.core.ptr.ConstPtr
import io.github.kotlinmania.rustlang.core.ptr.MutPtr

private object MacosJniBridge {
    init {
        System.loadLibrary("webbrowser_jni")
    }

    @JvmStatic
    external fun webbrowserMacosLSOpenFromURLSpec(inLaunchSpec: Long, outLaunchedURL: Long): Int
}

public actual fun lSCopyDefaultApplicationURLForURL(inURL: CFURLRef, inRoleMask: LSRolesMask, outError: MutPtr): CFURLRef =
    null as CFURLRef

public actual fun lSOpenFromURLSpec(inLaunchSpec: ConstPtr, outLaunchedURL: MutPtr): OSStatus =
    MacosJniBridge.webbrowserMacosLSOpenFromURLSpec(inLaunchSpec.rawAddress, outLaunchedURL.rawAddress)
