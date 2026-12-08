// port-lint: source windows.rs
@file:OptIn(ExperimentalUnsignedTypes::class)

package io.github.kotlinmania.webbrowser.windows

import io.github.kotlinmania.log.trace
import io.github.kotlinmania.rustlang.alloc.alloc.Global
import io.github.kotlinmania.rustlang.alloc.io.error.new
import io.github.kotlinmania.rustlang.alloc.string.RustAllocString
import io.github.kotlinmania.rustlang.alloc.vec.Vec
import io.github.kotlinmania.rustlang.core.error.Error
import io.github.kotlinmania.rustlang.core.io.error.ErrorKind
import io.github.kotlinmania.rustlang.core.mem.AddressableArrayLocal
import io.github.kotlinmania.rustlang.core.mem.AddressableLocal
import io.github.kotlinmania.rustlang.core.mem.PrimitiveLayouts
import io.github.kotlinmania.rustlang.core.ptr.ConstPtr
import io.github.kotlinmania.rustlang.core.ptr.MutPtr
import io.github.kotlinmania.rustlang.core.ptr.constptr.len
import io.github.kotlinmania.rustlang.core.ptr.mutptr.len
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.rustlang.core.slice.asMutPtr
import io.github.kotlinmania.rustlang.core.slice.asPtr
import io.github.kotlinmania.rustlang.core.slice.len
import io.github.kotlinmania.rustlang.core.str.len
import io.github.kotlinmania.rustlang.std.ffi.OsString
import io.github.kotlinmania.rustlang.std.os.windows.ffi.OsStringExt
import io.github.kotlinmania.rustlang.std.path.Path
import io.github.kotlinmania.rustlang.std.process.Command
import io.github.kotlinmania.webbrowser.Browser
import io.github.kotlinmania.webbrowser.BrowserOptions
import io.github.kotlinmania.webbrowser.TargetType
import io.github.kotlinmania.webbrowser.common.forEachToken
import io.github.kotlinmania.webbrowser.common.runCommand
import io.github.kotlinmania.rustlang.core.result.Result as RustResult

public val ASSOCF_IS_PROTOCOL: UInt = 0x00001000u

public val ASSOCSTR_COMMAND: Int = 1

public fun assocQueryStringW(flags: UInt, string: Int, association: ConstPtr, extra: ConstPtr, out: MutPtr, outLen: MutPtr): Int = externAssocQueryStringW(flags, string, association, extra, out, outLen)

/**
 * Deal with opening of browsers on Windows.
 *
 * We first use [`AssocQueryStringW`](https://learn.microsoft.com/en-us/windows/win32/api/shlwapi/nf-shlwapi-assocquerystringw)
 * function to determine the default browser, and then invoke it with appropriate parameters.
 *
 * We ignore BrowserOptions on Windows, except for honouring [BrowserOptions.dryRun]
 */
public fun openBrowserInternal(browser: Browser, target: TargetType, options: BrowserOptions): Result<Unit> {
    return when (browser) {
        Browser.Default -> {
            // always return true for a dry run for default browser
            if (options.dryRun) {
                return RustResult.Ok(Unit)
            }
            trace("trying to figure out default browser command")
            val cmdline =
                run {
                    val BUF_SIZE: Int = 512
                    val localStorageL43C16 = AddressableArrayLocal.fromUShortArray(UShortArray(BUF_SIZE) { 0u.toUShort() })
                    val cmdlineU16 by localStorageL43C16
                    val localStorageL44C16 = AddressableLocal(BUF_SIZE.toUInt(), PrimitiveLayouts.U32)
                    val lineLen by localStorageL44C16
                    if (assocQueryStringW(ASSOCF_IS_PROTOCOL, ASSOCSTR_COMMAND, listOf(0x68, 0x74, 0x74, 0x70, 0x0).asPtr(), ConstPtr(0L), localStorageL43C16.elementMutPtr(0), localStorageL44C16.asMutPtr()) != 0) {
                        return RustResult.Err(Error.new(ErrorKind.Other, "failed to get default browser"))
                    }
                    when (val tryResult = OsString.fromWide(((cmdlineU16).sliceArray(0 until (lineLen - 1u).toInt()))).intoString().mapErr({ err ->
                        Error.new(ErrorKind.Other, "The default web browser command contains invalid unicode characters")
                    })) { is RustResult.Ok -> tryResult.okValue(); is RustResult.Err -> return RustResult.Err(tryResult.errValue()) }
                }
            trace("default browser command: {}", cmdline)
            val cmdline1 = ensureCmdQuotes(cmdline)
            val cmd = when (val tryResult = getBrowserCmd(cmdline1.asStr(), target)) { is RustResult.Ok -> tryResult.okValue(); is RustResult.Err -> return RustResult.Err(tryResult.errValue()) }
            runCommand(cmd, true, options)
        }
        else -> RustResult.Err(Error.new(ErrorKind.NotFound, "Only the default browser is supported on this platform right now"))
    }
}

/**
 * It seems that sometimes browser exe paths which have spaces are not quoted, so we keep going over
 * each token, until we encounter what looks like a valid exe.
 *
 * See https://github.com/amodm/webbrowser-rs/issues/68
 */
internal fun ensureCmdQuotes(cmdline: String): RustAllocString {
    if (!cmdline.startsWith('"')) {
        var end = 0
        for ((idx, ch) in run { val ciStr0 = cmdline; val ciOut1 = ArrayDeque<Pair<Int, Char>>(ciStr0.length); var ciIdx2 = 0; var ciByte3 = 0; while (ciIdx2 < ciStr0.length) { val ciCh5 = ciStr0[ciIdx2]; ciOut1.addLast(Pair(ciByte3, ciCh5)); val cCode = ciCh5.code; ciByte3 += if (cCode < 0x80) 1 else if (cCode < 0x800) 2 else 3; ciIdx2 += 1 }; ciOut1 }) {
            if (ch == ' ') {
                // does the path till now look like a valid exe?
                val potentialExe = Path.new(cmdline.substring(0 until idx))
                if (potentialExe.exists()) {
                    end = idx
                    break
                }
            }
        }
        if (end > 0) {
            return RustAllocString.from("\"${cmdline.substring(0 until end)}\"${cmdline.substring(end)}")
        }
    }
    // else we default to returning the original cmdline
    return RustAllocString.from(cmdline)
}

/**
 * Given the configured command line `cmdline` in registry, and the given `url`,
 * return the appropriate `Command` to invoke
 */
internal fun getBrowserCmd(cmdline: String, url: TargetType): Result<Command> {
    val tokens: Vec<RustAllocString, Global> = Vec.new()
    forEachToken(cmdline, { token: String ->
        if (when (token) {
            "%0", "%1" -> true
            else -> false
        }) {
            tokens.push(url.toString())
        } else {
            tokens.push(token.toString())
        }
    })
    return if (tokens.isEmpty()) {
        RustResult.Err(Error.new(ErrorKind.NotFound, "invalid command"))
    } else {
        val cmd = Command.new(tokens.get(0))
        if (tokens.len() > 1) {
            cmd.args(((tokens).asSlice().subList(1, (tokens).len())))
        }
        RustResult.Ok(cmd)
    }
}
