package ru.ratcraft.meshyou.plugin

import java.io.File

/**
 * JNI-мост к QuickJS на desktop.
 *
 * Библиотека ищется в трёх местах: `java.library.path`, каталог приложения и
 * `plugins/native`. Пока для текущей ОС библиотека не собрана, [isLoaded]
 * остаётся false, и плагины честно сообщают, что движок недоступен.
 */
internal object QuickJsDesktopBridge {

    val isLoaded: Boolean = loadLibrary()

    private fun loadLibrary(): Boolean {
        val names = when {
            System.getProperty("os.name").lowercase().contains("win") -> listOf("quickjs_jni.dll", "libquickjs_jni.dll")
            System.getProperty("os.name").lowercase().contains("mac") -> listOf("libquickjs_jni.dylib")
            else -> listOf("libquickjs_jni.so")
        }
        runCatching {
            System.loadLibrary("quickjs_jni")
            return true
        }
        val candidates = buildList {
            names.forEach { add(File(it)) }
            add(File(System.getProperty("user.dir"), names.firstOrNull().orEmpty()))
        }
        for (candidate in candidates) {
            if (candidate.isFile) {
                val ok = runCatching { System.load(candidate.absolutePath) }.isSuccess
                if (ok) return true
            }
        }
        return false
    }

    external fun nativeCreate(entryScript: String, memoryLimitBytes: Long): Long

    external fun nativeEval(handle: Long, script: String, timeoutMs: Long): String

    external fun nativeCall(handle: Long, functionName: String, argsJson: String, timeoutMs: Long): String

    external fun nativeFree(handle: Long)
}
