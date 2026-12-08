// port-lint: source unix.rs
package io.github.kotlinmania.webbrowser.unix

import io.github.kotlinmania.log.debug
import io.github.kotlinmania.log.trace
import io.github.kotlinmania.rustlang.alloc.alloc.Global
import io.github.kotlinmania.rustlang.alloc.ffi.cstr.toStringLossy
import io.github.kotlinmania.rustlang.alloc.io.buffered.bufreader.BufReader
import io.github.kotlinmania.rustlang.alloc.io.error.new
import io.github.kotlinmania.rustlang.alloc.string.RustAllocString
import io.github.kotlinmania.rustlang.alloc.string.fromUtf8String
import io.github.kotlinmania.rustlang.alloc.vec.Vec
import io.github.kotlinmania.rustlang.core.char.methods.eqIgnoreAsciiCase
import io.github.kotlinmania.rustlang.core.char.methods.toAsciiLowercase
import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.convert.AsRef
import io.github.kotlinmania.rustlang.core.error.Error
import io.github.kotlinmania.rustlang.core.io.error.ErrorKind
import io.github.kotlinmania.rustlang.core.io.write.Write
import io.github.kotlinmania.rustlang.core.mem.drop
import io.github.kotlinmania.rustlang.core.mem.get
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.rustlang.core.slice.len
import io.github.kotlinmania.rustlang.core.str.len
import io.github.kotlinmania.rustlang.std.env.homeDir
import io.github.kotlinmania.rustlang.std.env.splitPaths
import io.github.kotlinmania.rustlang.std.env.varOs
import io.github.kotlinmania.rustlang.std.env.variable
import io.github.kotlinmania.rustlang.std.ffi.OsStr
import io.github.kotlinmania.rustlang.std.fs.File
import io.github.kotlinmania.rustlang.std.fs.canonicalize
import io.github.kotlinmania.rustlang.std.fs.readToString
import io.github.kotlinmania.rustlang.std.path.MAIN_SEPARATOR
import io.github.kotlinmania.rustlang.std.path.Path
import io.github.kotlinmania.rustlang.std.path.PathBuf
import io.github.kotlinmania.rustlang.std.process.Command
import io.github.kotlinmania.rustlang.std.process.Stdio
import io.github.kotlinmania.webbrowser.Browser
import io.github.kotlinmania.webbrowser.BrowserOptions
import io.github.kotlinmania.webbrowser.TargetType
import io.github.kotlinmania.webbrowser.common.forEachToken
import io.github.kotlinmania.webbrowser.common.runCommand
import io.github.kotlinmania.rustlang.core.result.Result as RustResult

/**
 * Deal with opening of browsers on Linux and *BSD - currently supports only the default browser
 *
 * The mechanism of opening the default browser is as follows:
 * 1. Attempt to use $BROWSER env var if available
 * 2. Attempt to use xdg-open
 * 3. Attempt to use window manager specific commands, like gnome-open, kde-open etc. incl. WSL
 * 4. Fallback to x-www-browser
 */
public fun openBrowserInternal(browser: Browser, target: TargetType, options: BrowserOptions): Result<Unit> =
    when (browser) {
        Browser.Default -> openBrowserDefault(target, options)
        else -> RustResult.Err(Error.new(ErrorKind.NotFound, "only default browser supported"))
    }

/**
 * Open the default browser.
 *
 * [BrowserOptions.dryRun] is handled inside [runCommand], as all execution paths eventually
 * rely on it to execute.
 */
