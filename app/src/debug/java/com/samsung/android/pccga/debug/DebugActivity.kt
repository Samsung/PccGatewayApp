package com.samsung.android.pccga.debug

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Toast
import com.samsung.android.pccga.BuildConfig
import com.samsung.android.pccga.R
import com.samsung.android.pccga.baseutil.logger.Logger

/**
 * Launcher entry that exists only so the gateway can be seen on the device.
 *
 * The gateway is services only, so a release build has no launcher icon and nothing tells you
 * whether it is installed. This screen is that indicator: the action bar shows the app name and
 * the version of the build that is actually installed.
 *
 * The one button opens the platform audit log dashboard, which is where the entries this
 * gateway writes show up. The view is built in code because there is nothing here worth a
 * layout resource.
 *
 * It is in the debug source set, so it never reaches a release build.
 */
class DebugActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        actionBar?.apply {
            title = getString(R.string.app_name)
            subtitle = BuildConfig.VERSION_NAME
        }
        setContentView(buildContentView())
    }

    private fun buildContentView(): LinearLayout {
        val button = Button(this).apply {
            text = getString(R.string.debug_open_audit_log_dashboard)
            setOnClickListener { openAuditLogDashboard() }
        }
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            addView(
                button,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            )
        }
    }

    /**
     * The dashboard is optional platform surface: a build without it resolves nothing, and one
     * that guards it rejects the start. Neither is worth crashing a debug-only screen over, so
     * both end in a toast that says which one happened.
     */
    private fun openAuditLogDashboard() {
        try {
            startActivity(Intent(ACTION_AUDIT_LOG_DASHBOARD))
        } catch (e: ActivityNotFoundException) {
            Logger.w(TAG, "No activity handles $ACTION_AUDIT_LOG_DASHBOARD", e)
            toast(R.string.debug_audit_log_dashboard_unavailable)
        } catch (e: SecurityException) {
            Logger.w(TAG, "Not allowed to start $ACTION_AUDIT_LOG_DASHBOARD", e)
            toast(R.string.debug_audit_log_dashboard_not_allowed)
        }
    }

    private fun toast(messageRes: Int) {
        Toast.makeText(this, messageRes, Toast.LENGTH_SHORT).show()
    }

    private companion object {
        private const val TAG = "DebugActivity"

        /**
         * Settings.ACTION_PRIVATE_COMPUTE_CORE_AUDIT_LOG_DASHBOARD, spelled out because the
         * constant is not in the compile SDK this module builds against.
         */
        private const val ACTION_AUDIT_LOG_DASHBOARD =
            "android.settings.PRIVATE_COMPUTE_CORE_AUDIT_LOG_DASHBOARD"
    }
}
