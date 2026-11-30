package io.github.kotlinmania.webbrowser

import io.github.kotlinmania.rustlang.core.result.Result as RustResult

/**
 * Browser types available
 */
public sealed class Browser : FromStr<ParseBrowserError> {
    /**
     * Operating system's default browser
     */
    public data object Default : Browser()
    /**
     * Mozilla Firefox
     */
    public data object Firefox : Browser()
    /**
     * Microsoft's Internet Explorer
     */
    public data object InternetExplorer : Browser()
    /**
     * Google Chrome
     */
    public data object Chrome : Browser()
    /**
     * Opera
     */
    public data object Opera : Browser()
    /**
     * Mac OS Safari
     */
    public data object Safari : Browser()
    /**
     * Haiku's WebPositive
     */
    public data object WebPositive : Browser()

    public fun rustEquals(other: Browser): Boolean = this == other

    private fun kmDiscriminant(): Int =
        when (this) {
        Default -> 0
        Firefox -> 1
        InternetExplorer -> 2
        Chrome -> 3
        Opera -> 4
        Safari -> 5
        WebPositive -> 6
        }

    public fun toByte(): Byte = kmDiscriminant().toByte()

    public fun toUByte(): UByte = kmDiscriminant().toUByte()

    public fun toShort(): Short = kmDiscriminant().toShort()

    public fun toUShort(): UShort = kmDiscriminant().toUShort()

    public fun toInt(): Int = kmDiscriminant()

    public fun toUInt(): UInt = kmDiscriminant().toUInt()

    public fun toLong(): Long = kmDiscriminant().toLong()

    public fun toULong(): ULong = kmDiscriminant().toULong()

    /**
     * Returns true if this specific browser is detected in the system
     */
    public open fun exists(): Boolean = openBrowserWithOptions(this, "https://rootnet.in", BrowserOptions.new().withDryRun(true)).isOk()

    public open fun fmt(f: StringBuilder) {
        when (this) {
            Browser.Default -> f.append("Default")
            Browser.Firefox -> f.append("Firefox")
            Browser.InternetExplorer -> f.append("Internet Explorer")
            Browser.Chrome -> f.append("Chrome")
            Browser.Opera -> f.append("Opera")
            Browser.Safari -> f.append("Safari")
            Browser.WebPositive -> f.append("WebPositive")
        }
    }

    public companion object {
        /**
         * Returns true if there is likely a browser detected in the system
         */
        public fun isAvailable(): Boolean = Browser.Default.exists()

        public fun fromStr(s: String): RustResult<Browser, ParseBrowserError> =
            when (s) {
                "firefox" -> RustResult.Ok<Browser, ParseBrowserError>(Browser.Firefox)
                "default" -> RustResult.Ok<Browser, ParseBrowserError>(Browser.Default)
                "ie", "internet explorer", "internetexplorer" -> RustResult.Ok<Browser, ParseBrowserError>(Browser.InternetExplorer)
                "chrome" -> RustResult.Ok<Browser, ParseBrowserError>(Browser.Chrome)
                "opera" -> RustResult.Ok<Browser, ParseBrowserError>(Browser.Opera)
                "safari" -> RustResult.Ok<Browser, ParseBrowserError>(Browser.Safari)
                "webpositive" -> RustResult.Ok<Browser, ParseBrowserError>(Browser.WebPositive)
                else -> RustResult.Err<Browser, ParseBrowserError>(ParseBrowserError())
            }
    }
}