internal fun openBrowserDefault(target: TargetType, options: BrowserOptions): Result<Unit> {
    val url: String = target.deref()
    // we first try with the $BROWSER env
    return tryWithBrowserEnv(url, options).orElse({ tryHaiku(options, url) }).orElse({ tryXdg(options, url) }).orElse({ r -> when (guessDesktopEnv()) {
        "kde" -> forMatchingPath("kde-open", { pb: PathBuf ->
            var cmd = Command.new(pb)
            cmd.arg(url)
            runCommand(cmd, !isTextBrowser(pb), options)
        }).orElse({ forMatchingPath("kde-open5", { pb: PathBuf ->
            var cmd = Command.new(pb)
            cmd.arg(url)
            runCommand(cmd, !isTextBrowser(pb), options)
        }) }).orElse({ forMatchingPath("kfmclient", { pb: PathBuf ->
            var cmd = Command.new(pb)
            cmd.arg("newTab")
            cmd.arg(url)
            runCommand(cmd, !isTextBrowser(pb), options)
        }) })
        "gnome" -> forMatchingPath("gio", { pb: PathBuf ->
            var cmd = Command.new(pb)
            cmd.arg("open")
            cmd.arg(url)
            runCommand(cmd, !isTextBrowser(pb), options)
        }).orElse({ forMatchingPath("gvfs-open", { pb: PathBuf ->
            var cmd = Command.new(pb)
            cmd.arg(url)
            runCommand(cmd, !isTextBrowser(pb), options)
        }) }).orElse({ forMatchingPath("gnome-open", { pb: PathBuf ->
            var cmd = Command.new(pb)
            cmd.arg(url)
            runCommand(cmd, !isTextBrowser(pb), options)
        }) })
        "mate" -> forMatchingPath("gio", { pb: PathBuf ->
            var cmd = Command.new(pb)
            cmd.arg("open")
            cmd.arg(url)
            runCommand(cmd, !isTextBrowser(pb), options)
        }).orElse({ forMatchingPath("gvfs-open", { pb: PathBuf ->
            var cmd = Command.new(pb)
            cmd.arg(url)
            runCommand(cmd, !isTextBrowser(pb), options)
        }) }).orElse({ forMatchingPath("mate-open", { pb: PathBuf ->
            var cmd = Command.new(pb)
            cmd.arg(url)
            runCommand(cmd, !isTextBrowser(pb), options)
        }) })
        "xfce" -> forMatchingPath("exo-open", { pb: PathBuf ->
            var cmd = Command.new(pb)
            cmd.arg(url)
            runCommand(cmd, !isTextBrowser(pb), options)
        }).orElse({ forMatchingPath("gio", { pb: PathBuf ->
            var cmd = Command.new(pb)
            cmd.arg("open")
            cmd.arg(url)
            runCommand(cmd, !isTextBrowser(pb), options)
        }) }).orElse({ forMatchingPath("gvfs-open", { pb: PathBuf ->
            var cmd = Command.new(pb)
            cmd.arg(url)
            runCommand(cmd, !isTextBrowser(pb), options)
        }) })
        "wsl" -> tryWsl(options, target)
        "flatpak" -> tryFlatpak(options, target)
        else -> RustResult.Err(r)
    } }).orElse({ forMatchingPath("x-www-browser", { pb: PathBuf ->
        var cmd = Command.new(pb)
        cmd.arg(url)
        runCommand(cmd, !isTextBrowser(pb), options)
    }) }).mapErr({
        Error.new(ErrorKind.NotFound, "No valid browsers detected. You can specify one in BROWSER environment variable")
    }).map({ Unit })
}

internal fun tryWithBrowserEnv(url: String, options: BrowserOptions): Result<Unit> {
    // $BROWSER can contain ':' delimited options, each representing a potential browser command line
    for (browser in variable(OsStr.new("BROWSER")).unwrapOrElse({ RustAllocString.from("") }).split(':')) {
        if (!browser.isEmpty()) {
            // each browser command can have %s to represent URL, while %c needs to be replaced
            // with ':' and %% with '%'
            val cmdline = browser.replace("%s", url).replace("%c", ":").replace("%%", "%")
            val cmdarr: Vec<String, Global> = Vec.from(cmdline.splitAsciiWhitespace().toList())
            val browserCmd = cmdarr.get(0)
            val envExit =
                forMatchingPath(browserCmd, { pb: PathBuf ->
                    var cmd = Command.new(pb)
                    for (arg in ArrayDeque(cmdarr.asSlice()).skip(1)) {
                        cmd.arg(arg)
                    }
                    if (!browser.contains("%s")) {
                        // append the url as an argument only if it was not already set via %s
                        cmd.arg(url)
                    }
                    runCommand(cmd, !isTextBrowser(pb), options)
                })
            if (envExit.isOk()) {
                return RustResult.Ok(Unit)
            }
        }
    }
    return RustResult.Err(Error.new(ErrorKind.NotFound, "No valid browser configured in BROWSER environment variable"))
}

/**
 * Check if we are inside WSL on Windows, and interoperability with Windows tools is
 * enabled.
 */
