package com.example.util

import java.net.URLDecoder
import java.nio.charset.StandardCharsets

data class ParsedUpiQr(
    val upiId: String,
    val payeeName: String,
    val amount: String = "",
    val note: String = ""
)

/**
 * Pure Kotlin parser for Indian UPI QR payloads (GPay, PhonePe, Paytm, BharatQR, bare VPA).
 * Works identically in production and JVM unit tests.
 */
object UpiQrParser {

    private val BARE_UPI_REGEX = Regex("^[a-zA-Z0-9._\\-]{2,}@[a-zA-Z0-9]{2,}$")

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

            val pn = params["pn"]?.trim()?.replace(Regex("\\s+"), " ").orEmpty()
                .ifBlank { deriveDisplayName(pa) }

            val rawAmount = params["am"]?.trim().orEmpty()
            val cleanAmount = normalizeAmount(rawAmount)

            val note = params["tn"]?.trim()?.replace(Regex("\\s+"), " ").orEmpty()

            return ParsedUpiQr(
                upiId = pa,
                payeeName = pn,
                amount = cleanAmount,
                note = note
            )
        }

        // 2. Bare UPI ID / VPA encoded directly in a QR
        if (BARE_UPI_REGEX.matches(raw)) {
            return ParsedUpiQr(
                upiId = raw,
                payeeName = deriveDisplayName(raw)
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
