package io.github.kotlinmania.webbrowser

import io.github.kotlinmania.rustlang.alloc.io.error.new
import io.github.kotlinmania.rustlang.core.io.error.Error
import io.github.kotlinmania.rustlang.core.io.error.ErrorKind
import io.github.kotlinmania.rustlang.core.io.error.Result
import io.github.kotlinmania.webbrowser.os.openBrowserInternal
import io.github.kotlinmania.rustlang.core.result.Result as RustResult

/**
 * Opens the URL on the default browser of this platform
 *
 * Returns Ok(..) so long as the browser invocation was successful. An Err(..) is returned in the
 * following scenarios:
 * * The requested browser was not found
 * * There was an error in opening the browser
 * * `hardened` feature is enabled, and the URL was not a valid http(s) url, say a `file: @doc= ""`
 * * On ios/android/wasm, if the url is not a valid http(s) url
 *
 * Equivalent to:
 * ```kotlin
 * openBrowser(Browser.Default, url)
 * ```
 *
 * # Examples
 * ```kotlin
 * if (webbrowser.open("http://github.com").isOk()) {
 *     // ...
 * }
 * ```
 */
public fun open(url: String): Result<Unit> = openBrowser(Browser.Default, url)

/**
 * Opens the specified URL on the specific browser (if available) requested. Return semantics are
 * the same as for [open](fn.open.html).
 *
 * # Examples
 * ```kotlin
 * if (openBrowser(Browser.Firefox, "http://github.com").isOk()) {
 *     // ...
 * }
 * ```
 */
public fun openBrowser(browser: Browser, url: String): Result<Unit> = openBrowserWithOptions(browser, url, BrowserOptions.default())

/**
 * Opens the specified URL on the specific browser (if available) requested, while overriding the
 * default options.
 *
 * Return semantics are
 * the same as for [open](fn.open.html).
 *
 * # Examples
 * ```kotlin
 * if (openBrowserWithOptions(Browser.Default, "http://github.com", BrowserOptions.new().withSuppressOutput(false)).isOk()) {
 *     // ...
 * }
 * ```
 */
public fun openBrowserWithOptions(browser: Browser, url: String, options: BrowserOptions): Result<Unit> {
    val target = when (val tryResult = TargetType.tryFrom(url)) { is RustResult.Ok -> tryResult.okValue(); is RustResult.Err -> return RustResult.Err<Unit, io.github.kotlinmania.rustlang.core.io.error.Error>(tryResult.errValue()) }
    // if feature:hardened is enabled, make sure we accept only HTTP(S) URLs
    if (!target.isHttp()) {
        return RustResult.Err<Unit, io.github.kotlinmania.rustlang.core.io.error.Error>(Error.new(ErrorKind.InvalidInput, "only http/https urls allowed"))
    }
    return if (false) {
        openBrowserInternal(browser, target, options)
    } else {
        RustResult.Err<Unit, io.github.kotlinmania.rustlang.core.io.error.Error>(Error.new(ErrorKind.NotFound, "unsupported platform"))
    }
}
