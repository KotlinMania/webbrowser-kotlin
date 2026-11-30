@file:OptIn(ExperimentalUnsignedTypes::class)

package io.github.kotlinmania.webbrowser.windows

import io.github.kotlinmania.rustlang.core.ptr.ConstPtr
import io.github.kotlinmania.rustlang.core.ptr.MutPtr

private object WindowsJniBridge {
    init {
        loadNativeLibrary()
    }

    private fun loadNativeLibrary() {
        val osRaw = System.getProperty("os.name", "").lowercase()
        val archRaw = System.getProperty("os.arch", "").lowercase()
        val hostPlatform =
            when {
                osRaw.contains("win") -> "windows"
                osRaw.contains("mac") || osRaw.contains("darwin") -> "macos"
                else -> "linux"
            }
        val hostArch =
            when {
                archRaw == "aarch64" || archRaw == "arm64" -> "aarch64"
                archRaw == "amd64" || archRaw == "x86_64" -> "x86_64"
                else -> archRaw
            }
        val libFileName =
            when (hostPlatform) {
                "windows" -> "webbrowser_jni.dll"
                "macos" -> "libwebbrowser_jni.dylib"
                else -> "libwebbrowser_jni.so"
            }
        val pathSep = System.getProperty("path.separator", ":")
        val libPathProp = System.getProperty("java.library.path", "")
        for (dirEntry in libPathProp.split(pathSep)) {
            if (dirEntry.isEmpty()) continue
            val candidate = java.io.File(dirEntry, libFileName)
            if (candidate.isFile) {
                System.load(candidate.absolutePath)
                return
            }
        }
        val resourcePath = "io/github/kotlinmania/webbrowser/native/$hostPlatform-$hostArch/$libFileName"
        val stream = WindowsJniBridge::class.java.classLoader?.getResourceAsStream(resourcePath)
        if (stream != null) {
            val suffix = "." + libFileName.substringAfterLast('.')
            val extracted = java.nio.file.Files.createTempFile("webbrowser_jni-", suffix).toFile()
            extracted.deleteOnExit()
            stream.use { input ->
                extracted.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            System.load(extracted.absolutePath)
            return
        }
        System.loadLibrary("webbrowser_jni")
    }

    @JvmStatic
    external fun webbrowserWindowsAssocQueryStringW(flags: Int, string: Int, association: Long, extra: Long, out: Long, outLen: Long): Int
}

public actual fun assocQueryStringW(flags: UInt, string: Int, association: ConstPtr, extra: ConstPtr, out: MutPtr, outLen: MutPtr): Int =
    WindowsJniBridge.webbrowserWindowsAssocQueryStringW(flags.toInt(), string, association.rawAddress, extra.rawAddress, out.rawAddress, outLen.rawAddress)
