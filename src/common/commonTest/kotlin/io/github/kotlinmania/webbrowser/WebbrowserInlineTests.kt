package io.github.kotlinmania.webbrowser

import io.github.kotlinmania.rustlang.core.result.Result as RustResult

// Rust library to open URLs and local files in the web browsers available on a platform, with guarantees of [Consistent Behaviour](#consistent-behaviour).
//
// Inspired by the [webbrowser](https://docs.python.org/2/library/webbrowser.html) python library.
//
// ## Examples
//
// ```kotlin
// if (webbrowser.open("http://github.com").isOk()) {
//     // ...
// }
// ```
//
// ## Platform Support Status
//
// | Platform              | Supported | Browsers | Test status |
// |-----------------------|-----------|----------|-------------|
// | macOS                 | ✅        | default + [others](https://docs.rs/webbrowser/latest/webbrowser/enum.Browser.html) | ✅ |
// | windows               | ✅        | default only | ✅ |
// | linux/wsl             | ✅        | default only (respects $BROWSER env var, so can be used with other browsers) | ✅ |
// | android               | ✅        | default only | ✅ |
// | iOS/tvOS/visionOS     | ✅        | default only | ✅ |
// | wasm                  | ✅        | default only | ✅ |
// | unix (*bsd, aix etc.) | ✅        | default only (respects $BROWSER env var, so can be used with other browsers) | Manual |
//
// ## Consistent Behaviour
// `webbrowser` defines consistent behaviour on all platforms as follows:
// * **Browser guarantee** - This library guarantees that the browser is opened, even for local files - the only crate to make such guarantees
//   at the time of this writing. Alternative libraries rely on existing system commands, which may lead to an editor being opened (instead
//   of the browser) for local html files, leading to an inconsistent behaviour for users.
// * **Non-Blocking** for GUI based browsers (e.g. Firefox, Chrome etc.), while **Blocking** for text based browser (e.g. lynx etc.)
// * **Suppressed output** by default for GUI based browsers, so that their stdout/stderr don't pollute the main program's output. This can be
//   overridden by `webbrowser.openBrowserWithOptions`.
//
// ## Crate Features
// `webbrowser` optionally allows the following features to be configured:
// * `hardened` - this disables handling of non-http(s) urls (e.g. `file: @doc= ""`) as a hard security precaution
// * `disable - wsl` - this disables WSL `file` implementation (`http` still works)
// * `wasm - console` - this enables logging to wasm console (valid only on wasm platform)

public class WebbrowserInlineTests {
    @kotlin.test.Test
    public fun testOpenFirefox() {
        check(openBrowser(Browser.Firefox, "http://github.com").isOk())
    }

    @kotlin.test.Test
    public fun testOpenChrome() {
        check(openBrowser(Browser.Chrome, "http://github.com").isOk())
    }

    @kotlin.test.Test
    public fun testOpenSafari() {
        check(openBrowser(Browser.Safari, "http://github.com").isOk())
    }

    @kotlin.test.Test
    public fun testOpenWebpositive() {
        check(openBrowser(Browser.WebPositive, "http://github.com").isOk())
    }
}
