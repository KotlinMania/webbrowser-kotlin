package io.github.kotlinmania.webbrowser

import io.github.kotlinmania.rustlang.alloc.io.error.new
import io.github.kotlinmania.rustlang.alloc.string.RustAllocString
import io.github.kotlinmania.rustlang.core.fmt.fmt
import io.github.kotlinmania.rustlang.core.io.error.Error
import io.github.kotlinmania.rustlang.core.io.error.ErrorKind
import io.github.kotlinmania.rustlang.core.io.error.Result
import io.github.kotlinmania.rustlang.std.env.currentDir
import io.github.kotlinmania.rustlang.std.path.PathBuf
import io.github.kotlinmania.url.Url
import io.github.kotlinmania.rustlang.core.result.Result as RustResult

/**
 * The Error type for parsing a string into a Browser.
 */
public open class ParseBrowserError : io.github.kotlinmania.rustlang.core.error.Error {
    public open fun clone(): ParseBrowserError = ParseBrowserError()

    public open fun fmt(f: StringBuilder): RustResult<Unit, io.github.kotlinmania.rustlang.core.fmt.Error> = run { f.append("Invalid browser given"); RustResult.Ok<Unit, io.github.kotlinmania.rustlang.core.fmt.Error>(Unit) }

    public override fun description(): String = "invalid browser"

    public companion object
}

/**
 * BrowserOptions to override certain default behaviour. Any option named as a `hint` is
 * not guaranteed to be honoured. Use [BrowserOptions.new] to create.
 *
 * e.g. by default, we suppress stdout/stderr, but that behaviour can be overridden here
 */
public open class BrowserOptions(
    public var suppressOutput: Boolean,
    public var targetHint: RustAllocString,
    public var dryRun: Boolean,
) {
    public open fun clone(): BrowserOptions = BrowserOptions(suppressOutput, targetHint, dryRun)

    public open fun fmt(f: StringBuilder): RustResult<Unit, io.github.kotlinmania.rustlang.core.fmt.Error> = run { f.append("BrowserOptions(supress_output=${this.suppressOutput}, target_hint=${this.targetHint}, dry_run=${this.dryRun})"); RustResult.Ok<Unit, io.github.kotlinmania.rustlang.core.fmt.Error>(Unit) }

    /**
     * Determines whether stdout/stderr of the appropriate browser command is suppressed
     * or not
     */
    public open fun withSuppressOutput(suppressOutput: Boolean): BrowserOptions {
        this.suppressOutput = suppressOutput
        return this
    }

    // Note:remove this lint suppression once we're past the MSRV of 1.63 as that's when
    // cloneInto() became stable.

    /**
     * Hint to the browser to open the url in the corresponding
     * [target](https://www.w3schools.com/tags/attATarget.asp). Note that this is just
     * a hint, it may or may not be honoured (currently guaranteed only in wasm).
     */
    public open fun withTargetHint(targetHint: String): BrowserOptions {
        this.targetHint = RustAllocString.from(targetHint)
        return this
    }

    /**
     * Do not do an actual execution, just return true if this would've likely
     * succeeded. Note the "likely" here - it's still indicative than guaranteed.
     */
    public open fun withDryRun(dryRun: Boolean): BrowserOptions {
        this.dryRun = dryRun
        return this
    }

    public companion object {
        public fun default(): BrowserOptions {
            val targetHint = RustAllocString.from(null.unwrapOr("_blank"))
            return BrowserOptions(suppressOutput = true, targetHint = targetHint, dryRun = false)
        }

        /**
         * Create a new instance. Configure it with one of the `with_` methods.
         */
        public fun new(): BrowserOptions = BrowserOptions.default()
    }
}

/**
 * The link we're trying to open, represented as a URL. Local files get represented
 * via `file:` URLs
 */
public open class TargetType(
    public var value: Url,
) {
    public var field0: Url
        get() = value
        set(v) {
            value = v
        }

    /**
     * Returns true if this target represents an HTTP url, false otherwise
     */
    public open fun isHttp(): Boolean =
        when (this.value.scheme()) {
            "http", "https" -> true
            else -> false
        }

    /**
     * If `target` represents a valid http/https url, return the str corresponding to it
     * else return `std.io.Error` of kind `std.io.ErrorKind.InvalidInput`
     */
    public open fun getHttpUrl(): Result<String> =
        if (this.isHttp()) {
            RustResult.Ok<String, io.github.kotlinmania.rustlang.core.io.error.Error>(this.value.asStr())
        } else {
            RustResult.Err<String, io.github.kotlinmania.rustlang.core.io.error.Error>(Error.new(ErrorKind.InvalidInput, "not an http url"))
        }

    public open fun deref(): String = this.value.asStr()

    public open fun fmt(f: StringBuilder): RustResult<Unit, io.github.kotlinmania.rustlang.core.fmt.Error> = run { f.append((((this as Any?) as String))); RustResult.Ok<Unit, io.github.kotlinmania.rustlang.core.fmt.Error>(Unit) }

    public companion object {
        public fun fromFilePath(value: String): Result<TargetType> {
            val pb = PathBuf.from(value)
            val url =
                when (val tryResult = Url.fromFilePath(if (pb.isRelative()) {
                    when (val tryResult = currentDir()) { is RustResult.Ok -> tryResult.okValue(); is RustResult.Err -> return RustResult.Err<TargetType, io.github.kotlinmania.rustlang.core.io.error.Error>(tryResult.errValue()) }.join(pb)
                } else {
                    pb
                }).mapErr({ Error.new(ErrorKind.InvalidInput, "failed to convert path to url") })) { is RustResult.Ok -> tryResult.okValue(); is RustResult.Err -> return RustResult.Err<TargetType, io.github.kotlinmania.rustlang.core.io.error.Error>(tryResult.errValue()) }
            return RustResult.Ok<TargetType, io.github.kotlinmania.rustlang.core.io.error.Error>(TargetType(url))
        }

        public fun tryFrom(value: String): Result<TargetType> =
            run {
                val matchVal = Url.parse(value)
                when (matchVal) { is RustResult.Ok -> {
                    val u = matchVal.okValue()
                    if (u.scheme().length == 1 && false) {
                        // this can happen in windows that C:\abc.html gets parsed as scheme "C"
                        TargetType.fromFilePath(value)
                    } else {
                        RustResult.Ok<TargetType, io.github.kotlinmania.rustlang.core.io.error.Error>(TargetType(u))
                    }
                }; is RustResult.Err -> {
                    TargetType.fromFilePath(value)
                } }
            }
    }
}
