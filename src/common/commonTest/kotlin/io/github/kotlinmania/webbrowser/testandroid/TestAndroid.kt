// port-lint: tests tests/test_android.rs
package io.github.kotlinmania.webbrowser.testandroid

import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.webbrowser.checkRequestReceivedUsing

public val TEST_PLATFORM: String = "android"

public class TestAndroidTests {
    // to run this test, run it as:
    // cargo test --test testAndroid -- --ignored
    //
    // For this to run, we need ANDROID_NDK_ROOT env defined, e.g.
    // ANDROID_NDK_ROOT=$ANDROID_SDK_ROOT/ndk/22.1.7171670
    //
    @kotlin.test.Test
    public fun testAndroid() {
        val appDir = PathBuf.from(env("CARGO_MANIFEST_DIR"))
        appDir.push("tests/test-android-app")
        val uri = "/$testPlatform"
        checkRequestReceivedUsing(uri, "127.0.0.1", { url, port ->
            // modify android app code to use the correct url
            var libRs = PathBuf.from(appDir)
            libRs.push("src/lib.rs")
            val oldCode = readToString(libRs).expect("failed to read lib.rs for android app")
            val newCode =
                oldCode.split('\n').map({ s ->
                    if (s.startsWith("const SERVER_URL")) {
                        "const SERVER_URL: &str = \"$url\";"
                    } else {
                        s.into()
                    }
                }).toMutableList().join("\n")
            write(libRs, newCode).expect("failed to modify src/lib.rs")
            debug("modified src/lib.rs to use {url}")
            // uninstall previous app version if existing
            var adbCmd = Command.new("adb")
            adbCmd.arg("uninstall").arg("rust.test_android_app")
            when (val matchVal = adbCmd.currentDir(appDir).status()) {
                is Result.Ok<*, *> -> {
                    val status = matchVal.okValue()
                    if (status.success()) {
                        info("adb uninstall successful")
                    } else {
                        error("adb uninstall failed")
                    }
                }
                else -> {
                    error("failed to run {adb_cmd:?}")
                }
            }
            val adbReversePort = "tcp:$port"
            var adbCmd1 = Command.new("adb")
            adbCmd1.arg("reverse").arg(adbReversePort).arg(adbReversePort)
            check(adbCmd1.status().expect("Failed to invoke").success()) { "Failed to run $adbCmd" }
            // invoke app in android
            var apkRunCmd = Command.new("cargo")
            apkRunCmd.arg("apk").arg("run")
            when (val matchVal1 = optionEnv("ANDROID_TARGET")) {
                null -> {}
                else -> {
                    val target = matchVal1
                    apkRunCmd.arg("--target").arg(target)
                }
            }
            apkRunCmd.arg("--no-logcat")
            val apkRunStatus = apkRunCmd.currentDir(appDir).status()
            // revert to the old code
            write(libRs, oldCode).expect("failed to modify src/lib.rs")
            // check for apk run status
            check(apkRunStatus.expect("Failed to invoke").success()) { "failed to run $apkRunCmd" }
        })
    }

    @kotlin.test.Test
    public fun testExistenceDefault() {
        check(Browser.isAvailable()) { "should have found a browser" }
    }

    @kotlin.test.Test
    public fun testNonExistenceSafari() {
        check(!Browser.Safari.exists()) { "should not have found Safari" }
    }
}