internal fun isWsl(): Boolean {
    // we should check in procfs only on linux, as for non-linux it will likely be
    // a disk hit, which we should avoid.
    return if (false) {
        // we check if interop with windows tools is allowed, as if it isn't, we won't
        // be able to invoke windows commands anyways.
        // See: https://learn.microsoft.com/en-us/windows/wsl/filesystems#disable-interoperability
        when (val matchVal = readToString("/proc/sys/fs/binfmt_misc/WSLInterop")) {
            is RustResult.Ok -> {
                val s = matchVal.okValue()
                s.contains("enabled")
            }
            else -> {
                false
            }
        }
    } else {
        // we short-circuit and return false on non-linux
        false
    }
}

/**
 * Check if we're running inside Flatpak
 */
internal fun isFlatpak(): Boolean = variable(OsStr.new("container")).map({ x -> x.eqIgnoreAsciiCase("flatpak") }).unwrapOr(false)

/**
 * Detect the desktop environment
 */
internal fun guessDesktopEnv(): String {
    val unknown = "unknown"
    val xcd: RustAllocString = variable(OsStr.new("XDG_CURRENT_DESKTOP")).unwrapOrElse({ unknown }).toAsciiLowercase()
    val dsession: RustAllocString = variable(OsStr.new("DESKTOP_SESSION")).unwrapOrElse({ unknown }).toAsciiLowercase()
    return if (isFlatpak()) {
        "flatpak"
    } else if (xcd.contains("gnome") || xcd.contains("cinnamon") || dsession.contains("gnome")) {
        // GNOME and its derivatives
        "gnome"
    } else if (xcd.contains("kde") || variable(OsStr.new("KDE_FULL_SESSION")).isOk() || variable(OsStr.new("KDE_SESSION_VERSION")).isOk()) {
        // KDE: https://userbase.kde.org/KdeSystemAdministration/EnvironmentVariables#AutomaticallySetVariables
        "kde"
    } else if (xcd.contains("mate") || dsession.contains("mate")) {
        // We'll treat MATE as distinct from GNOME due to mate-open
        "mate"
    } else if (xcd.contains("xfce") || dsession.contains("xfce")) {
        // XFCE
        "xfce"
    } else if (isWsl()) {
        // WSL
        "wsl"
    } else {
        // All others
        unknown
    }
}

/**
 * Open browser in WSL environments
 */
internal fun tryWsl(options: BrowserOptions, target: TargetType): Result<Unit> {
    return when (target.value.scheme()) {
        "http", "https" -> {
            val url: String = target.deref()
            forMatchingPath("cmd.exe", { pb: PathBuf ->
                var cmd = Command.new(pb)
                cmd.arg("/c")
                cmd.arg("start")
                cmd.arg(url.replace('^', "^^").replace('&', "^&"))
                runCommand(cmd, !isTextBrowser(pb), options)
            }).orElse({
                forMatchingPath("powershell.exe", { pb: PathBuf ->
                    var cmd = Command.new(pb)
                    cmd.arg("Start")
                    cmd.arg(url.replace('&', "\"&\""))
                    runCommand(cmd, !isTextBrowser(pb), options)
                })
            }).orElse({ forMatchingPath("wsl-open", { pb: PathBuf ->
                var cmd = Command.new(pb)
                cmd.arg(url)
                runCommand(cmd, !isTextBrowser(pb), options)
            }) })
        }
        "file" -> {
            // we'll need to detect the default browser and then invoke it
            // with wsl translated path
            val wc = when (val tryResult = getWslWinConfig()) { is RustResult.Ok -> tryResult.okValue(); is RustResult.Err -> return RustResult.Err(tryResult.errValue()) }
            var cmd =
                when (val tryResult = if (wc.powershellPath != null) {
                    getWslWindowsBrowserPs(wc, target)
                } else {
                    getWslWindowsBrowserCmd(wc, target)
                }) { is RustResult.Ok -> tryResult.okValue(); is RustResult.Err -> return RustResult.Err(tryResult.errValue()) }
            runCommand(cmd, true, options)
        }
        else -> RustResult.Err(Error.new(ErrorKind.NotFound, "invalid browser"))
    }
}

/**
 * Open browser in Flatpak environments
 */
