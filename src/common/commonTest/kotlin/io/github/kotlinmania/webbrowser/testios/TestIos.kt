// port-lint: tests tests/test_ios.rs
package io.github.kotlinmania.webbrowser.testios

import io.github.kotlinmania.rustlang.core.error.Error
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.webbrowser.checkRequestReceivedUsing

public val TEST_PLATFORM: String = "ios"

public fun getIpv4Address(): String {
    val output = Command.new("sh").arg("-c").arg("ifconfig | grep 'inet ' | awk '{ print \$2 }' | grep -v ^127.0.0").output().expect("failed to get non-local ipv4 address")
    return (String.fromUtf8(output.stdout).expect("unable to parse output into utf8").split('\n').next() ?: error("no ip address found")).into()
}

public fun runCmd(appDir: PathBuf, args: List<String>): Result<ExitStatus, Error> = Command.new(args[0]).args(((args).subList(1, (args).size))).stdout(Stdio.inherit()).stderr(Stdio.inherit()).currentDir(appDir).status()

public class TestIosTests {
    // to run this test, run it as:
    // cargo test --test testIos -- --ignored
    //
    // MAKE SURE: an iOS simulator instance is already running
    @kotlin.test.Test
    public fun testIos() {
        val uri = "/$testPlatform"
        val ipv4 = getIpv4Address()
        val appDir = PathBuf.from("/Volumes/stuff/Projects/kotlinmania/webbrowser-kotlin/tmp/webbrowser")
        appDir.push("tests/test-ios-app")
        // build test glue code
        val glueDir = PathBuf.from(appDir)
        glueDir.push("testglue")
        runCmd(glueDir, listOf("./build")).expect("glue code build failed")
        val compileApp =
            {
                runCmd(appDir, listOf("xcrun", "xcodebuild", "-project", "test-ios-app.xcodeproj", "-configuration", "Debug", "-sdk", "iphonesimulator", "-destination", "platform=iOS Simulator,name=iphone-latest", "-arch", if (false) {
                    "arm64"
                } else {
                    "x86_64"
                }))
            }
        compileApp().expect("compilation warm up failed for the app")
        // invoke server
        checkRequestReceivedUsing(uri, ipv4, { url, port ->
            // modify ios app code to use the correct url
            var swiftSrc = PathBuf.from(appDir)
            swiftSrc.push("test-ios-app/ContentView.swift")
            val oldCode = readToString(swiftSrc).expect("failed to read ContentView.swift")
            val newCode =
                oldCode.split('\n').map({ s ->
                    if (s.startsWith("let SERVER_URL")) {
                        "let SERVER_URL = \"$url\""
                    } else {
                        s.into()
                    }
                }).toMutableList().join("\n")
            write(swiftSrc, newCode).expect("failed to modify ContentView.swift")
            val revertCode = { write(swiftSrc, oldCode).expect("failed to revert code") }
            val handleExecResult =
                { result: Result<ExitStatus, Error>, errMsg: String ->
                    revertCode()
                    val success =
                        when (result) { is Result.Ok<*, *> -> {
                            val status = result.okValue()
                            status.success()
                        }; is Result.Err<*, *> -> {
                            false
                        } }
                    if (!success) {
                        println("$errMsg")
                        exit(1)
                    }
                }
            // build app
            val execResult = compileApp()
            handleExecResult(execResult, "failed to build ios app")
            // launch app on simulator
            val execResult1 = runCmd(appDir, listOf("xcrun", "simctl", "install", "booted", "build/Debug-iphonesimulator/test-ios-app.app"))
            handleExecResult(execResult1, "failed to install app on simulator")
            val execResult2 = runCmd(appDir, listOf("xcrun", "simctl", "launch", "booted", "in.rootnet.webbrowser.test-ios-app"))
            handleExecResult(execResult2, "failed to launch app on simulator")
            // revert to the old code
            revertCode()
        })
    }

    @kotlin.test.Test
    public fun testExistenceDefault() {
        check(Browser.isAvailable()) { "should have found a browser" }
    }
}
