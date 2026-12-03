package com.samsung.android.pccga.baseutil.logger

/**
 * Sink the [Logger] facade writes to.
 *
 * Kept as an interface so a test or a tool can replace the sink through
 * [Logger.setLogger] without touching the call sites.
 */
interface Log {
    fun d(subTag: String, msg: String)

    fun i(subTag: String, msg: String)

    fun w(subTag: String, msg: String)

    fun w(subTag: String, msg: String, th: Throwable)

    fun e(subTag: String, msg: String)

    fun e(subTag: String, msg: String, th: Throwable)
}
