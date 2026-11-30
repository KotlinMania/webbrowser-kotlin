@file:OptIn(ExperimentalUnsignedTypes::class)

package io.github.kotlinmania.webbrowser.windows

import io.github.kotlinmania.rustlang.core.ptr.ConstPtr
import io.github.kotlinmania.rustlang.core.ptr.MutPtr

private object WindowsJniBridge {
    init {
        System.loadLibrary("webbrowser_jni")
    }

    @JvmStatic
    external fun webbrowserWindowsAssocQueryStringW(flags: Int, string: Int, association: Long, extra: Long, out: Long, outLen: Long): Int
}

public actual fun assocQueryStringW(flags: UInt, string: Int, association: ConstPtr, extra: ConstPtr, out: MutPtr, outLen: MutPtr): Int =
    WindowsJniBridge.webbrowserWindowsAssocQueryStringW(flags.toInt(), string, association.rawAddress, extra.rawAddress, out.rawAddress, outLen.rawAddress)
