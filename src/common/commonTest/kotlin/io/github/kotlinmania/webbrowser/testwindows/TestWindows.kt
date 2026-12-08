// port-lint: tests tests/test_windows.rs
package io.github.kotlinmania.webbrowser.testwindows

import io.github.kotlinmania.url.Url
import io.github.kotlinmania.webbrowser.common.checkBrowser
import io.github.kotlinmania.webbrowser.common.checkLocalFile

public val TEST_PLATFORM: String = "windows"

public class TestWindowsTests {
    @kotlin.test.Test
    public fun testOpenDefault() {
        checkBrowser(Browser.Default, TEST_PLATFORM)
    }

    @kotlin.test.Test
    public fun testOpenInternetExplorer() {
        checkBrowser(Browser.InternetExplorer, TEST_PLATFORM)
    }

    @kotlin.test.Test
    public fun testExistenceDefault() {
        check(Browser.isAvailable()) { "should have found a browser" }
    }

    @kotlin.test.Test
    public fun testNonExistenceSafari() {
        check(!Browser.Safari.exists()) { "should not have found Safari" }
    }

    @kotlin.test.Test
    public fun testLocalFileAbsPath() {
        checkLocalFile(Browser.Default, null, { pb ->
            pb.asOsStr().toStringLossy().into()
        })
    }

    @kotlin.test.Test
    public fun testLocalFileRelPath() {
        val cwd = currentDir().expect("unable to get current dir")
        checkLocalFile(Browser.Default, null, { pb ->
            (pb.takeIf { it.startsWith(cwd) }?.removePrefix(cwd) ?: error("strip prefix failed")).asOsStr().toStringLossy().into()
        })
    }

    @kotlin.test.Test
    public fun testLocalFileUri() {
        checkLocalFile(Browser.Default, null, { pb ->
            Url.fromFilePath(pb).expect("failed to convert path to url").toString()
        })
    }

    @kotlin.test.Test
    public fun testHardenedMode() {
        val err = open("file:///blah.html").expectErr("expected non-http url to fail in hardened mode")
        check(err.kind() == ErrorKind.InvalidInput)
    }
}
