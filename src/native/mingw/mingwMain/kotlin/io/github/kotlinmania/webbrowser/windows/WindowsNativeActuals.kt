@file:OptIn(ExperimentalForeignApi::class, ExperimentalUnsignedTypes::class)

package io.github.kotlinmania.webbrowser.windows

import io.github.kotlinmania.rustlang.core.ptr.ConstPtr
import io.github.kotlinmania.rustlang.core.ptr.MutPtr
import io.github.kotlinmania.webbrowser.windows.cinterop.webbrowserWindowsMingwMainExternAssocQueryStringW
import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.toCPointer

internal fun externAssocQueryStringW(flags: UInt, string: Int, association: ConstPtr, extra: ConstPtr, out: MutPtr, outLen: MutPtr): Int =
    webbrowserWindowsMingwMainExternAssocQueryStringW(flags, string, association.rawAddress.toCPointer<ByteVar>(), extra.rawAddress.toCPointer<ByteVar>(), out.rawAddress.toCPointer<ByteVar>(), outLen.rawAddress.toCPointer<ByteVar>())
