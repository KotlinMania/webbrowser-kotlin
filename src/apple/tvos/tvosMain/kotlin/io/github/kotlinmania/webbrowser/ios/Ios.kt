// port-lint: source ios.rs
package io.github.kotlinmania.webbrowser.ios

import io.github.kotlinmania.objc2.encode.Encode
import io.github.kotlinmania.objc2.encode.encoding.Encoding
import io.github.kotlinmania.objc2.macros.cls
import io.github.kotlinmania.objc2.macros.msgSend
import io.github.kotlinmania.objc2.mainthreadmarker.MainThreadMarker
import io.github.kotlinmania.objc2.rc.retained.Retained
import io.github.kotlinmania.objc2.runtime.objcClass
import io.github.kotlinmania.objc2.runtime.objcMsgSend
import io.github.kotlinmania.objc2.runtime.objcMsgSendUnit
import io.github.kotlinmania.objc2foundation.NSDictionary
import io.github.kotlinmania.objc2foundation.NSObject
import io.github.kotlinmania.objc2foundation.NSString
import io.github.kotlinmania.objc2foundation.Nsurl
import io.github.kotlinmania.rustlang.alloc.io.error.new
import io.github.kotlinmania.rustlang.core.error.Error
import io.github.kotlinmania.rustlang.core.io.error.ErrorKind
import io.github.kotlinmania.rustlang.core.mem.PrimitiveLayouts
import io.github.kotlinmania.rustlang.core.mem.TypeLayout
import io.github.kotlinmania.rustlang.core.ptr.ConstPtr
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.webbrowser.Browser
import io.github.kotlinmania.webbrowser.BrowserOptions
import io.github.kotlinmania.webbrowser.TargetType
import io.github.kotlinmania.rustlang.core.result.Result as RustResult

/**
 * Returns `UIApplication`
 */
internal fun sharedApplication(mtm: MainThreadMarker): Retained<NSObject>? {
    // SAFETY: The signature is correct, and we hold `MainThreadMarker`, so we
    // know we're on the main thread where it's safe to access the shared
    // UIApplication.
    //
    // NOTE: `sharedApplication` is declared as returning non-NULL, but it
    // will only do so inside `UIApplicationMain`; if called outside, the
    // shared application is NULL.
    return objcMsgSend(objcClass("UIApplication"), "sharedApplication")
}

/**
 * Fake `block` to not have to depend on the `block2` crate just to set this to an empty/`None` block.
 */
public open class FakeBlock internal constructor(
    valueCtorArg: ConstPtr,
) : Encode {
    public var value: ConstPtr = valueCtorArg
        internal set

    public var field0: ConstPtr
        get() = value
        set(v) {
            value = v
        }

    // SAFETY: The type is `@repr(transparent)` over a pointer (same layout as `Option<block.Block<... >>`).
    public override val ENCODING: Encoding
        get() = Companion.ENCODING

    public companion object {
        public fun typeLayout(): TypeLayout<FakeBlock> =
            object : TypeLayout<FakeBlock> {
                override val alignBytes: Long = 8L
                override val sizeBytes: Long = 8L
                override fun readNative(addr: Long): FakeBlock =
                    FakeBlock(
                        (PrimitiveLayouts.constPtrLayout(64)).readNative(addr),
                    )
                override fun writeNative(addr: Long, value: FakeBlock) {
                    (PrimitiveLayouts.constPtrLayout(64)).writeNative(addr, value.value)
                }
                override fun readBytes(buf: ByteArray, offset: Int): FakeBlock =
                    FakeBlock(
                        (PrimitiveLayouts.constPtrLayout(64)).readBytes(buf, offset),
                    )
                override fun writeBytes(buf: ByteArray, offset: Int, value: FakeBlock) {
                    (PrimitiveLayouts.constPtrLayout(64)).writeBytes(buf, offset, value.value)
                }
            }

        public operator fun invoke(
            value: ConstPtr,
        ): FakeBlock = FakeBlock(
            valueCtorArg = value,
        )

        public val ENCODING: Encoding = Encoding.Block
    }
}

internal fun openUrl(app: NSObject, url: Nsurl, options: NSDictionary) {
    val fakeHandler = FakeBlock(ConstPtr(0L))
    objcMsgSendUnit(app, "openURL:options:completionHandler:", url, options, fakeHandler)
}

/**
 * Deal with opening of browsers on iOS/tvOS/visionOS.
 *
 * watchOS doesn't have a browser, so this won't work there.
 */
public fun openBrowserInternal(browser: Browser, target: TargetType, options: BrowserOptions): Result<Unit> {
    // ensure we're opening only http/https urls, failing otherwise
    val url = when (val tryResult = target.getHttpUrl()) { is RustResult.Ok -> tryResult.okValue(); is RustResult.Err -> return RustResult.Err(tryResult.errValue()) }
    // always return true for a dry run
    if (options.dryRun) {
        return RustResult.Ok(Unit)
    }
    val mtm = when (val tryResult = MainThreadMarker.new().okOr(Error.new(ErrorKind.Other, "UIApplication must be retrieved on the main thread"))) { is RustResult.Ok -> tryResult.okValue(); is RustResult.Err -> return RustResult.Err(tryResult.errValue()) }
    val app = when (val tryResult = run { val optRecv0 = sharedApplication(mtm); val optErr0 = Error.new(ErrorKind.Other, "UIApplication is NULL, perhaps UIApplicationMain has not been executed?"); if (optRecv0 != null) RustResult.Ok(optRecv0) else RustResult.Err(optErr0) }) { is RustResult.Ok -> tryResult.okValue(); is RustResult.Err -> return RustResult.Err(tryResult.errValue()) }
    // Create ns string class from our string
    val urlString = NSString.fromStr(url)
    // Create NSURL object with given string
    val urlObject = when (val tryResult = Nsurl.URLWithString(urlString).okOr(Error.new(ErrorKind.Other, "Failed creating NSURL; is the URL valid?"))) { is RustResult.Ok -> tryResult.okValue(); is RustResult.Err -> return RustResult.Err(tryResult.errValue()) }
    // empty options dictionary
    val options1 = NSDictionary.new()
    // Open url
    openUrl(app, urlObject, options1)
    return RustResult.Ok(Unit)
}
