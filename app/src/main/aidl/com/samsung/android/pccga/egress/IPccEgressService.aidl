package com.samsung.android.pccga.egress;

import com.samsung.android.pccga.egress.IPccEgressCallback;

/**
 * Egress gateway for components running inside Private Compute Core.
 *
 * <p>A Private Compute Core process cannot reach non-PCC providers directly, because the
 * permissions guarding them are not flagged {@code allowedInPrivateComputeCore}. This service
 * is the mediated path: it forwards the request to the non-PCC endpoint that corresponds to
 * the use case, returns the response, and records the crossing in the platform audit log.
 *
 * <p>The gateway does not parse the payload. {@code requestJson} and the returned rows are
 * forwarded verbatim, so the contract between the caller and the upstream endpoint can evolve
 * without changing this interface.
 *
 * <p>Bind with the action {@code com.samsung.android.pccga.intent.action.BIND_PCC_EGRESS_SERVICE}.
 * Callers must hold
 * {@code com.samsung.android.pccga.permission.BIND_PCC_EGRESS_SERVICE}.
 *
 * <p>This is not a stable AIDL interface. The declaration order of the methods is the
 * transaction code, so new methods are only ever appended at the end.
 */
oneway interface IPccEgressService {
    /**
     * Autofill profile lookup: the personal data (name, phone, address, ...) the non-PCC PDE
     * holds for the user, filtered to the keys the caller asks for.
     *
     * <p>The response is a single row holding the values keyed by the requested profile key.
     */
    const int USE_CASE_AUTOFILL_PROFILE = 6;

    /**
     * Sends one request out of Private Compute Core and returns the response.
     *
     * @param requestJson the request payload, forwarded verbatim
     * @param apiVersion  the payload format version agreed with the upstream endpoint
     * @param callback    receives the response or the failure. Must not be null.
     */
    void requestEgress(int useCase, String requestJson, int apiVersion,
            IPccEgressCallback callback);
}
