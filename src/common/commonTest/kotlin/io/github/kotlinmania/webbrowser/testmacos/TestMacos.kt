// port-lint: tests tests/test_macos.rs
package io.github.kotlinmania.webbrowser.testmacos

import io.github.kotlinmania.url.Url
import io.github.kotlinmania.webbrowser.common.checkBrowser
import io.github.kotlinmania.webbrowser.common.checkLocalFile

public val TEST_PLATFORM: String = "macos"

public class TestMacosTests {
    @kotlin.test.Test
    public fun testOpenDefault() {
        checkBrowser(Browser.Default, TEST_PLATFORM)
    }

    @kotlin.test.Test
    public fun testOpenSafari() {
        checkBrowser(Browser.Safari, TEST_PLATFORM)
    }

    // @Test(flavor = "multiThread", workerThreads = 2)
    // @ignore
    // async fn testOpenFirefox() (
    // checkBrowser(Browser.Firefox, TEST_PLATFORM).await;
    // )
    @kotlin.test.Test
    public fun testOpenChrome() {
        checkBrowser(Browser.Chrome, TEST_PLATFORM)
    }

    @kotlin.test.Test
    public fun testExistenceDefault() {
        check(Browser.isAvailable()) { "should have found a browser" }
    }

    @kotlin.test.Test
    public fun testExistenceSafari() {
        check(Browser.Safari.exists()) { "should have found Safari" }
    }

    @kotlin.test.Test
    public fun testNonExistenceWebpositive() {
        check(!Browser.WebPositive.exists()) { "should not have found WebPositive" }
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
        val err = open("file:///etc/passwd").expectErr("expected non-http url to fail in hardened mode")
        check(err.kind() == ErrorKind.InvalidInput)
    }
}
