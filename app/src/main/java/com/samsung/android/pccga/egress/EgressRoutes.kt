package com.samsung.android.pccga.egress

import android.net.Uri

/**
 * Maps an egress use case to the non-PCC endpoint that serves it.
 *
 * This is the only place that knows where a use case goes. Adding a use case is a constant in
 * [IPccEgressService] and an entry here; nothing else in the gateway changes, because the
 * payload is forwarded verbatim.
 *
 * Every entry widens what may leave Private Compute Core, so changes here are part of the
 * compliance review surface.
 */
internal object EgressRoutes {

    /**
     * One non-PCC endpoint.
     *
     * @param name     short label for the use case, used in the boundary trace
     * @param endpoint the provider uri the request is forwarded to, path included
     * @param method   the ContentProvider.call method. Never a uri path; a path belongs in
     *                 [endpoint].
     * @param filter   rebuilds the request to forward, returning null to reject it. A route
     *                 without one forwards the request verbatim.
     * @param maxRequestBytes upper bound on the request size for this route. A route without one
     *                        uses the gateway default.
     */
    data class Route(
        val name: String,
        val endpoint: Uri,
        val method: String,
        val filter: ((String?) -> String?)? = null,
        val maxRequestBytes: Int? = null
    )

    private const val RECALL_AUTHORITY = "com.samsung.android.smartsuggestions.recall.provider"

    private val ROUTES: Map<Int, Route> = mapOf(
        IPccEgressService.USE_CASE_AUTOFILL_PROFILE to Route(
            "AUTOFILL_PROFILE", Uri.parse("content://$RECALL_AUTHORITY"), "get_autofill_profile",
            AutofillProfileRequestFilter::filter, maxRequestBytes = 1024
        )
    )

    /** Returns the route for the use case, or null when the gateway does not route it. */
    fun routeFor(useCase: Int): Route? = ROUTES[useCase]

    /** Returns the label the boundary trace uses for the use case. */
    fun nameFor(useCase: Int): String = ROUTES[useCase]?.name ?: "UNROUTED($useCase)"

    /** Returns the destination the audit log records for the use case, or null when unrouted. */
    fun urlFor(useCase: Int): String? = ROUTES[useCase]?.let { "${it.endpoint}/${it.method}" }
}
