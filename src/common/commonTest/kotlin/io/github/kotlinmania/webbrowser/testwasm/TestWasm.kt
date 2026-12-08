// port-lint: tests tests/test_wasm.rs
package io.github.kotlinmania.webbrowser.testwasm

import io.github.kotlinmania.webbrowser.checkRequestReceivedUsing

public val TEST_PLATFORM: String = "wasm32"

public class TestWasmTests {
    // to run this test, run it as:
    // cargo test --test testWasm32 -- --ignored
    //
    @kotlin.test.Test
    public fun testWasm32() {
        val uri = "/$testPlatform"
        val ipv4 = "127.0.0.1"
        checkRequestReceivedUsing(uri.into(), ipv4, { url, port ->
            // modify html to use the correct url
            var appDir = PathBuf.from("/Volumes/stuff/Projects/kotlinmania/webbrowser-kotlin/tmp/webbrowser")
            appDir.push("tests/test-wasm-app")
            var srcHtml = PathBuf.from(appDir)
            srcHtml.push("test.html")
            var dstHtml = PathBuf.from(appDir)
            dstHtml.push("pkg/test.html")
            val oldHtml = readToString(srcHtml).expect("failed to read test.html")
            val newHtml = oldHtml.replace("DYNAMIC_URL_TBD", url)
            write(dstHtml, newHtml).expect("failed to update dst test.html")
            // ensure favicon is present
            var favicon = PathBuf.from(appDir)
            favicon.push("pkg/favicon.ico")
            write(favicon, "").expect("failed to create favicon.ico")
            // open browser
            val htmlUrl = url.replace(uri, "/static/wasm/test.html")
            // println("URL: ()", htmlUrl);
            val status = open(htmlUrl)
            // check for browser run status
            status.expect("browser open failed")
        })
    }
}
