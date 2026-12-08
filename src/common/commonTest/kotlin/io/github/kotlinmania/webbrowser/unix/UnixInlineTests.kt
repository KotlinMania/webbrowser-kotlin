// port-lint: tests unix.rs
package io.github.kotlinmania.webbrowser.unix

import io.github.kotlinmania.envlogger.tryInit
import io.github.kotlinmania.webbrowser.BrowserOptions
import io.github.kotlinmania.rustlang.core.result.Result as RustResult

public fun getTempPath(name: String, suffix: String): String {
    val pid = id()
    return tempDir().join("$name.$pid.$suffix").intoOsString().intoString().expect("failed to convert into string")
}

public class UnixTestsXdgInlineTests {
    @kotlin.test.Test
    public fun testXdgOpenLocalFile() {
        tryInit()
        // ensure flag file is not existing
        val flagPath = getTempPath("test_xdg", "flag")
        removeFile(flagPath)
        // create browser script
        val txtPath = getTempPath("test_xdf", "txt")
        val browserPath = getTempPath("test_xdg", "browser")
        run {
            val browserFile = File.create(browserPath).expect("failed to create browser file")
            browserFile.writeFmt("#!/bin/bash\n                if [ \"\$1\" != \"p1\" ]; then\n                    echo \"1st parameter should've been p1\" >&2\n                    exit 1\n                elif [ \"\$2\" != \"$txtPath\" ]; then\n                    echo \"2nd parameter should've been $txtPath\" >&2\n                    exit 1\n                elif [ \"\$3\" != \"p3\" ]; then\n                    echo \"3rd parameter should've been p3\" >&2\n                    exit 1\n                fi\n\n                echo \"\$2\" > \"$flagPath\"\n            ")
            val perms = browserFile.metadata().expect("failed to get permissions").permissions()
            perms.setMode(493)
            browserFile.setPermissions(perms)
        }
        // create xdg desktop config
        val configPath = getTempPath("test_xdg", "desktop")
        run {
            val xdgFile = File.create(configPath).expect("failed to create xdg desktop file")
            xdgFile.writeFmt("# this line should be ignored\n[Desktop Entry]\nExec=$browserPath p1 %u p3\n[Another Entry]\nExec=/bin/ls\n# the above Exec line should be getting ignored\n            ")
        }
        // now try opening browser using above desktop config
        val result = openUsingXdgConfig(PathBuf.from(configPath), BrowserOptions.default(), txtPath)
        // we need to wait until the flag file shows up due to the async
        // nature of browser invocation
        for (unused in 0 until 10) {
            if (readToString(flagPath).isOk()) {
                break
            }
            sleep(Duration.fromMillis(500))
        }
        sleep(Duration.fromMillis(500))
        // validate that the flag file contains the url we passed
        check(readToString(flagPath).expect("flag file not found").trim() == txtPath)
        check(result.isOk())
        // delete all temp files
        removeFile(txtPath)
        removeFile(flagPath)
        removeFile(browserPath)
        removeFile(configPath)
        check(result.isOk())
    }
}
