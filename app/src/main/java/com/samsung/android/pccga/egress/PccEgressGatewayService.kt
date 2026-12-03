package com.samsung.android.pccga.egress

import android.app.Service
import android.content.Intent
import android.os.Binder
import android.os.IBinder
import android.os.Process
import android.os.RemoteException
import android.os.SystemClock
import com.samsung.android.pccga.baseutil.logger.Logger
import java.nio.charset.StandardCharsets
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Single entry point for data egress out of Private Compute Core.
 *
 * Requests arrive from a Private Compute Core component, are forwarded verbatim to the
 * non-PCC endpoint that corresponds to the use case, and the response is returned on the
 * caller supplied callback. Every crossing is recorded through [EgressAuditLogger].
 *
 * The four boundary crossings are also traced to logcat through [Logger]: the request entering
 * the gateway, the call leaving for the non-PCC endpoint, the upstream response arriving back,
 * and the result returning to the caller. Those lines carry metadata only, never the payload,
 * because logcat sits outside the Private Compute Core boundary.
 */
class PccEgressGatewayService : Service() {

    private lateinit var executor: ScheduledExecutorService

    /**
     * Carries the forwarding, which blocks until the endpoint answers. It grows on demand so
     * that an endpoint outliving its deadline holds up nothing but its own request, and it is
     * separate from [executor] because a scheduled pool is fixed size by construction.
     */
    private lateinit var forwardExecutor: ExecutorService
    private lateinit var auditLogger: EgressAuditLogger

    override fun onCreate() {
        super.onCreate()
        executor = Executors.newScheduledThreadPool(2)
        forwardExecutor = Executors.newCachedThreadPool()
        auditLogger = EgressAuditLogger(this)
    }

    override fun onDestroy() {
        executor.shutdownNow()
        forwardExecutor.shutdownNow()
        super.onDestroy()
    }

    override fun onBind(intent: Intent): IBinder {
        Logger.d(TAG, "onBind action=${intent.action}")
        return binder
    }

    private val binder: IPccEgressService.Stub = object : IPccEgressService.Stub() {
        /**
         * The nullable parameter types are part of the wire contract, not a style choice. The
         * AIDL compiler emits no nullability annotations, so declaring a parameter non-null adds
         * a Kotlin intrinsic check that throws on a value the transport permits. The generated
         * onTransact does not catch, and this method is oneway, so such a throw is logged and
         * dropped: the caller would never receive onError and would wait out its own deadline.
         */
        override fun requestEgress(
            useCase: Int,
            requestJson: String?,
            apiVersion: Int,
            callback: IPccEgressCallback?
        ) {
            val callingUid = Binder.getCallingUid()
            val useCaseName = EgressRoutes.nameFor(useCase)
            val requestBytes = requestJson?.toByteArray(StandardCharsets.UTF_8)?.size ?: 0
            Logger.i(
                TAG,
                "PCC -> GW requestEgress useCase=$useCaseName uid=$callingUid" +
                    " apiVersion=$apiVersion bytes=$requestBytes"
            )

            if (callback == null) {
                Logger.e(TAG, "requestEgress without a callback, useCase=$useCaseName")
                return
            }

            val callerPackage = resolveAllowedCallerOrNull(callingUid)
            if (callerPackage == null) {
                Logger.w(TAG, "Rejected egress from uid $callingUid")
                auditLogger.logError(
                    useCase, "uid:$callingUid",
                    IPccEgressCallback.ERROR_CALLER_NOT_ALLOWED, "caller not allowed"
                )
                notifyError(
                    callback, IPccEgressCallback.ERROR_CALLER_NOT_ALLOWED,
                    "Caller is not allowed to use the egress gateway"
                )
                return
            }

            val route = EgressRoutes.routeFor(useCase)
            if (route == null) {
                auditLogger.logError(
                    useCase, callerPackage,
                    IPccEgressCallback.ERROR_UNSUPPORTED_USE_CASE, "unsupported use case"
                )
                notifyError(
                    callback, IPccEgressCallback.ERROR_UNSUPPORTED_USE_CASE,
                    "Unsupported use case $useCase"
                )
                return
            }

            val maxRequestBytes = route.maxRequestBytes ?: MAX_REQUEST_SIZE_BYTES
            if (requestBytes > maxRequestBytes) {
                Logger.w(TAG, "Rejected oversized egress request, bytes=$requestBytes")
                auditLogger.logError(
                    useCase, callerPackage,
                    IPccEgressCallback.ERROR_REQUEST_TOO_LARGE,
                    "request payload is $requestBytes bytes"
                )
                notifyError(
                    callback, IPccEgressCallback.ERROR_REQUEST_TOO_LARGE,
                    "Request payload exceeds $maxRequestBytes bytes"
                )
                return
            }

            val filter = route.filter
            val forwardJson = if (filter == null) {
                requestJson
            } else {
                filter(requestJson)
            }
            if (filter != null && forwardJson == null) {
                Logger.w(TAG, "Nothing allowed in egress request, useCase=$useCaseName")
                auditLogger.logResult(useCase, callerPackage, 0, 0L)
                Logger.i(TAG, "GW -> PCC onResult useCase=$useCaseName rows=0")
                runCatching { callback.onResult(emptyList()) }
                    .onFailure { Logger.w(TAG, "Failed to deliver result to the caller", it) }
                return
            }

            auditLogger.logRequest(useCase, callerPackage, forwardJson, apiVersion)
            forwardExecutor.execute {
                forward(useCase, route, callerPackage, forwardJson, apiVersion, callback)
            }
        }

    }

