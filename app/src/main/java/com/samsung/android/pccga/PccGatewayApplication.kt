package com.samsung.android.pccga

import android.app.Application
import com.samsung.android.pccga.baseutil.logger.Logger

class PccGatewayApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        // Marks where the process starts in logcat
        Logger.i(TAG, "onCreate")
    }

    private companion object {
        const val TAG = "PccGatewayApplication"
    }
}
