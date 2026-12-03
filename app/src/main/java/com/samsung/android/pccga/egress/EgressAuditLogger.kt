package com.samsung.android.pccga.egress

import android.app.privatecompute.PccSandboxManager
import android.content.Context
import android.os.PersistableBundle
import com.samsung.android.pccga.baseutil.logger.Logger

/**
 * Single point where egress crossings are recorded.
 *
 * Entries go to the platform Private Compute Core audit log. The platform drops them while
 * audit mode is off, so this is an observability surface rather than a permanent record.
 *
 * The request payload is recorded because it is the value that leaves Private Compute Core.
 * Responses are recorded by row count only, to keep entries within the audit log size budget.
 */
internal class EgressAuditLogger(context: Context) {

    private val sandboxManager: PccSandboxManager? =
        context.getSystemService(PccSandboxManager::class.java)

    init {
        if (sandboxManager == null) {
            Logger.w(TAG, "PccSandboxManager unavailable, egress crossings will not be audited")
        }
    }

    fun logRequest(useCase: Int, callerPackage: String, requestJson: String?, apiVersion: Int) {
        write(base(EVENT_REQUEST, useCase, callerPackage).apply {
            putString(KEY_REQUEST_JSON, requestJson)
            putInt(KEY_API_VERSION, apiVersion)
        })
    }

    fun logResult(useCase: Int, callerPackage: String, rowCount: Int, durationMs: Long) {
        write(base(EVENT_RESULT, useCase, callerPackage).apply {
            putInt(KEY_ROW_COUNT, rowCount)
            putLong(KEY_DURATION_MS, durationMs)
        })
    }

    fun logError(useCase: Int, callerPackage: String, errorCode: Int, detail: String) {
        write(base(EVENT_ERROR, useCase, callerPackage).apply {
            putInt(KEY_ERROR_CODE, errorCode)
            putString(KEY_DETAIL, detail)
        })
    }

    private fun write(data: PersistableBundle) {
        runCatching {
            sandboxManager?.writeToAuditLog(data)
        }.onFailure {
            Logger.w(TAG, "Audit log write failed, ${it.javaClass.simpleName}")
        }
    }

    companion object {
        private const val TAG = "EgressAudit"

        /** Platform key. The platform does not store an entry without it. */
        private const val KEY_URL = "url"

        private const val KEY_EVENT = "spg_event"
        private const val KEY_USE_CASE = "spg_use_case"
        private const val KEY_CALLER = "spg_caller"
        private const val KEY_FEATURE_NAME = "spg_feature_name"
        private const val KEY_REQUEST_JSON = "spg_request_json"
        private const val KEY_API_VERSION = "spg_api_version"
        private const val KEY_ROW_COUNT = "spg_row_count"
        private const val KEY_DURATION_MS = "spg_duration_ms"
        private const val KEY_ERROR_CODE = "spg_error_code"
        private const val KEY_DETAIL = "spg_detail"

        private const val EVENT_REQUEST = "egress_request"
        private const val EVENT_RESULT = "egress_result"
        private const val EVENT_ERROR = "egress_error"

        private fun base(event: String, useCase: Int, callerPackage: String) =
            PersistableBundle().apply {
                EgressRoutes.urlFor(useCase)?.let { putString(KEY_URL, it) }
                putString(KEY_EVENT, event)
                putInt(KEY_USE_CASE, useCase)
                putString(KEY_FEATURE_NAME, EgressRoutes.nameFor(useCase))
                putString(KEY_CALLER, callerPackage)
            }
    }
}