internal fun tryFlatpak(options: BrowserOptions, target: TargetType): Result<Unit> =
    when (target.value.scheme()) {
        "http", "https" -> {
            val url: String = target.deref()
            forMatchingPath("xdg-open", { pb: PathBuf ->
                var cmd = Command.new(pb)
                cmd.arg(url)
                runCommand(cmd, !isTextBrowser(pb), options)
            })
        }
        // we support only http urls under Flatpak to adhere to the defined
        // Consistent Behaviour, as effectively DBUS is used interally, and
        // there doesn't seem to be a way for us to determine actual browser
        else -> RustResult.Err(Error.new(ErrorKind.NotFound, "only http urls supported"))
    }

/**
 * Handle Haiku explicitly, as it uses an "open" command, similar to macos
 * but on other Unixes, open ends up translating to shell open fd
 */
internal fun tryHaiku(options: BrowserOptions, url: String): Result<Unit> =
    if (false) {
        forMatchingPath("open", { pb: PathBuf ->
            var cmd = Command.new(pb)
            cmd.arg(url)
            runCommand(cmd, !isTextBrowser(pb), options)
        }).map({ Unit })
    } else {
        RustResult.Err(Error.new(ErrorKind.NotFound, "Not on haiku"))
    }

/**
 * Dig into XDG settings (if xdg is available) to force it to open the browser, instead of
 * the default application
 */
internal fun tryXdg(options: BrowserOptions, url: String): Result<Unit> {
    // run: xdg-settings get default-web-browser
    val browserNameOs =
        when (val tryResult = forMatchingPath("xdg-settings", { pb: PathBuf ->
            Command.new(pb).args(listOf("get", "default-web-browser")).stdin(Stdio.Null()).stderr(Stdio.Null()).output()
        }).mapErr({ Error.new(ErrorKind.NotFound, "unable to determine xdg browser") })) { is RustResult.Ok -> tryResult.okValue(); is RustResult.Err -> return RustResult.Err(tryResult.errValue()) }.stdout
    // convert browser name to a utf-8 string and trim off the trailing newline
    val browserName = RustAllocString.from((when (val tryResult = fromUtf8String(browserNameOs).mapErr({ Error.new(ErrorKind.NotFound, "invalid default browser name") })) { is RustResult.Ok -> tryResult.okValue(); is RustResult.Err -> return RustResult.Err(tryResult.errValue()) }).asStr().trim())
    if (browserName.isEmpty()) {
        return RustResult.Err(Error.new(ErrorKind.NotFound, "no default xdg browser"))
    }
    trace("found xdg browser: {:?}", browserName)
    // search for the config file corresponding to this browser name
    var configFound = false
    val appSuffix = "applications"
    for (xdgDir in ArrayDeque(getXdgDirs().asSlice())) {
        var configPath = xdgDir.join(appSuffix).join(browserName)
        trace("checking for xdg config at {config_path:?}")
        var metadata = configPath.metadata()
        if (metadata.isErr() && browserName.contains('-')) {
            // as per the spec, we need to replace '-' with /
            val childPath = browserName.replace('-', "/")
            configPath = xdgDir.join(appSuffix).join(childPath)
            metadata = configPath.metadata()
        }
        if (metadata.isOk()) {
            // we've found the config file, so we try running using that
            configFound = true
            run {
                val matchVal = openUsingXdgConfig(configPath, options, url)
                when (matchVal) { is RustResult.Ok -> {
                    val x = matchVal.okValue()
                    return RustResult.Ok(x)
                }; is RustResult.Err -> {
                    val err = matchVal.errValue()
                    // if we got an error other than NotFound, then we short
                    // circuit, and do not try any more options, else we
                    // continue to try more
                    if (err.kind() != ErrorKind.NotFound) {
                        return RustResult.Err(err)
                    }
                } }
            }
        }
    }
    return if (configFound) {
        RustResult.Err(Error.new(ErrorKind.Other, "xdg-open failed"))
    } else {
        RustResult.Err(Error.new(ErrorKind.NotFound, "no valid xdg config found"))
    }
}

/**
 * Opens `url` using xdg configuration found in `configPath`
 *
 * See https://specifications.freedesktop.org/desktop-entry-spec/latest for details
 */
