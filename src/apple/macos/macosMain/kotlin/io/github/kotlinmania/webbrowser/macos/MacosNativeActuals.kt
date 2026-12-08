@file:OptIn(ExperimentalForeignApi::class, ExperimentalUnsignedTypes::class)

package io.github.kotlinmania.webbrowser.macos

import io.github.kotlinmania.corefoundation.url.CFURLRef
import io.github.kotlinmania.rustlang.core.ptr.ConstPtr
import io.github.kotlinmania.rustlang.core.ptr.MutPtr
import io.github.kotlinmania.webbrowser.macos.cinterop.webbrowserMacosMacosMainExternLSOpenFromURLSpec
import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.toCPointer

internal fun externLSCopyDefaultApplicationURLForURL(inURL: CFURLRef, inRoleMask: LSRolesMask, outError: MutPtr): CFURLRef =
    throw UnsupportedOperationException("Unsupported C ABI bridge for externLSCopyDefaultApplicationURLForURL")

internal fun externLSOpenFromURLSpec(inLaunchSpec: ConstPtr, outLaunchedURL: MutPtr): OSStatus =
    webbrowserMacosMacosMainExternLSOpenFromURLSpec(inLaunchSpec.rawAddress.toCPointer<ByteVar>(), outLaunchedURL.rawAddress.toCPointer<ByteVar>())
