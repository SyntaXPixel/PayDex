package com.example.util

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import androidx.core.content.ContextCompat

data class DeviceContactMatch(
    val name: String,
    val phone: String = ""
)

/**
 * Lightweight native ContactsContract helper (requires READ_CONTACTS).
 * Matches phone-based UPI IDs (e.g. 9876543210@ybl) and reads picked phonebook contacts.
 */
object ContactsHelper {

    private val PHONE_HANDLE_REGEX = Regex("^(\\+?91)?([6-9]\\d{9})$")

    fun hasPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED

    /**
     * If [upiId] embeds a 10-digit Indian mobile number (like 9876543210@paytm / @ybl / @okaxis),
     * look up the saved display name in the device phonebook.
     */
    fun lookupNameByUpiId(context: Context, upiId: String): String? {
        if (!hasPermission(context)) return null
        val handleDigits = upiId.substringBefore('@').filter { it.isDigit() || it == '+' }
        val match = PHONE_HANDLE_REGEX.matchEntire(handleDigits) ?: return null
        val tenDigits = match.groupValues[2]

        val lookupNumbers = listOf("+91$tenDigits", tenDigits)
        for (number in lookupNumbers) {
            try {
                val uri = Uri.withAppendedPath(
                    ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                    Uri.encode(number)
                )
                context.contentResolver.query(
                    uri,
                    arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val name = cursor.getString(0)?.trim()
                        if (!name.isNullOrBlank()) return name
                    }
                }
            } catch (_: Exception) {}
        }
        return null
    }

    /**
     * Reads display name and phone number from a picked ContactsContract phone URI.
     */
    fun readPickedContact(context: Context, contactUri: Uri): DeviceContactMatch? {
        if (!hasPermission(context)) return null
        return try {
            context.contentResolver.query(
                contactUri,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER
                ),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val name = cursor.getString(0)?.trim().orEmpty()
                    val phone = cursor.getString(1)?.trim().orEmpty()
                    if (name.isNotBlank()) DeviceContactMatch(name = name, phone = phone) else null
                } else null
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Also checks if any contact note/email contains the exact UPI handle.
     */
    fun lookupNameByUpiNoteOrEmail(context: Context, upiId: String): String? {
        if (!hasPermission(context)) return null
        val target = upiId.trim()
        if (!target.contains("@")) return null
        return try {
            context.contentResolver.query(
                ContactsContract.Data.CONTENT_URI,
                arrayOf(ContactsContract.Data.DISPLAY_NAME),
                "${ContactsContract.Data.DATA1} = ? COLLATE NOCASE",
                arrayOf(target),
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    cursor.getString(0)?.trim()?.takeIf { it.isNotBlank() }
                } else null
            }
        } catch (_: Exception) {
            null
        }
    }
}
