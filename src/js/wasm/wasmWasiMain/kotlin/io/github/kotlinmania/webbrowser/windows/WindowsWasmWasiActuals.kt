@file:OptIn(ExperimentalUnsignedTypes::class, ExperimentalWasmInterop::class)

package io.github.kotlinmania.webbrowser.windows

import io.github.kotlinmania.rustlang.core.ptr.ConstPtr
import io.github.kotlinmania.rustlang.core.ptr.MutPtr

// The host must provide the C companion wrapper exports in import module webbrowser.
public actual fun assocQueryStringW(flags: UInt, string: Int, association: ConstPtr, extra: ConstPtr, out: MutPtr, outLen: MutPtr): Int =
    throw UnsupportedOperationException("WasmWasi FFI requires a host memory/callback/aggregate or variadic ABI adapter for webbrowserWindowsAssocQueryStringW")
