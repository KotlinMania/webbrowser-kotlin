// port-lint: tests tests/common.rs
@file:OptIn(ExperimentalUnsignedTypes::class)

package io.github.kotlinmania.webbrowser.common

import io.github.kotlinmania.envlogger.tryInit
import io.github.kotlinmania.rand.rngs.threadRng
import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.tokio.spawn
import io.github.kotlinmania.tokio.time.Duration
import io.github.kotlinmania.tokio.time.sleep
import io.github.kotlinmania.urlencoding.decode

public open class AppState internal constructor(
    txCtorArg: cbc.Sender<String>,
) {
    public var tx: cbc.Sender<String> = txCtorArg
        internal set

    public open fun clone(): AppState = AppState(tx)

    public companion object {
        public operator fun invoke(
            tx: cbc.Sender<String>,
        ): AppState = AppState(
            txCtorArg = tx,
        )
    }
}

public fun logHandler(req: HttpRequest, data: web.Data<AppState>): Responder {
    if (data.tx.send(req.uri().toString()).isErr()) {
        error("channel send failed")
    }
    val uri = req.uri()
    return if (uri.path() == URI_PNG_1PX) {
        HttpResponse.Ok().contentType("image/png").body(PNG_1PX.toVec())
    } else {
        HttpResponse.Ok().contentType("text/html; charset=utf-8").body("<html><body><p>URI: ${req.uri()}</p><script type=\"text/javascript>window.close();</script></body></html>")
    }
}

public fun delayedResponse(req: HttpRequest): Responder {
    val qs = req.queryString()
    val ms: ULong = (qs.replace("ms=", "").toULongOrNull()?.let { Result.Ok<ULong, String>(it) } ?: Result.Err<ULong, String>("failed to parse ULong")).expect("failed to parse millis")
    sleep(Duration.fromMillis(ms))
    return HttpResponse.Ok().contentType("text/html; charset=utf-8").body("<html><body><p>Delayed by ${qs}ms</p></body></html>")
}

public fun checkRequestReceivedUsing(uri: String, host: String, op: (String, UShort) -> Unit) {
    // initialize env logger
    tryInit()
    // start the server on a random port
    val bindAddr = "$host:0"
    val (tx, rx) = cbc.bounded(2)
    val data = AppState(tx = tx.clone())
    val httpServer =
        HttpServer.new({
            val wasmPkgDir = "tests/test-wasm-app/pkg"
            fs.createDirAll(Path.new(wasmPkgDir))
            App.new().service(fs.Files.new("/static/wasm", wasmPkgDir)).service(web.scope("/utils").route("/delay", web.get().to(::delayedResponse))).appData(web.Data.new(data.clone())).defaultService(web.to(::logHandler))
        }).bind(bindAddr).unwrapOrElse({ error("Can not bind to $bindAddr") })
    val port = (httpServer.addrs().first() ?: error("Failed to find bound address")).port()
    val server = httpServer.run()
    val serverHandle = server.handle()
    spawn(server)
    // invoke the op
    op("http://$host:$port$uri", port)
    // wait for the url to be hit
    val timeout = null.map({ s -> s.parse().expect("failed to parse TEST_REQ_TIMEOUT") }).unwrapOr(90)
    run {
        val matchVal = rx.recvTimeout(Duration.fromSecs(timeout))
        when (matchVal) { is Result.Ok<*, *> -> {
            val msg = matchVal.okValue()
            check(decode(msg).unwrap() == uri)
        }; is Result.Err<*, *> -> {
            error("failed to receive uri data")
        } }
    }
    // stop the server
    serverHandle.stop(true)
}

public fun checkRequestReceived(browser: Browser, uri: String) {
    checkRequestReceivedUsing(uri, "127.0.0.1", { url, port ->
        openBrowser(browser, url).expect("failed to open browser")
    })
}

public fun checkLocalFile(browser: Browser, htmlDir: PathBuf?, urlOp: (PathBuf) -> String) {
    val cwd = currentDir().expect("unable to determine current dir")
    val tmpdir = cwd.join("target").join("tmp")
    val htmlDir1 = (htmlDir ?: tmpdir)
    val id = threadRng().nextU32()
    val pb = htmlDir1.join("test.$id.html")
    val imgUri = "$uriPng1px?r=$id"
    checkRequestReceivedUsing(imgUri, "127.0.0.1", { uri, port ->
        val url = urlOp(pb)
        var htmlFile = fs.File.create(pb).expect("failed to create html file")
        htmlFile.writeFmt("<p>html file: ${pb.asOsStr().toStringLossy()}</p><p>url: $url</p>img: <img src=\"$uri\"/>").expect("failed to write html file")
        (htmlFile).let { }
        openBrowser(browser, url).expect("failed to open browser")
    })
    fs.removeFile(pb)
}

public fun checkBrowser(browser: Browser, platform: String) {
    checkRequestReceived(browser, "/$platform")
    checkRequestReceived(browser, "/$platform/😀😀😀")
}

public val URI_PNG_1PX: String = "/img/1px.png"

// generated from https://shoonia.github.io/1x1/#ff4563ff
public val PNG_1PX: UByteArray = ubyteArrayOf(137u.toUByte(), 80u.toUByte(), 78u.toUByte(), 71u.toUByte(), 13u.toUByte(), 10u.toUByte(), 26u.toUByte(), 10u.toUByte(), 0u.toUByte(), 0u.toUByte(), 0u.toUByte(), 13u.toUByte(), 73u.toUByte(), 72u.toUByte(), 68u.toUByte(), 82u.toUByte(), 0u.toUByte(), 0u.toUByte(), 0u.toUByte(), 1u.toUByte(), 0u.toUByte(), 0u.toUByte(), 0u.toUByte(), 1u.toUByte(), 8u.toUByte(), 2u.toUByte(), 0u.toUByte(), 0u.toUByte(), 0u.toUByte(), 144u.toUByte(), 119u.toUByte(), 83u.toUByte(), 222u.toUByte(), 0u.toUByte(), 0u.toUByte(), 0u.toUByte(), 1u.toUByte(), 115u.toUByte(), 82u.toUByte(), 71u.toUByte(), 66u.toUByte(), 0u.toUByte(), 174u.toUByte(), 206u.toUByte(), 28u.toUByte(), 233u.toUByte(), 0u.toUByte(), 0u.toUByte(), 0u.toUByte(), 12u.toUByte(), 73u.toUByte(), 68u.toUByte(), 65u.toUByte(), 84u.toUByte(), 24u.toUByte(), 87u.toUByte(), 99u.toUByte(), 248u.toUByte(), 239u.toUByte(), 154u.toUByte(), 12u.toUByte(), 0u.toUByte(), 3u.toUByte(), 238u.toUByte(), 1u.toUByte(), 168u.toUByte(), 16u.toUByte(), 134u.toUByte(), 253u.toUByte(), 64u.toUByte(), 0u.toUByte(), 0u.toUByte(), 0u.toUByte(), 0u.toUByte(), 73u.toUByte(), 69u.toUByte(), 78u.toUByte(), 68u.toUByte(), 174u.toUByte(), 66u.toUByte(), 96u.toUByte(), 130u.toUByte())
