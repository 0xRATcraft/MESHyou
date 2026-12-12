package ru.ratcraft.meshyou.plugin

/**
 * JNI-мост к встроенному QuickJS (`libquickjs_jni.so`, ABI: arm64-v8a,
 * armeabi-v7a, x86_64). Библиотека собирается из quickjs-ng и лежит в
 * `androidMain/jniLibs`.
 *
 * Если библиотека по какой-то причине не загрузилась, [isLoaded] остаётся
 * false, и плагины честно сообщают, что движок недоступен, вместо падения.
 */
internal object QuickJsBridge {

    val isLoaded: Boolean = runCatching {
        System.loadLibrary("quickjs_jni")
        true
    }.getOrDefault(false)

    /** Создаёт контекст и выполняет entry-скрипт. 0 — ошибка. */
    external fun nativeCreate(entryScript: String, memoryLimitBytes: Long): Long

    /** Выполняет скрипт в контексте. Возвращает JSON или строку с префиксом `E:`. */
    external fun nativeEval(handle: Long, script: String, timeoutMs: Long): String

    /** Вызывает глобальную функцию с JSON-аргументом. */
    external fun nativeCall(handle: Long, functionName: String, argsJson: String, timeoutMs: Long): String

    external fun nativeFree(handle: Long)
}