internal fun openUsingXdgConfig(configPath: PathBuf, options: BrowserOptions, url: String): Result<Unit> {
    val file = when (val tryResult = File.open(configPath)) { is RustResult.Ok -> tryResult.okValue(); is RustResult.Err -> return RustResult.Err(tryResult.errValue()) }
    var inDesktopEntry = false
    var hidden = false
    var cmdline: RustAllocString? = null
    var requiresTerminal = false
    // we capture important keys under the [Desktop Entry] section, as defined under:
    // https://specifications.freedesktop.org/desktop-entry-spec/latest/ar01s06.html
    for (line in BufReader.new(file).lines().mapWhile(Result.Ok)) {
        if (line == "[Desktop Entry]") {
            inDesktopEntry = true
        } else if (line.startsWith('[')) {
            inDesktopEntry = false
        } else if (inDesktopEntry && !line.startsWith('#')) {
            when (val matchVal = line.indexOf('=').takeIf { it >= 0 }) {
                null -> {}
                else -> {
                    val idx = matchVal
                    val key = line[0 until idx]
                    val value = line[idx + 1 until line.size]
                    when (key) {
                        "Exec" -> cmdline = value.toOwned()
                        "Hidden" -> hidden = value == "true"
                        "Terminal" -> requiresTerminal = value == "true"
                        else -> Unit
                    }
                }
            }
        }
    }
    if (hidden) {
        // we ignore this config if it was marked hidden/deleted
        return RustResult.Err(Error.new(ErrorKind.NotFound, "xdg config is hidden"))
    }
    return if (cmdline != null) {
        val cmdline1 = cmdline
        // we have a valid configuration
        val cmdarr: Vec<String, Global> = Vec.from(cmdline1.splitAsciiWhitespace().toList())
        val browserCmd = cmdarr.get(0)
        forMatchingPath(browserCmd, { pb: PathBuf ->
            var cmd = Command.new(pb)
            var urlAdded = false
            for (arg in ArrayDeque(cmdarr.asSlice()).skip(1)) {
                when (arg) {
                    "%u", "%U", "%f", "%F" -> {
                        urlAdded = true
                        cmd.arg(url)
                    }
                    else -> cmd.arg(arg)
                }
            }
            if (!urlAdded) {
                // append the url as an argument only if it was not already set
                cmd.arg(url)
            }
            runCommand(cmd, !requiresTerminal, options)
        })
    } else {
        // we don't have a valid config
        RustResult.Err(Error.new(ErrorKind.NotFound, "not a valid xdg config"))
    }
}

/**
 * Get the list of directories in which the desktop file needs to be searched
 */
internal fun getXdgDirs(): Vec<PathBuf, Global> {
    val xdgDirs: Vec<PathBuf, Global> = Vec.new()
    val dataHome = (variable(OsStr.new("XDG_DATA_HOME")).ok()?.let({ PathBuf.from(it) }).filter({ path -> path.isAbsolute() }) ?: { homeDir()?.let({ path -> path.join(".local/share") }) }())
    if (dataHome != null) {
        val dataHome1 = dataHome
        xdgDirs.push(dataHome1)
    }
    when (val matchVal = variable(OsStr.new("XDG_DATA_DIRS"))) {
        is RustResult.Ok -> {
            val dataDirs = matchVal.okValue()
            for (d in dataDirs.split(':')) {
                xdgDirs.push(PathBuf.from(d))
            }
        }
        else -> {
            xdgDirs.push(PathBuf.from("/usr/local/share"))
            xdgDirs.push(PathBuf.from("/usr/share"))
        }
    }
    return xdgDirs
}

/**
 * Returns true if specified command refers to a known list of text browsers
 */
internal fun isTextBrowser(pb: Path): Boolean {
    for (browser in ArrayDeque(TEXT_BROWSERS)) {
        if (pb.endsWith(browser)) {
            return true
        }
    }
    return false
}

internal fun <T> forMatchingPath(name: String, op: (PathBuf) -> Result<T>): Result<T> {
    val err = RustResult.Err(Error.new(ErrorKind.NotFound, "command not found"))
    // if the name already includes path separator, we should not try to do a PATH search on it
    // as it's likely an absolutely or relative name, so we treat it as such.
    if (name.contains(MAIN_SEPARATOR)) {
        val pb = PathBuf.from(name)
        when (val matchVal = pb.metadata()) {
            is RustResult.Ok -> {
                val metadata = matchVal.okValue()
                if (metadata.isFile() && metadata.permissions().mode() and 73 != 0) {
                    return op(pb)
                }
            }
            else -> {
                return err
            }
        }
    } else {
        // search for this name inside PATH
        when (val matchVal1 = variable(OsStr.new("PATH"))) {
            is RustResult.Ok -> {
                val path = matchVal1.okValue()
                for (entry in path.split(':')) {
                    val pb1 = PathBuf.from(entry)
                    pb1.push(name)
                    when (val matchVal2 = pb1.metadata()) {
                        is RustResult.Ok -> {
                            val metadata1 = matchVal2.okValue()
                            if (metadata1.isFile() && metadata1.permissions().mode() and 73 != 0) {
                                return op(pb1)
                            }
                        }
                        else -> {}
                    }
                }
            }
            else -> {}
        }
    }
    // return the not found err, if we didn't find anything above
    return err
}

