package com.samsung.android.pccga.egress

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/**
 * Builds the autofill profile request that leaves Private Compute Core.
 *
 * The outgoing payload is rebuilt here rather than forwarded, so it carries only `keys`, kept to
 * the profile keys in [ALLOWED_KEYS]. `foreground_package_name` is still accepted from older
 * callers but never forwarded: the foreground app does not leave Private Compute Core.
 */
internal object AutofillProfileRequestFilter {

    private const val KEY_FOREGROUND_PACKAGE_NAME = "foreground_package_name"
    private const val KEY_KEYS = "keys"

    private val ALLOWED_FIELDS = setOf(KEY_FOREGROUND_PACKAGE_NAME, KEY_KEYS)

    /** Mirrors the supported FieldInputType values of SmartSuggestions. */
    private val ALLOWED_KEYS = setOf(
        "NAME",
        "LAST_NAME",
        "MIDDLE_NAME",
        "FIRST_NAME",
        "PASSPORT_NAME",
        "PASSPORT_LAST_NAME",
        "PASSPORT_MIDDLE_NAME",
        "PASSPORT_FIRST_NAME",
        "EMAIL",
        "EMAIL_ID",
        "EMAIL_DOMAIN",
        "PHONE_NUMBER",
        "PHONE_NUMBER_FIRST",
        "PHONE_NUMBER_8_DIGIT",
        "PHONE_NUMBER_SECOND",
        "PHONE_NUMBER_THIRD",
        "SOCIAL_SECURITY_NUMBER_FRONT",
        "BIRTH_DAY_YYYY_MM_DD",
        "BIRTH_DAY_YYYY",
        "BIRTH_DAY_YY",
        "BIRTH_DAY_MM",
        "BIRTH_DAY_DD",
        "BIRTH_DAY_MM_DD_YYYY",
        "BIRTH_DAY_DD_MM_YYYY",
        "PASSPORT_ID",
        "PHONE_COUNTRY_NUMBER",
    )

    fun filter(requestJson: String?): String? {
        val request = try {
            JSONObject(requestJson ?: return null)
        } catch (e: JSONException) {
            return null
        }

        val fields = request.keys().asSequence().toSet()
        if (!ALLOWED_FIELDS.containsAll(fields)) {
            return null
        }

        val requestedKeys = request.optJSONArray(KEY_KEYS) ?: return null
        val allowedKeys = (0 until requestedKeys.length())
            .map { requestedKeys.optString(it) }
            .filter { it in ALLOWED_KEYS }
            .distinct()
        if (allowedKeys.isEmpty()) {
            return null
        }

        return JSONObject()
            .put(KEY_KEYS, JSONArray(allowedKeys))
            .toString()
    }
}
