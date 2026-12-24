package com.example.util

import java.net.URLDecoder
import java.nio.charset.StandardCharsets

data class ParsedUpiQr(
    val upiId: String,
    val payeeName: String,
    val amount: String = "",
    val note: String = "",
    val isGenericName: Boolean = false
)

/**
 * Pure Kotlin parser for Indian UPI QR payloads (GPay, PhonePe, Paytm, BharatQR, bare VPA).
 * Strips boilerplate merchant labels/notes so user-learned names can take priority.
 */
object UpiQrParser {

    private val BARE_UPI_REGEX = Regex("^[a-zA-Z0-9._\\-]{2,}@[a-zA-Z0-9]{2,}$")

    private val GENERIC_NAMES = setOf(
        "paytm",
        "paytm merchant",
        "paytm user",
        "phonepe",
        "phonepe merchant",
        "google pay",
        "gpay",
        "bharatpe",
        "bharatpe merchant",
        "amazon pay",
        "upi",
        "merchant",
        "payee",
        "verified",
        "verified merchant"
    )

    private val GENERIC_NOTES = setOf(
        "verified paytm account",
        "verified phonepe account",
        "verified merchant",
        "paytm",
        "payment",
        "upi payment"
    )

    fun isGenericPayeeName(name: String?): Boolean {
        val clean = name?.trim()?.replace(Regex("\\s+"), " ")?.lowercase().orEmpty()
        return clean.isEmpty() || clean in GENERIC_NAMES || clean == "expense" || clean == "merchant"
    }

    fun isGenericNote(note: String?): Boolean {
        val clean = note?.trim()?.replace(Regex("\\s+"), " ")?.lowercase().orEmpty()
        return clean.isEmpty() || clean in GENERIC_NOTES
    }

    fun parse(rawPayload: String?): ParsedUpiQr? {
        val raw = rawPayload?.trim().orEmpty()
        if (raw.isEmpty()) return null

        // 1. Standard UPI URI: upi://pay?pa=...&pn=...&am=...&tn=...
        if (raw.startsWith("upi://", ignoreCase = true)) {
            val queryStart = raw.indexOf('?')
            if (queryStart < 0 || queryStart == raw.lastIndex) return null
            val query = raw.substring(queryStart + 1)
            val params = LinkedHashMap<String, String>()
            for (pair in query.split('&')) {
                val eq = pair.indexOf('=')
                if (eq <= 0) continue
                val key = pair.substring(0, eq).trim().lowercase()
                val value = decodeComponent(pair.substring(eq + 1).trim())
                if (value.isNotEmpty()) {
                    params[key] = value
                }
            }

            val pa = params["pa"]?.trim().orEmpty()
            if (pa.isEmpty() || !pa.contains("@")) return null

            val rawPn = params["pn"]?.trim()?.replace(Regex("\\s+"), " ").orEmpty()
            val genericPn = isGenericPayeeName(rawPn)
            val pn = if (genericPn) {
                if (rawPn.isNotBlank()) rawPn else deriveDisplayName(pa)
            } else {
                rawPn
            }

            val cleanAmount = normalizeAmount(params["am"]?.trim().orEmpty())

            val rawNote = params["tn"]?.trim()?.replace(Regex("\\s+"), " ").orEmpty()
            val cleanNote = if (isGenericNote(rawNote)) "" else rawNote

            return ParsedUpiQr(
                upiId = pa,
                payeeName = pn,
                amount = cleanAmount,
                note = cleanNote,
                isGenericName = genericPn
            )
        }

        // 2. Bare UPI ID / VPA encoded directly in a QR
        if (BARE_UPI_REGEX.matches(raw)) {
            val derived = deriveDisplayName(raw)
            return ParsedUpiQr(
                upiId = raw,
                payeeName = derived,
                isGenericName = isGenericPayeeName(derived)
            )
        }

        return null
    }

    private fun decodeComponent(value: String): String {
        return try {
            URLDecoder.decode(value, StandardCharsets.UTF_8.name())
        } catch (_: Exception) {
            value
        }
    }

    private fun normalizeAmount(raw: String): String {
        if (raw.isBlank()) return ""
        val value = raw.toDoubleOrNull() ?: return ""
        if (value <= 0.0) return ""
        return if (value % 1.0 == 0.0) {
            value.toLong().toString()
        } else {
            String.format(java.util.Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
        }
    }

    fun deriveDisplayName(upiId: String): String {
        val handle = upiId.substringBefore('@')
        return if (handle.startsWith("paytmqr", ignoreCase = true)) {
            "Paytm Merchant"
        } else {
            handle
                .replace(Regex("[._\\-]+"), " ")
                .trim()
                .split(Regex("\\s+"))
                .filter { it.isNotEmpty() }
                .joinToString(" ") { part ->
                    part.replaceFirstChar { it.uppercase() }
                }
                .ifBlank { "Payee" }
        }
    }
}