public var TEXT_BROWSERS: List<String> = listOf("lynx", "links", "links2", "elinks", "w3m", "eww", "netrik", "retawq", "curl")

public open class WindowsConfig(
    public var root: PathBuf,
    public var cmdPath: PathBuf,
    public var powershellPath: PathBuf?,
) {
    public companion object
}

/**
 * Returns a [WindowsConfig] by iterating over PATH entries. This seems to be
 * the fastest way to determine this.
 */
public fun getWslWinConfig(): Result<WindowsConfig> {
    val errFn = { Error.new(ErrorKind.NotFound, "invalid windows config") }
    return when (val matchVal = varOs(OsStr.new("PATH"))) {
        null -> {
            RustResult.Err(errFn())
        }
        else -> {
            val pathEnv = matchVal
            var root: PathBuf? = null
            var cmdPath: PathBuf? = null
            var powershellPath: PathBuf? = null
            for (path in splitPaths(pathEnv)) {
                val pathS = path.toStringLossy().toAsciiLowercase()
                val pathS1 = pathS.trimEnd('/')
                if (pathS1.endsWith("/windows/system32")) {
                    root = when (val tryResult = canonicalize(path.join("../.."))) { is RustResult.Ok -> tryResult.okValue(); is RustResult.Err -> return RustResult.Err(tryResult.errValue()) }
                    cmdPath = path.join("cmd.exe")
                    break
                }
            }
            if (root != null) {
                val root1 = root
                for (path1 in splitPaths(pathEnv)) {
                    if (path1.startsWith(root1)) {
                        val pb = path1.join("powershell.exe")
                        if (pb.isFile()) {
                            powershellPath = pb
                        }
                    }
                }
            }
            if (root != null) {
                val root2 = root
                val cmdPath1 = (cmdPath ?: (root2).join("windows/system32/cmd.exe"))
                RustResult.Ok(WindowsConfig(root = root2, cmdPath = cmdPath1, powershellPath = powershellPath))
            } else {
                RustResult.Err(errFn())
            }
        }
    }
}

/**
 * Try to get default browser command from powershell.exe
 */
public fun getWslWindowsBrowserPs(wc: WindowsConfig, url: TargetType): Result<Command> {
    val errFn = { Error.new(ErrorKind.NotFound, "powershell.exe error") }
    val psExe = when (val tryResult = (wc.powershellPath?.let { RustResult.Ok(it) } ?: RustResult.Err(errFn()))) { is RustResult.Ok -> tryResult.okValue(); is RustResult.Err -> return RustResult.Err(tryResult.errValue()) }
    val cmd = Command.new(psExe)
    cmd.arg("-NoLogo").arg("-NoProfile").arg("-NonInteractive").arg("-Command").arg("-").stdin(Stdio.piped()).stdout(Stdio.piped()).stderr(Stdio.Null())
    debug("running command: \${:?}", cmd)
    val child = when (val tryResult = cmd.spawn()) { is RustResult.Ok -> tryResult.okValue(); is RustResult.Err -> return RustResult.Err(tryResult.errValue()) }
    val stdin = when (val tryResult = (child.stdin.take()?.let { RustResult.Ok(it) } ?: RustResult.Err(errFn()))) { is RustResult.Ok -> tryResult.okValue(); is RustResult.Err -> return RustResult.Err(tryResult.errValue()) }
    when (val tryResult = io.Write.writeAll(stdin, WSL_PS_SCRIPT.encodeToByteArray().map { it.toUByte() })) { is RustResult.Ok -> tryResult.okValue(); is RustResult.Err -> return RustResult.Err(tryResult.errValue()) }
    drop(stdin)
    // flush to stdin, and close
    val outputU8 = when (val tryResult = child.waitWithOutput()) { is RustResult.Ok -> tryResult.okValue(); is RustResult.Err -> return RustResult.Err(tryResult.errValue()) }
    val output = RustAllocString.fromUtf8Lossy(outputU8.stdout)
    val output1 = output.trim()
    return if (output1.isEmpty()) {
        RustResult.Err(errFn())
    } else {
        parseWslCmdline(wc, output1, url)
    }
}

