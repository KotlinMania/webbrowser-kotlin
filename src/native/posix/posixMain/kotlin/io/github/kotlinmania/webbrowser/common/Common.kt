// port-lint: source common.rs
package io.github.kotlinmania.webbrowser.common

import io.github.kotlinmania.log.debug
import io.github.kotlinmania.rustlang.alloc.io.error.new
import io.github.kotlinmania.rustlang.core.io.error.Error
import io.github.kotlinmania.rustlang.core.io.error.ErrorKind
import io.github.kotlinmania.rustlang.core.io.error.Result
import io.github.kotlinmania.rustlang.core.str.rustChars
import io.github.kotlinmania.rustlang.std.process.Command
import io.github.kotlinmania.rustlang.std.process.Stdio
import io.github.kotlinmania.webbrowser.BrowserOptions
import io.github.kotlinmania.rustlang.core.result.Result as RustResult

/**
 * Parses `line` to find tokens (including quoted strings), and invokes `op`
 * on each token
 */
public fun forEachToken(line: String, op: (String) -> Unit) {
    var start: Int? = null
    var inQuotes = false
    var idx = 0
    for (ch in line.rustChars()) {
        idx += ch.lenUtf8()
        when (ch) {
            '"' -> {
                if (start != null) {
                    val startIdx = start
                    op(line.substring(startIdx until idx - 1))
                    start = null
                    inQuotes = false
                } else {
                    start = idx
                    inQuotes = true
                }
            }
            ' ' -> {
                if (!inQuotes) {
                    if (start != null) {
                        val startIdx1 = start
                        op(line.substring(startIdx1 until idx - 1))
                        start = null
                    }
                }
            }
            else -> {
                if (start == null) {
                    start = idx - 1
                }
            }
        }
    }
    if (start != null) {
        val startIdx2 = start
        op(line.substring(startIdx2 until idx))
    }
}

/**
 * Run the specified command in foreground/background
 */
public fun runCommand(cmd: Command, background: Boolean, options: BrowserOptions): Result<Unit> {
    // if dryRun, we return a true, as executable existence check has
    // already been done
    if (options.dryRun) {
        debug("dry-run enabled, so not running: {:?}", cmd)
        return RustResult.Ok(Unit)
    }
    return if (background) {
        debug("background spawn: {:?}", cmd)
        // if we're in background, set stdin/stdout to null and spawn a child, as we're
        // not supposed to have any interaction.
        if (options.suppressOutput) {
            cmd.stdin(Stdio.Null()).stdout(Stdio.Null()).stderr(Stdio.Null())
        } else {
            cmd
        }.spawn().map({ Unit })
    } else {
        debug("foreground exec: {:?}", cmd)
        // if we're in foreground, use status() instead of spawn(), as we'd like to wait
        // till completion.
        // We also specifically don't suppress anything here, because we're running here
        // most likely because of a text browser
        cmd.status().andThen({ status ->
            if (status.success()) {
                RustResult.Ok(Unit)
            } else {
                RustResult.Err(Error.new(ErrorKind.Other, "command present but exited unsuccessfully"))
            }
        })
    }
}
