package com.samsung.android.pccga.egress;

/**
 * Result channel for {@link IPccEgressService#requestEgress}.
 *
 * <p>Exactly one of {@code onResult} or {@code onError} is invoked per request.
 */
oneway interface IPccEgressCallback {
    /** The request failed for a reason the gateway could not classify. */
    const int ERROR_UNKNOWN = 0;
    /** The caller is not permitted to use the egress gateway. */
    const int ERROR_CALLER_NOT_ALLOWED = 1;
    /** The requested use case is not routed by this gateway. */
    const int ERROR_UNSUPPORTED_USE_CASE = 2;
    /** The upstream non-PCC endpoint failed. */
    const int ERROR_UPSTREAM_FAILURE = 3;
    /** The upstream non-PCC endpoint did not answer within the gateway deadline. */
    const int ERROR_UPSTREAM_TIMEOUT = 4;
    /** The request payload is larger than the gateway allows to leave PCC. */
    const int ERROR_REQUEST_TOO_LARGE = 5;

    /**
     * Delivers the upstream response.
     *
     * @param responseJson one entry per upstream result row, forwarded verbatim. Never null,
     *                     may be empty.
     */
    void onResult(in List<String> responseJson);

    /**
     * Delivers a failure.
     *
     * @param errorCode one of the {@code ERROR_} constants declared on this interface
     * @param message   diagnostic text. Contains no request or response payload.
     */
    void onError(int errorCode, String message);
}
