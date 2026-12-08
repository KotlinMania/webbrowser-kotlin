// port-lint: source macos.rs
package io.github.kotlinmania.webbrowser.macos

import io.github.kotlinmania.corefoundation.array.CFArray
import io.github.kotlinmania.corefoundation.array.CFArrayRef
import io.github.kotlinmania.corefoundation.base.TCFType
import io.github.kotlinmania.corefoundation.error.CFError
import io.github.kotlinmania.corefoundation.error.CFErrorRef
import io.github.kotlinmania.corefoundation.string.kCFStringEncodingUTF8
import io.github.kotlinmania.corefoundation.url.CFURLCreateWithBytes
import io.github.kotlinmania.corefoundation.url.CFURLRef
import io.github.kotlinmania.corefoundation.url.Cfurl
import io.github.kotlinmania.log.debug
import io.github.kotlinmania.log.error
import io.github.kotlinmania.log.trace
import io.github.kotlinmania.rustlang.alloc.io.error.new
import io.github.kotlinmania.rustlang.core.error.Error
import io.github.kotlinmania.rustlang.core.io.error.ErrorKind
import io.github.kotlinmania.rustlang.core.mem.AddressableLocal
import io.github.kotlinmania.rustlang.core.mem.UnresolvedTypeLayout
import io.github.kotlinmania.rustlang.core.ptr.ConstPtr
import io.github.kotlinmania.rustlang.core.ptr.MutPtr
import io.github.kotlinmania.rustlang.core.ptr.constptr.asRef
import io.github.kotlinmania.rustlang.core.ptr.constptr.isNull
import io.github.kotlinmania.rustlang.core.ptr.mutptr.asRef
import io.github.kotlinmania.rustlang.core.ptr.mutptr.isNull
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.rustlang.core.slice.asMutPtr
import io.github.kotlinmania.rustlang.core.slice.asPtr
import io.github.kotlinmania.webbrowser.Browser
import io.github.kotlinmania.webbrowser.BrowserOptions
import io.github.kotlinmania.webbrowser.TargetType
import io.github.kotlinmania.rustlang.core.result.Result as RustResult

/**
 * Deal with opening of browsers on Mac OS X using Core Foundation framework
 */
public fun openBrowserInternal(browser: Browser, target: TargetType, options: BrowserOptions): Result<Unit> {
    // create the CFUrl for the browser
    val browserCfUrl =
        kotlin.run { val tryResult = ((when (browser) {
            Browser.Firefox -> createCfUrl("file:///Applications/Firefox.app/")
            Browser.Chrome -> createCfUrl("file:///Applications/Google Chrome.app/")
            Browser.Opera -> createCfUrl("file:///Applications/Opera.app/")
            Browser.Safari -> createCfUrl("file:///Applications/Safari.app/")
            Browser.Default -> {
                when (val matchVal = createCfUrl("https://")) {
                    null -> {
                        createCfUrl(DEFAULT_BROWSER_URL)
                    }
                    else -> {
                        val dummyUrl = matchVal
                        val localStorageL22C16 = AddressableLocal(MutPtr(0L), UnresolvedTypeLayout<CFErrorRef>())
                        var err by localStorageL22C16
                        val result = lSCopyDefaultApplicationURLForURL(dummyUrl.asConcreteTypeRef(), LSROLE_VIEWER, localStorageL22C16.asMutPtr())
                        if (result.isNull()) {
                            error("failed to get default browser: {}", CFError.wrapUnderCreateRule(err))
                            createCfUrl(DEFAULT_BROWSER_URL)
                        } else {
                            val cfUrl = Cfurl.wrapUnderCreateRule(result)
                            trace("default browser is {:?}", cfUrl)
                            cfUrl
                        }
                    }
                }
            }
            else -> {
                return RustResult.Err(Error.new(ErrorKind.NotFound, "browser not supported on macos"))
            }
        })?.let { RustResult.Ok(it) } ?: RustResult.Err(Error.new(ErrorKind.Other, "failed to create CFURL"))); when (tryResult) { is RustResult.Ok -> tryResult.okValue(); is RustResult.Err -> return RustResult.Err(tryResult.errValue()) } }
    val cfUrl1 = when (val tryResult = (createCfUrl(target.asRef())?.let { RustResult.Ok(it) } ?: RustResult.Err(Error.new(ErrorKind.Other, "failed to create CFURL")))) { is RustResult.Ok -> tryResult.okValue(); is RustResult.Err -> return RustResult.Err(tryResult.errValue()) }
    val urlsV = listOf(cfUrl1)
    val urlsArr = CFArray.fromCftypes(urlsV)
    val localStorageL58C4 = AddressableLocal(LSLaunchURLSpec(appUrl = browserCfUrl.asConcreteTypeRef(), itemUrls = urlsArr.asConcreteTypeRef(), passThruParams = ConstPtr(0L), launchFlags = LS_LAUNCH_FLAG_DEFAULTS or LS_LAUNCH_FLAG_ASYNC, asyncRefCon = ConstPtr(0L)), UnresolvedTypeLayout<LSLaunchURLSpec>())
    // handle dry-run scenario
    if (options.dryRun) {
        return when (val matchVal1 = browserCfUrl.toPath()) {
            null -> {
                RustResult.Err(Error.new(ErrorKind.Other, "unable to convert app url to path"))
            }
            else -> {
                val path = matchVal1
                if (path.isDir()) {
                    debug("dry-run: not actually opening the browser {}", browser)
                    RustResult.Ok(Unit)
                } else {
                    debug("dry-run: browser {} not found", browser)
                    RustResult.Err(Error.new(ErrorKind.NotFound, "browser not found"))
                }
            }
        }
    }
    // launch the browser
    trace("about to start browser: {} for {}", browser, target)
    val localStorageL86C4 = AddressableLocal(MutPtr(0L), UnresolvedTypeLayout<CFURLRef>())
    val status = lSOpenFromURLSpec(localStorageL58C4.asConstPtr(), localStorageL86C4.asMutPtr())
    trace("received status: {status}")
    return if (status == 0) {
        RustResult.Ok<Unit, Error>(Unit)
    } else {
        RustResult.Err<Unit, Error>(Error.from(LSError.from(status)))
    }
}

