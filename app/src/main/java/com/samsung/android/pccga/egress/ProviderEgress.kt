package com.samsung.android.pccga.egress

import android.content.Context
import android.net.Uri
import android.os.Bundle

/**
 * Passthrough to a non-PCC provider endpoint.
 *
 * The request payload and the returned rows are forwarded verbatim. This object knows the
 * transport shape shared by the routed endpoints (argument keys and response key) but not the
 * content of the payload. The endpoint itself comes from [EgressRoutes].
 */
internal object ProviderEgress {

    private const val KEY_REQUEST_JSON = "request_json"
    private const val KEY_API_VERSION = "api_version"

    private const val RESPONSE_JSON = "response_json"

    /**
     * The endpoint answers with one payload. It is returned as a single element list to match the
     * callback contract, and as an empty list when the endpoint answers with nothing.
     *
     * ContentResolver.call takes no CancellationSignal, so this blocks until the endpoint
     * answers. The gateway holds it to the deadline by giving up on the answer rather than by
     * cancelling the call.
     */
    fun call(
        context: Context,
        endpoint: Uri,
        method: String,
        requestJson: String?,
        apiVersion: Int
    ): List<String> {
        val response = context.contentResolver
            .call(endpoint, method, null, requestArgs(requestJson, apiVersion))
        val responseJson = response?.getString(RESPONSE_JSON) ?: return emptyList()
        return listOf(responseJson)
    }

    private fun requestArgs(requestJson: String?, apiVersion: Int) = Bundle().apply {
        putString(KEY_REQUEST_JSON, requestJson)
        putInt(KEY_API_VERSION, apiVersion)
    }
}