/**
 * Try to get default browser command from cmd.exe
 */
public fun getWslWindowsBrowserCmd(wc: WindowsConfig, url: TargetType): Result<Command> {
    val errFn = { Error.new(ErrorKind.NotFound, "cmd.exe error") }
    val cmd = Command.new(wc.cmdPath)
    cmd.arg("/Q").arg("/C").arg("ftype http").stdin(Stdio.Null()).stdout(Stdio.piped()).stderr(Stdio.Null())
    debug("running command: \${:?}", cmd)
    val outputU8 = when (val tryResult = cmd.output()) { is RustResult.Ok -> tryResult.okValue(); is RustResult.Err -> return RustResult.Err(tryResult.errValue()) }
    val output = RustAllocString.fromUtf8Lossy(outputU8.stdout)
    val output1 = output.trim()
    return if (output1.isEmpty()) {
        RustResult.Err(errFn())
    } else {
        parseWslCmdline(wc, output1, url)
    }
}

/**
 * Given the configured command line `cmdline` in registry, and the given `url`,
 * return the appropriate `Command` to invoke
 */
internal fun parseWslCmdline(wc: WindowsConfig, cmdline: String, url: TargetType): Result<Command> {
    val tokens: Vec<RustAllocString, Global> = Vec.new()
    val filepath = when (val tryResult = wslGetFilepathFromUrl(wc, url)) { is RustResult.Ok -> tryResult.okValue(); is RustResult.Err -> return RustResult.Err(tryResult.errValue()) }
    val fp = filepath
    forEachToken(cmdline, { token: String ->
        if (when (token) {
            "%0", "%1" -> true
            else -> false
        }) {
            tokens.push(fp.clone())
        } else {
            tokens.push(token.toString())
        }
    })
    return if (tokens.isEmpty()) {
        RustResult.Err(Error.new(ErrorKind.NotFound, "invalid command"))
    } else {
        val progpath = when (val tryResult = wslPathWin2lin(wc, tokens.get(0).asStr())) { is RustResult.Ok -> tryResult.okValue(); is RustResult.Err -> return RustResult.Err(tryResult.errValue()) }
        val cmd = Command.new(progpath)
        if (tokens.len() > 1) {
            cmd.args(((tokens).asSlice().subList(1, (tokens).len())))
        }
        RustResult.Ok(cmd)
    }
}

internal fun wslGetFilepathFromUrl(wc: WindowsConfig, target: TargetType): Result<RustAllocString> {
    val url = target.value
    return if (url.scheme() == "file") {
        if (url.host() == null) {
            val path = when (val tryResult = url.toFilePath().mapErr({ Error.new(ErrorKind.NotFound, "invalid path") })) { is RustResult.Ok -> tryResult.okValue(); is RustResult.Err -> return RustResult.Err(tryResult.errValue()) }
            wslPathLin2win(wc, path)
        } else {
            RustResult.Ok(RustAllocString.from("\\\\wsl\$" + (url.path().replace('/', "\\"))))
        }
    } else {
        RustResult.Ok(RustAllocString.from(url.asStr()))
    }
}

/**
 * Converts a windows path to linux `PathBuf`
 */
internal fun wslPathWin2lin(wc: WindowsConfig, path: String): Result<PathBuf> {
    val errFn = { Error.new(ErrorKind.NotFound, "invalid windows path") }
    return if (path.length > 3) {
        val pfx = path.substring(0 until 3)
        if (when (pfx) {
            "C:\\", "c:\\" -> true
            else -> false
        }) {
            val winPath = path.substring(3).replace('\\', "/")
            RustResult.Ok(wc.root.join(winPath))
        } else {
            RustResult.Err(errFn())
        }
    } else {
        RustResult.Err(errFn())
    }
}

/**
 * Converts a linux path to windows. We using `String` instead of `OsString` as
 * return type because the `OsString` will be different b/w Windows & Linux.
 */
