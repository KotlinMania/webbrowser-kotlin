// port-lint: source wasm.rs
package io.github.kotlinmania.webbrowser.wasm

import io.github.kotlinmania.rustlang.alloc.io.error.new
import io.github.kotlinmania.rustlang.alloc.string.RustAllocString
import io.github.kotlinmania.rustlang.core.error.Error
import io.github.kotlinmania.rustlang.core.io.error.ErrorKind
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.webbrowser.Browser
import io.github.kotlinmania.webbrowser.BrowserOptions
import io.github.kotlinmania.webbrowser.TargetType
import io.github.kotlinmania.websys.console.log1
import io.github.kotlinmania.websys.window
import io.github.kotlinmania.rustlang.core.result.Result as RustResult

/**
 * Deal with opening a URL in wasm. This implementation ignores the browser attribute
 * and always opens URLs in the same browser where wasm vm is running.
 */
public fun openBrowserInternal(arg0: Browser, target: TargetType, options: BrowserOptions): Result<Unit> {
    // ensure we're opening only http/https urls, failing otherwise
    val url = when (val tryResult = target.getHttpUrl()) { is RustResult.Ok -> tryResult.okValue(); is RustResult.Err -> return RustResult.Err(tryResult.errValue()) }
    // always return true for a dry run
    if (options.dryRun) {
        if (window() != null) {
            return RustResult.Ok(Unit)
        } else {
            return RustResult.Err(Error.new(ErrorKind.Other, "no browser window available"))
        }
    }
    val window = window()
    return when (window) {
        null -> RustResult.Err(Error.new(ErrorKind.Other, "no browser window available"))
        else -> {
            val w = window
            run {
                val matchVal = w.openWithUrlAndTarget(url, options.targetHint)
                when (matchVal) { is RustResult.Ok -> {
                    val x = matchVal.okValue()
                    when (x) {
                        null -> {
                            wasmConsoleLog(POPUP_ERR_MSG, options)
                            RustResult.Err(Error.new(ErrorKind.Other, POPUP_ERR_MSG))
                        }
                        else -> RustResult.Ok(Unit)
                    }
                }; is RustResult.Err -> {
                    wasmConsoleLog("window error while opening url", options)
                    RustResult.Err(Error.new(ErrorKind.Other, "error opening url"))
                } }
            }
        }
    }
}

/**
 * Print to browser console
 */
internal fun wasmConsoleLog(msg: String, options: BrowserOptions) {
    if (!options.suppressOutput) {
        log1(RustAllocString.from("[webbrowser] $msg").into())
    }
}

public val POPUP_ERR_MSG: String = "popup blocked? window detected, but open_url failed"
