// port-lint: tests macos.rs
package io.github.kotlinmania.webbrowser.macos

import io.github.kotlinmania.envlogger.tryInit
import io.github.kotlinmania.rustlang.core.io.error.ErrorKind
import io.github.kotlinmania.webbrowser.Browser
import io.github.kotlinmania.webbrowser.BrowserOptions
import io.github.kotlinmania.webbrowser.TargetType
import io.github.kotlinmania.rustlang.core.result.Result as RustResult

public class MacosInlineTests {
    @kotlin.test.Test
    public fun openNonExistingBrowser() {
        tryInit()
        when (val matchVal = openBrowserInternal(Browser.Opera, TargetType.tryFrom("https://github.com").expect("failed to parse url"), BrowserOptions.default())) {
            is RustResult.Err -> {
                val err = matchVal.errValue()
                check(err.kind() == ErrorKind.NotFound)
            }
            else -> {
                error("expected opening non-existing browser to fail")
            }
        }
    }

    @kotlin.test.Test
    public fun testExistence() {
        tryInit()
        check(Browser.Safari.exists())
        check(!Browser.Opera.exists())
    }
}