internal fun wslPathLin2win(wc: WindowsConfig, path: AsRef<Path>): Result<RustAllocString> {
    val path1 = path.asRef()
    return when (val matchVal = path1.stripPrefix(wc.root)) {
        is RustResult.Ok -> {
            val path2 = matchVal.okValue()
            // windows can access this path directly
            RustResult.Ok(RustAllocString.from("C:\\${path2.asOsStr().toStringLossy()}").replace('/', "\\"))
        }
        else -> {
            // windows needs to access it via network
            val wslHostname = when (val tryResult = getWslDistroName(wc)) { is RustResult.Ok -> tryResult.okValue(); is RustResult.Err -> return RustResult.Err(tryResult.errValue()) }
            RustResult.Ok(RustAllocString.from("\\\\wsl\$\\$wslHostname${path1.asOsStr().toStringLossy()}").replace('/', "\\"))
        }
    }
}

/**
 * Gets the WSL distro name
 */
internal fun getWslDistroName(wc: WindowsConfig): Result<RustAllocString> {
    val errFn = { Error.new(ErrorKind.Other, "unable to determine wsl distro name") }
    // mostly we should be able to get it from the WSL_DISTRO_NAME env var
    return when (val matchVal = variable(OsStr.new("WSL_DISTRO_NAME"))) {
        is RustResult.Ok -> {
            val wslHostname = matchVal.okValue()
            RustResult.Ok(wslHostname)
        }
        else -> {
            // but if not (e.g. if we were running as root), we can invoke
            // powershell.exe to determine pwd and from there infer the distro name
            val psexe = when (val tryResult = (wc.powershellPath?.let { RustResult.Ok(it) } ?: RustResult.Err(errFn()))) { is RustResult.Ok -> tryResult.okValue(); is RustResult.Err -> return RustResult.Err(tryResult.errValue()) }
            val cmd = Command.new(psexe)
            cmd.arg("-NoLogo").arg("-NoProfile").arg("-NonInteractive").arg("-Command").arg("\$loc = Get-Location\nWrite-Output \$loc.Path").currentDir("/").stdin(Stdio.Null()).stderr(Stdio.Null())
            debug("running command: \${:?}", cmd)
            val outputU8 = when (val tryResult = cmd.output()) { is RustResult.Ok -> tryResult.okValue(); is RustResult.Err -> return RustResult.Err(tryResult.errValue()) }.stdout
            val output = RustAllocString.fromUtf8Lossy(outputU8)
            val output1 = output.trimEnd('\\')
            val idx = when (val tryResult = ((output1.indexOf("::\\\\").takeIf { it >= 0 })?.let { RustResult.Ok(it) } ?: RustResult.Err(errFn()))) { is RustResult.Ok -> tryResult.okValue(); is RustResult.Err -> return RustResult.Err(tryResult.errValue()) }
            RustResult.Ok(RustAllocString.from((output1.substring(idx + 9)).trim()))
        }
    }
}

/**
 * Powershell script to get the default browser command.
 *
 * Adapted from https://stackoverflow.com/a/60972216
 */
public val WSL_PS_SCRIPT: String = "\n\$Signature = @\"\nusing System;\nusing System.Runtime.InteropServices;\nusing System.Text;\npublic static class Win32Api\n{\n\n    [DllImport(\"Shlwapi.dll\", SetLastError = true, CharSet = CharSet.Auto)]\n    static extern uint AssocQueryString(AssocF flags, AssocStr str, string pszAssoc, string pszExtra,[Out] System.Text.StringBuilder pszOut, ref uint pcchOut);\n\n    public static string GetDefaultBrowser()\n    {\n        AssocF assocF = AssocF.IsProtocol;\n        AssocStr association = AssocStr.Command;\n        string assocString = \"http\";\n\n        uint length = 1024; // we assume 1k is sufficient memory to hold the command\n        var sb = new System.Text.StringBuilder((int) length);\n        uint ret = ret = AssocQueryString(assocF, association, assocString, null, sb, ref length);\n\n        return (ret != 0) ? null : sb.ToString();\n    }\n\n    [Flags]\n    internal enum AssocF : uint\n    {\n        IsProtocol = 0x1000,\n    }\n\n    internal enum AssocStr\n    {\n        Command = 1,\n        Executable,\n    }\n}\n\"@\n\nAdd-Type -TypeDefinition \$Signature\n\nWrite-Output \$([Win32Api]::GetDefaultBrowser())\n"
