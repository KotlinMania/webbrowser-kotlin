// port-lint: source android.rs
package io.github.kotlinmania.webbrowser.android

import io.github.kotlinmania.rustlang.core.error.Error
import io.github.kotlinmania.rustlang.core.ptr.ConstPtr
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.webbrowser.Browser
import io.github.kotlinmania.webbrowser.BrowserOptions
import io.github.kotlinmania.webbrowser.ErrorKind
import io.github.kotlinmania.webbrowser.TargetType
import io.github.kotlinmania.rustlang.core.result.Result as RustResult

/**
 * Deal with opening of browsers on Android. Only [Browser.Default] is supported, and
 * in options, only [BrowserOptions.dryRun] is honoured.
 */
public fun openBrowserInternal(browser: Browser, target: TargetType, options: BrowserOptions): Result<Unit> {
    // ensure we're opening only http/https urls, failing otherwise
    val url = when (val tryResult = target.getHttpUrl()) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
    return when (browser) {
        Browser.Default -> openBrowserDefault(url, options)
        else -> RustResult.Err(Error.new(ErrorKind.NotFound, "only default browser supported"))
    }
}

/**
 * Open the default browser
 */
public fun openBrowserDefault(url: String, options: BrowserOptions): Result<Unit> {
    // always return true for a dry run
    if (options.dryRun) {
        return RustResult.Ok(Unit)
    }
    // first we try to see if we're in a termux env, because if we are, then
    // the android context may not have been initialized, and it'll panic
    if (tryForTermux(url, options).isOk()) {
        return RustResult.Ok(Unit)
    }
    // Create a VM for executing Java calls
    val ctx = androidContext()
    val vm =
        when (val tryResult = JavaVM.fromRaw(ctx.vm()).mapErr({
            Error.new(ErrorKind.NotFound, "Expected to find JVM via ndk_context crate")
        })) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
    val activity = JObject.fromRaw(ctx.context())
    val env = when (val tryResult = vm.attachCurrentThread().mapErr({ Error.new(ErrorKind.Other, "Failed to attach current thread") })) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
    // Create ACTION_VIEW object
    val intentClass = when (val tryResult = env.findClass("android/content/Intent").mapErr({ Error.new(ErrorKind.NotFound, "Failed to find Intent class") })) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
    val actionView = when (val tryResult = env.getStaticField(intentClass, "ACTION_VIEW", "Ljava/lang/String;").mapErr({ Error.new(ErrorKind.NotFound, "Failed to get intent.ACTION_VIEW") })) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
    // Create Uri object
    val uriClass = when (val tryResult = env.findClass("android/net/Uri").mapErr({ Error.new(ErrorKind.NotFound, "Failed to find Uri class") })) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
    val url1 = when (val tryResult = env.newString(url).mapErr({ Error.new(ErrorKind.Other, "Failed to create JNI string") })) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
    val uri = when (val tryResult = env.callStaticMethod(uriClass, "parse", "(Ljava/lang/String;)Landroid/net/Uri;", listOf(JValue.Object(JObject.from(url1)))).mapErr({ Error.new(ErrorKind.Other, "Failed to parse JNI Uri") })) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
    // Create new ACTION_VIEW intent with the uri
    val intent = when (val tryResult = env.allocObject(intentClass).mapErr({ Error.new(ErrorKind.Other, "Failed to allocate intent") })) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
    when (val tryResult = env.callMethod(intent, "<init>", "(Ljava/lang/String;Landroid/net/Uri;)V", listOf(actionView.borrow(), uri.borrow())).mapErr({ Error.new(ErrorKind.Other, "Failed to initialize intent") })) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
    // Start the intent activity.
    when (val tryResult = env.callMethod(activity, "startActivity", "(Landroid/content/Intent;)V", listOf(JValue.Object(intent))).mapErr({ Error.new(ErrorKind.Other, "Failed to start activity") })) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
    return RustResult.Ok(Unit)
}

/**
 * Attemps to open a browser assuming a termux environment
 *
 * See [issue #53](https://github.com/amodm/webbrowser-rs/issues/53)
 */
public fun tryForTermux(url: String, options: BrowserOptions): Result<Unit> {
    return if (Env.variable("TERMUX_VERSION").isOk()) {
        // return true on dry-run given that termux-open command is guaranteed to be present
        if (options.dryRun) {
            return RustResult.Ok(Unit)
        }
        val cmd = Command.new("termux-open")
        cmd.arg(url)
        if (options.suppressOutput) {
            cmd.stdin(ConstPtr(0L)).stdout(ConstPtr(0L)).stderr(ConstPtr(0L))
        }
        cmd.status().andThen({ status ->
            if (status.success()) {
                RustResult.Ok(Unit)
            } else {
                RustResult.Err(Error.new(ErrorKind.Other, "command present but exited unsuccessfully"))
            }
        })
    } else {
        RustResult.Err(Error.new(ErrorKind.Other, "Not a termux environment"))
    }
}
