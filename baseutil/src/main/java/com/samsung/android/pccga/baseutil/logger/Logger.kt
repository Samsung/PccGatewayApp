package com.samsung.android.pccga.baseutil.logger

/**
 * Logging entry point for the gateway.
 *
 * Every line goes out under one application wide tag, with the caller supplied `subTag`
 * naming the area, so a single logcat filter shows the whole gateway.
 *
 * Callers must pass metadata only. Request and response payloads cross the Private Compute Core
 * boundary through this application, and logcat is outside that boundary.
 */
object Logger {

    private var logImpl: Log = AndroidLogImpl()

    fun setLogger(log: Log) {
        logImpl = log
    }

    @JvmStatic
    fun d(subTag: String, msg: String) = logImpl.d(subTag, msg)

    @JvmStatic
    fun i(subTag: String, msg: String) = logImpl.i(subTag, msg)

    @JvmStatic
    fun w(subTag: String, msg: String) = logImpl.w(subTag, msg)

    @JvmStatic
    fun w(subTag: String, msg: String, th: Throwable) = logImpl.w(subTag, msg, th)

    @JvmStatic
    fun e(subTag: String, msg: String) = logImpl.e(subTag, msg)

    @JvmStatic
    fun e(subTag: String, msg: String, th: Throwable) = logImpl.e(subTag, msg, th)
}