    /**
     * Forwards one request and answers the caller exactly once.
     *
     * The upstream call and the deadline watchdog race. Whichever finishes first answers, the
     * loser is dropped. That is what puts the endpoint under the deadline: a call cannot be
     * cancelled, so the gateway stops waiting on it instead.
     */
    private fun forward(
        useCase: Int,
        route: EgressRoutes.Route,
        callerPackage: String,
        requestJson: String?,
        apiVersion: Int,
        callback: IPccEgressCallback
    ) {
        val startedAt = SystemClock.elapsedRealtime()
        val responded = AtomicBoolean(false)
        fun firstToRespond() = responded.compareAndSet(false, true)

        val watchdog = executor.schedule(
            Runnable {
                if (firstToRespond()) {
                    reportFailure(
                        useCase, callerPackage, callback,
                        IPccEgressCallback.ERROR_UPSTREAM_TIMEOUT,
                        "Upstream did not answer within $UPSTREAM_TIMEOUT_MS ms"
                    )
                }
            },
            UPSTREAM_TIMEOUT_MS, TimeUnit.MILLISECONDS
        )
        runCatching {
            Logger.i(
                TAG,
                "GW -> nonPCC useCase=${route.name} endpoint=${route.endpoint}" +
                    " method=${route.method}"
            )
            val rows = ProviderEgress.call(
                this, route.endpoint, route.method, requestJson, apiVersion
            )
            val durationMs = SystemClock.elapsedRealtime() - startedAt
            Logger.i(
                TAG,
                "nonPCC -> GW useCase=${route.name} rows=${rows.size} took=${durationMs}ms"
            )

            if (!firstToRespond()) {
                Logger.i(TAG, "Answered at the deadline already, dropping useCase=${route.name}")
                return@runCatching
            }
            auditLogger.logResult(useCase, callerPackage, rows.size, durationMs)
            Logger.i(TAG, "GW -> PCC onResult useCase=${route.name} rows=${rows.size}")
            callback.onResult(rows)
        }.onFailure { error ->
            when (error) {
                is RemoteException -> Logger.w(
                    TAG, "Caller died before the response could be delivered", error
                )

                else -> if (firstToRespond()) {
                    reportFailure(
                        useCase, callerPackage, callback,
                        IPccEgressCallback.ERROR_UPSTREAM_FAILURE, "Upstream call failed", error
                    )
                }
            }
        }
        watchdog.cancel(false)
    }

    private fun reportFailure(
        useCase: Int,
        callerPackage: String,
        callback: IPccEgressCallback,
        errorCode: Int,
        message: String,
        cause: Throwable? = null
    ) {
        if (cause == null) Logger.w(TAG, message) else Logger.w(TAG, message, cause)
        auditLogger.logError(useCase, callerPackage, errorCode, message)
        notifyError(callback, errorCode, message)
    }

    /**
     * Returns the allowlisted package behind the calling uid, or null when the caller may not use
     * the gateway. Only Private Compute Core uids are accepted. PackageManager resolves a
     * Private Compute Core uid to its owning package, so no uid mapping is needed here.
     */
    private fun resolveAllowedCallerOrNull(callingUid: Int): String? {
        if (!Process.isPrivateComputeCoreUid(callingUid)) {
            return null
        }
        val packages = packageManager.getPackagesForUid(callingUid) ?: return null
        return packages.firstOrNull { it in ALLOWED_CALLER_PACKAGES }
    }

    companion object {
        private const val TAG = "Egress"

        /**
         * Deadline applied to the upstream call. Matches the deadline the callers already apply to
         * this lookup, so moving the call behind the gateway does not change the time budget.
         */
        private const val UPSTREAM_TIMEOUT_MS = 8_000L

        /**
         * Upper bound on the payload that may leave Private Compute Core in one request. The
         * gateway does not parse the payload, so this is the one guard that separates an intent
         * formed query from a bulk dump of ambient data. The value matches the limit the platform
         * applies to its own assistant egress path.
         */
        private const val MAX_REQUEST_SIZE_BYTES = 10 * 1024

        /**
         * Callers permitted to use the gateway. The manifest permission already restricts binding
         * to platform signed applications and the caller must be a Private Compute Core uid; this
         * narrows it further to the components that egress today.
         */
        private val ALLOWED_CALLER_PACKAGES = setOf("com.samsung.android.smartsuggestions")

        private fun notifyError(callback: IPccEgressCallback, errorCode: Int, message: String) {
            Logger.i(TAG, "GW -> PCC onError code=$errorCode message=$message")
            runCatching { callback.onError(errorCode, message) }
                .onFailure { Logger.w(TAG, "Failed to deliver error to the caller", it) }
        }
    }
}
