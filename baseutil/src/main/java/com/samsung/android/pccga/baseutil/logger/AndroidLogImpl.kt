package com.samsung.android.pccga.baseutil.logger

/** [Log] sink that writes to logcat under a single application wide tag. */
class AndroidLogImpl : Log {

    override fun d(subTag: String, msg: String) {
        android.util.Log.d(tag(), "[$subTag] $msg")
    }

    override fun i(subTag: String, msg: String) {
        android.util.Log.i(tag(), "[$subTag] $msg")
    }

    override fun w(subTag: String, msg: String) {
        android.util.Log.w(tag(), "[$subTag] $msg")
    }

    override fun w(subTag: String, msg: String, th: Throwable) {
        android.util.Log.w(tag(), "[$subTag] $msg", th)
    }

    override fun e(subTag: String, msg: String) {
        android.util.Log.e(tag(), "[$subTag] $msg")
    }

    override fun e(subTag: String, msg: String, th: Throwable) {
        android.util.Log.e(tag(), "[$subTag] $msg", th)
    }

    companion object {
        private const val TAG = "SPG"

        private fun tag() = PccTag.of(TAG)
    }
}