/**
 * Create a Core Foundation CFURL object given a rust-y `url`
 */
internal fun createCfUrl(url: String): Cfurl? {
    val urlU8 = url.encodeToByteArray().map { it.toUByte() }
    val urlRef = CFURLCreateWithBytes(ConstPtr(0L), urlU8.asPtr(), urlU8.size, kCFStringEncodingUTF8, ConstPtr(0L))
    return if (urlRef.isNull()) {
        null
    } else {
        Cfurl.wrapUnderCreateRule(urlRef)
    }
}

public typealias OSStatus = Int

/**
 * A subset of Launch Services error codes as picked from (`Result Codes` section)
 * https://developer.apple.com/documentation/coreservices/launchServices?language=objc#1661359
 */
public sealed class LSError {
    public data class Unknown(public var value: OSStatus) : LSError()
    public data object ApplicationNotFound : LSError()
    public data object NoLaunchPermission : LSError()

    public open fun fmt(f: StringBuilder): RustResult<Unit, io.github.kotlinmania.rustlang.core.fmt.Error> =
        when (this) {
            is LSError.Unknown -> {
                val (code) = this
                run { f.append("ls_error: code $code"); RustResult.Ok<Unit, io.github.kotlinmania.rustlang.core.fmt.Error>(Unit) }
            }
            LSError.ApplicationNotFound -> run { f.append("ls_error: application not found"); RustResult.Ok<Unit, io.github.kotlinmania.rustlang.core.fmt.Error>(Unit) }
            LSError.NoLaunchPermission -> run { f.append("ls_error: no launch permission"); RustResult.Ok<Unit, io.github.kotlinmania.rustlang.core.fmt.Error>(Unit) }
        }

    public open fun fmtDebug(f: StringBuilder): RustResult<Unit, io.github.kotlinmania.rustlang.core.fmt.Error> = run { f.append((this).toString()); RustResult.Ok<Unit, io.github.kotlinmania.rustlang.core.fmt.Error>(Unit) }

    public companion object {
        public fun from(status: OSStatus): LSError =
            when (status) {
                // -43 is file not found, while -10814 is launch services err code
                -43, -10814 -> LSError.ApplicationNotFound
                -10826 -> LSError.NoLaunchPermission
                else -> LSError.Unknown(status)
            }
    }
}

public fun fromError(err: LSError): Error {
    val kind =
        when (err) {
            is LSError.Unknown -> ErrorKind.Other
            LSError.ApplicationNotFound -> ErrorKind.NotFound
            LSError.NoLaunchPermission -> ErrorKind.PermissionDenied
        }
    return Error.new(kind, err.toString())
}

public typealias LSRolesMask = UInt

// as per https://developer.apple.com/documentation/coreservices/lsrolesmask/klsrolesviewer?language=objc
public val LSROLE_VIEWER: LSRolesMask = 0x00000002u

// as per https://developer.apple.com/documentation/coreservices/lslaunchflags/klslaunchdefaults?language=objc
public val LS_LAUNCH_FLAG_DEFAULTS: UInt = 0x00000001u

public val LS_LAUNCH_FLAG_ASYNC: UInt = 0x00010000u

// Header contains `# pragma pack(push, 2)`.
public open class LSLaunchURLSpec internal constructor(
    public var appUrl: CFURLRef,
    public var itemUrls: CFArrayRef,
    passThruParamsCtorArg: ConstPtr,
    public var launchFlags: UInt,
    asyncRefConCtorArg: ConstPtr,
) {
    public var passThruParams: ConstPtr = passThruParamsCtorArg
        internal set

    public var asyncRefCon: ConstPtr = asyncRefConCtorArg
        internal set

    public companion object {
        public operator fun invoke(
            appUrl: CFURLRef,
            itemUrls: CFArrayRef,
            passThruParams: ConstPtr,
            launchFlags: UInt,
            asyncRefCon: ConstPtr,
        ): LSLaunchURLSpec = LSLaunchURLSpec(
            appUrl = appUrl,
            itemUrls = itemUrls,
            passThruParamsCtorArg = passThruParams,
            launchFlags = launchFlags,
            asyncRefConCtorArg = asyncRefCon,
        )
    }
}

// Define the functions in CoreServices that we'll be using to open the browser

/**
 * Used to get the default browser configured for the user. See:
 * https://developer.apple.com/documentation/coreservices/1448824-lscopydefaultapplicationurlforur?language=objc
 */
public fun lSCopyDefaultApplicationURLForURL(inURL: CFURLRef, inRoleMask: LSRolesMask, outError: MutPtr): CFURLRef = externLSCopyDefaultApplicationURLForURL(inURL, inRoleMask, outError)

/**
 * Used to launch the browser to open a url
 * https://developer.apple.com/documentation/coreservices/1441986-lsopenfromurlspec?language=objc
 */
public fun lSOpenFromURLSpec(inLaunchSpec: ConstPtr, outLaunchedURL: MutPtr): OSStatus = externLSOpenFromURLSpec(inLaunchSpec, outLaunchedURL)

/**
 * We assume Safari to be the default browser, if deductions fail for any reason
 */
public val DEFAULT_BROWSER_URL: String = "file:///Applications/Safari.app/"
