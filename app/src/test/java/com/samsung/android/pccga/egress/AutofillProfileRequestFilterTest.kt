package com.samsung.android.pccga.egress

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AutofillProfileRequestFilterTest {

    @Test
    fun `keeps every key SmartSuggestions supports`() {
        val result = filter(request(INSTALLED_PACKAGE, SUPPORTED_KEYS))

        assertEquals(SUPPORTED_KEYS, keysOf(result))
    }

    @Test
    fun `largest valid request fits the request size limit`() {
        val longestPackageName = "a".repeat(255)

        val bytes = request(longestPackageName, SUPPORTED_KEYS).toByteArray(Charsets.UTF_8).size

        assertTrue("request is $bytes bytes", bytes <= 1024)
    }

    @Test
    fun `drops keys that are not allowed`() {
        val result = filter(
            request(INSTALLED_PACKAGE, listOf("NAME", "CARD_NUMBER_FIRST", "EMAIL", "ADDRESS_LINE_1"))
        )

        assertEquals(listOf("NAME", "EMAIL"), keysOf(result))
    }

    @Test
    fun `drops duplicate keys`() {
        val result = filter(request(INSTALLED_PACKAGE, listOf("NAME", "NAME", "EMAIL")))

        assertEquals(listOf("NAME", "EMAIL"), keysOf(result))
    }

    @Test
    fun `rejects request without an allowed key`() {
        assertNull(filter(request(INSTALLED_PACKAGE, listOf("CARD_NUMBER_FIRST", "UNKNOWN"))))
    }

    @Test
    fun `rejects request with empty keys`() {
        assertNull(filter(request(INSTALLED_PACKAGE, emptyList())))
    }

    @Test
    fun `rejects request without keys`() {
        assertNull(filter(JSONObject().put("foreground_package_name", INSTALLED_PACKAGE).toString()))
    }

    @Test
    fun `rejects null request`() {
        assertNull(filter(null))
    }

    @Test
    fun `rejects malformed request`() {
        assertNull(filter("not a json"))
    }

    @Test
    fun `accepts foreground package but forwards keys only`() {
        val result = filter(request(INSTALLED_PACKAGE, listOf("NAME")))

        assertEquals(listOf("keys"), JSONObject(result!!).keys().asSequence().toList())
    }

    @Test
    fun `forwards keys only for request without foreground package`() {
        val result = filter(JSONObject().put("keys", JSONArray(listOf("NAME"))).toString())

        assertEquals(listOf("keys"), JSONObject(result!!).keys().asSequence().toList())
    }

    @Test
    fun `rejects request with a field that is not allowed`() {
        val request = JSONObject(request(INSTALLED_PACKAGE, listOf("NAME")))
            .put("extra", "leak")
            .toString()

        assertNull(filter(request))
    }

    private fun filter(requestJson: String?): String? =
        AutofillProfileRequestFilter.filter(requestJson)

    private fun request(packageName: String, keys: List<String>): String =
        JSONObject()
            .put("foreground_package_name", packageName)
            .put("keys", JSONArray(keys))
            .toString()

    private fun keysOf(result: String?): List<String> {
        val keys = JSONObject(result!!).getJSONArray("keys")
        return (0 until keys.length()).map { keys.getString(it) }
    }

    private companion object {
        const val INSTALLED_PACKAGE = "com.dbs.kurly.m2"

        val SUPPORTED_KEYS = listOf(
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
    }
}
