package com.example.data.repository

import android.content.Context
import com.example.data.model.AppSettings
import com.example.data.model.ContactEntity
import com.example.data.model.GroupEntity
import com.example.data.model.SavedQrItem
import com.example.data.model.SplitShareEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.UserProfile
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale

data class LocalAccount(
    val id: String,
    val displayName: String,
    val identifier: String,
    val phone: String = "",
    val upiId: String = "",
    val defaultApp: String = "GPay",
    val defaultAppPackage: String? = null,
    val avatarUrl: String? = null,
    val pinSalt: String = "",
    val pinHash: String = "",
    val backupEnabled: Boolean = true,
    val lastBackedUpAt: Long = 0L,
    val hasUnsyncedChanges: Boolean = false,
    val lastBackupStatus: String = "Offline only",
    val transactionCount: Int = 0,
    val contactCount: Int = 0,
    val appVersion: String = "",
    val lastSavedAt: Long = System.currentTimeMillis()
) {
    val hasPin: Boolean get() = pinHash.isNotBlank()
    val entryCount: Int get() = transactionCount
}

data class AccountSnapshot(
    val profile: UserProfile,
    val settings: AppSettings,
    val customApps: List<String>,
    val transactions: List<TransactionEntity>,
    val splitShares: List<SplitShareEntity>,
    val contacts: List<ContactEntity>,
    val groups: List<GroupEntity>,
    val savedQrs: List<SavedQrItem> = emptyList(),
    val appVersion: String = "",
    val savedAt: Long = System.currentTimeMillis()
)

sealed class AccountAuthResult {
    data class Success(val account: LocalAccount, val snapshot: AccountSnapshot?) : AccountAuthResult()
    data class Error(val message: String) : AccountAuthResult()
}

/**
 * Offline multi-account registry + full local JSON snapshot storage.
 * All data stays 100% on device inside SharedPreferences + filesDir/accounts/.
 */
class LocalAccountManager(private val context: Context?) {

    private val prefs by lazy {
        context?.getSharedPreferences("paydex_accounts", Context.MODE_PRIVATE)
    }

    private fun accountsDir(): File? {
        val base = context?.filesDir ?: return null
        return File(base, "accounts").apply { if (!exists()) mkdirs() }
    }

    private fun snapshotFile(accountId: String): File? {
        val dir = accountsDir() ?: return null
        val safe = accountId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        return File(dir, "$safe.json")
    }

    fun getActiveAccountId(): String = prefs?.getString("active_account_id", "") ?: ""

    fun setActiveAccountId(accountId: String) {
        prefs?.edit()?.putString("active_account_id", accountId)?.apply()
    }

    fun clearActiveSession() {
        prefs?.edit()?.remove("active_account_id")?.apply()
    }

    fun listAccounts(): List<LocalAccount> {
        val raw = prefs?.getString("accounts_registry_json", "[]") ?: "[]"
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { idx ->
                val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
                LocalAccount(
                    id = obj.optString("id"),
                    displayName = obj.optString("displayName"),
                    identifier = obj.optString("identifier"),
                    phone = obj.optString("phone"),
                    upiId = obj.optString("upiId"),
                    defaultApp = obj.optString("defaultApp", "GPay").ifBlank { "GPay" },
                    defaultAppPackage = obj.optString("defaultAppPackage").takeIf { it.isNotBlank() },
                    avatarUrl = obj.optString("avatarUrl").takeIf { it.isNotBlank() },
                    pinSalt = obj.optString("pinSalt"),
                    pinHash = obj.optString("pinHash"),
                    backupEnabled = obj.optBoolean("backupEnabled", true),
                    lastBackedUpAt = obj.optLong("lastBackedUpAt", 0L),
                    hasUnsyncedChanges = obj.optBoolean("hasUnsyncedChanges", false),
                    lastBackupStatus = obj.optString("lastBackupStatus", "Offline only").ifBlank { "Offline only" },
                    transactionCount = obj.optInt("transactionCount", 0),
                    contactCount = obj.optInt("contactCount", 0),
                    appVersion = obj.optString("appVersion"),
                    lastSavedAt = obj.optLong("lastSavedAt", 0L)
                ).takeIf { it.id.isNotBlank() && (it.identifier.isNotBlank() || it.displayName.isNotBlank()) }
            }.sortedByDescending { it.lastSavedAt }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun getActiveAccount(): LocalAccount? {
        val id = getActiveAccountId()
        if (id.isBlank()) return null
        return listAccounts().find { it.id == id }
    }

    fun findAccountByIdentifier(identifier: String): LocalAccount? {
        val norm = normalizeIdentifier(identifier)
        if (norm.isBlank()) return null
        return listAccounts().find { normalizeIdentifier(it.identifier) == norm }
    }

    fun createProfileBook(
        displayName: String,
        phone: String = "",
        upiId: String = "",
        defaultApp: String = "GPay",
        defaultAppPackage: String? = null,
        appVersion: String = "",
        preferredId: String? = null
    ): LocalAccount {
        val cleanName = displayName.trim().ifBlank { "Personal" }
        val cleanPhone = phone.trim()
        val now = System.currentTimeMillis()
        val accountId = preferredId?.takeIf { it.isNotBlank() }
            ?: "book_${now}_${cleanName.lowercase(Locale.US).replace(Regex("[^a-z0-9]"), "").take(8).ifBlank { "p" }}"
        val identifier = cleanPhone.ifBlank { accountId }
        val account = LocalAccount(
            id = accountId,
            displayName = cleanName,
            identifier = identifier,
            phone = cleanPhone,
            upiId = upiId.trim(),
            defaultApp = defaultApp.ifBlank { "GPay" },
            defaultAppPackage = defaultAppPackage?.takeIf { it.isNotBlank() },
            backupEnabled = true,
            lastBackedUpAt = 0L,
            hasUnsyncedChanges = false,
            lastBackupStatus = "Offline only",
            transactionCount = 0,
            contactCount = 0,
            appVersion = appVersion,
            lastSavedAt = now
        )
        saveAccounts(listAccounts().filterNot { it.id == account.id } + account)
        setActiveAccountId(account.id)
        return account
    }

    fun updateProfileBook(account: LocalAccount) {
        upsertAccount(account)
    }

    fun setProfileBackupEnabled(profileId: String, enabled: Boolean) {
        val existing = listAccounts().find { it.id == profileId } ?: return
        upsertAccount(
            existing.copy(
                backupEnabled = enabled,
                lastBackupStatus = when {
                    !enabled -> "Backup off"
                    existing.lastBackedUpAt > 0L && !existing.hasUnsyncedChanges -> "Backed up"
                    existing.hasUnsyncedChanges -> "Changes not backed up"
                    else -> "Not backed up"
                }
            )
        )
    }

    fun clearProfileBackupMeta(profileId: String) {
        val existing = listAccounts().find { it.id == profileId } ?: return
        upsertAccount(
            existing.copy(
                backupEnabled = false,
                lastBackedUpAt = 0L,
                hasUnsyncedChanges = false,
                lastBackupStatus = "Offline only"
            )
        )
    }

    fun markProfileDirty(profileId: String) {
        val existing = listAccounts().find { it.id == profileId } ?: return
        upsertAccount(
            existing.copy(
                hasUnsyncedChanges = true,
                lastBackupStatus = if (existing.backupEnabled) "Changes not backed up" else "Offline only"
            )
        )
    }

    fun markProfileBackedUp(profileId: String, syncedAt: Long, appVersion: String) {
        val existing = listAccounts().find { it.id == profileId } ?: return
        upsertAccount(
            existing.copy(
                lastBackedUpAt = syncedAt,
                hasUnsyncedChanges = false,
                lastBackupStatus = "Backed up",
                appVersion = appVersion.ifBlank { existing.appVersion }
            )
        )
    }

    fun markProfileBackupFailed(profileId: String) {
        val existing = listAccounts().find { it.id == profileId } ?: return
        upsertAccount(
            existing.copy(
                hasUnsyncedChanges = true,
                lastBackupStatus = "Backup failed"
            )
        )
    }

    fun createAccount(
        displayName: String,
        identifier: String,
        upiId: String,
        defaultApp: String,
        pin: String = "",
        defaultAppPackage: String? = null
    ): AccountAuthResult {
        val cleanName = displayName.trim()
        val cleanId = identifier.trim()
        val cleanPin = pin.trim()

        if (cleanName.isBlank()) return AccountAuthResult.Error("Enter your name")
        if (cleanId.isBlank()) return AccountAuthResult.Error("Enter phone, email, or username")
        if (cleanPin.isNotEmpty() && cleanPin.length < 4) return AccountAuthResult.Error("PIN must be at least 4 digits")

        val existing = findAccountByIdentifier(cleanId)
        if (existing != null) {
            return AccountAuthResult.Error("Account already exists — switch to Sign in")
        }

        val salt = if (cleanPin.isNotEmpty()) generateSalt() else ""
        val hash = if (cleanPin.isNotEmpty()) hashPin(cleanPin, salt) else ""
        val accountId = "acc_${normalizeIdentifier(cleanId).hashCode().toUInt()}"
        val now = System.currentTimeMillis()
        val account = LocalAccount(
            id = accountId,
            displayName = cleanName,
            identifier = cleanId,
            upiId = upiId.trim(),
            defaultApp = defaultApp.ifBlank { "GPay" },
            defaultAppPackage = defaultAppPackage?.takeIf { it.isNotBlank() },
            pinSalt = salt,
            pinHash = hash,
            transactionCount = 0,
            contactCount = 0,
            lastSavedAt = now
        )

        val updated = listAccounts() + account
        saveAccounts(updated)
        setActiveAccountId(account.id)
        return AccountAuthResult.Success(account, null)
    }

    fun signIn(identifier: String, pin: String = ""): AccountAuthResult {
        val account = findAccountByIdentifier(identifier)
            ?: return AccountAuthResult.Error("No saved offline account for that ID")

        if (account.hasPin) {
            val expected = hashPin(pin.trim(), account.pinSalt)
            if (pin.isBlank() || expected != account.pinHash) {
                return AccountAuthResult.Error("Incorrect PIN")
            }
        }

        val snapshot = loadSnapshot(account.id)
        val refreshed = account.copy(
            lastSavedAt = System.currentTimeMillis(),
            transactionCount = snapshot?.transactions?.size ?: account.transactionCount,
            contactCount = snapshot?.contacts?.size ?: account.contactCount
        )
        upsertAccount(refreshed)
        setActiveAccountId(refreshed.id)
        return AccountAuthResult.Success(refreshed, snapshot)
    }

    fun saveSnapshot(accountId: String, snapshot: AccountSnapshot): Boolean {
        if (accountId.isBlank()) return false
        val file = snapshotFile(accountId) ?: return false
        return try {
            val json = encodeSnapshot(snapshot)
            val tmp = File(file.parentFile, "${file.name}.tmp")
            tmp.writeText(json)
            if (!tmp.renameTo(file)) {
                file.writeText(json)
                tmp.delete()
            }

            val existing = listAccounts().find { it.id == accountId }
            if (existing != null) {
                upsertAccount(
                    existing.copy(
                        displayName = snapshot.profile.name.ifBlank { existing.displayName },
                        phone = snapshot.profile.phone.ifBlank { existing.phone },
                        upiId = snapshot.profile.upiId,
                        defaultApp = snapshot.profile.defaultApp.ifBlank { existing.defaultApp },
                        defaultAppPackage = snapshot.profile.defaultAppPackage,
                        avatarUrl = snapshot.profile.avatarUrl,
                        transactionCount = snapshot.transactions.size,
                        contactCount = snapshot.contacts.size,
                        appVersion = snapshot.appVersion.ifBlank { existing.appVersion },
                        lastSavedAt = snapshot.savedAt
                    )
                )
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    fun loadSnapshot(accountId: String): AccountSnapshot? {
        if (accountId.isBlank()) return null
        val file = snapshotFile(accountId) ?: return null
        if (!file.exists()) return null
        return try {
            decodeSnapshot(file.readText())
        } catch (_: Exception) {
            null
        }
    }

    fun exportSnapshotJson(snapshot: AccountSnapshot): String = encodeSnapshot(snapshot)

    fun importSnapshotJson(rawJson: String): AccountSnapshot? {
        return try {
            decodeSnapshot(rawJson)
        } catch (_: Exception) {
            null
        }
    }

    fun deleteAccount(accountId: String) {
        val remaining = listAccounts().filterNot { it.id == accountId }
        saveAccounts(remaining)
        snapshotFile(accountId)?.delete()
        if (getActiveAccountId() == accountId) clearActiveSession()
    }

    private fun upsertAccount(account: LocalAccount) {
        val list = listAccounts().filterNot { it.id == account.id } + account
        saveAccounts(list)
    }

    private fun saveAccounts(list: List<LocalAccount>) {
        val arr = JSONArray()
        list.forEach { acc ->
            arr.put(
                JSONObject().apply {
                    put("id", acc.id)
                    put("displayName", acc.displayName)
                    put("identifier", acc.identifier)
                    put("phone", acc.phone)
                    put("upiId", acc.upiId)
                    put("defaultApp", acc.defaultApp)
                    if (!acc.defaultAppPackage.isNullOrBlank()) put("defaultAppPackage", acc.defaultAppPackage)
                    if (!acc.avatarUrl.isNullOrBlank()) put("avatarUrl", acc.avatarUrl)
                    put("pinSalt", acc.pinSalt)
                    put("pinHash", acc.pinHash)
                    put("backupEnabled", acc.backupEnabled)
                    put("lastBackedUpAt", acc.lastBackedUpAt)
                    put("hasUnsyncedChanges", acc.hasUnsyncedChanges)
                    put("lastBackupStatus", acc.lastBackupStatus)
                    put("transactionCount", acc.transactionCount)
                    put("contactCount", acc.contactCount)
                    put("appVersion", acc.appVersion)
                    put("lastSavedAt", acc.lastSavedAt)
                }
            )
        }
        prefs?.edit()?.putString("accounts_registry_json", arr.toString())?.apply()
    }

    private fun normalizeIdentifier(raw: String): String =
        raw.trim().lowercase(Locale.US).replace(" ", "")

    private fun generateSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun hashPin(pin: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$salt:$pin".toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun encodeSnapshot(snapshot: AccountSnapshot): String {
        val root = JSONObject()
        root.put("version", 2)
        root.put("appVersion", snapshot.appVersion)
        root.put("savedAt", snapshot.savedAt)

        root.put("profile", JSONObject().apply {
            put("name", snapshot.profile.name)
            put("phone", snapshot.profile.phone)
            put("upiId", snapshot.profile.upiId)
            put("defaultApp", snapshot.profile.defaultApp)
            if (!snapshot.profile.defaultAppPackage.isNullOrBlank()) {
                put("defaultAppPackage", snapshot.profile.defaultAppPackage)
            }
            if (!snapshot.profile.avatarUrl.isNullOrBlank()) {
                put("avatarUrl", snapshot.profile.avatarUrl)
            }
        })

        root.put("settings", JSONObject().apply {
            put("amoledMode", snapshot.settings.amoledMode)
            put("glassStrength", snapshot.settings.glassStrength.toDouble())
            put("outlineMode", snapshot.settings.outlineMode)
            put("autoLearnQrNames", snapshot.settings.autoLearnQrNames)
            put("hapticsEnabled", snapshot.settings.hapticsEnabled)
            put("setupCompleted", snapshot.settings.setupCompleted)
        })

        root.put("customApps", JSONArray().apply {
            snapshot.customApps.forEach { put(it) }
        })

        root.put("transactions", JSONArray().apply {
            snapshot.transactions.forEach { tx ->
                put(JSONObject().apply {
                    put("id", tx.id)
                    put("title", tx.title)
                    put("payeeName", tx.payeeName)
                    put("payeeUpiId", tx.payeeUpiId)
                    put("amount", tx.amount)
                    put("timestamp", tx.timestamp)
                    put("paymentApp", tx.paymentApp)
                    put("category", tx.category)
                    put("location", tx.location)
                    if (tx.latitude != null) put("latitude", tx.latitude)
                    if (tx.longitude != null) put("longitude", tx.longitude)
                    put("note", tx.note)
                    put("hasVoiceNote", tx.hasVoiceNote)
                    put("voiceNoteDurationSec", tx.voiceNoteDurationSec)
                    if (tx.voiceFilePath != null) put("voiceFilePath", tx.voiceFilePath)
                    if (tx.receiptUri != null) put("receiptUri", tx.receiptUri)
                    put("transactionType", tx.transactionType)
                    put("isOwedToUser", tx.isOwedToUser)
                    put("isSettled", tx.isSettled)
                    if (tx.groupId != null) put("groupId", tx.groupId)
                })
            }
        })

        root.put("splitShares", JSONArray().apply {
            snapshot.splitShares.forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id)
                    put("transactionId", s.transactionId)
                    put("participantId", s.participantId)
                    put("participantName", s.participantName)
                    put("participantUpiId", s.participantUpiId)
                    if (s.participantAvatarUrl != null) put("participantAvatarUrl", s.participantAvatarUrl)
                    put("shareAmount", s.shareAmount)
                    put("isSettled", s.isSettled)
                    put("isCurrentUser", s.isCurrentUser)
                    put("lastNudgedAt", s.lastNudgedAt)
                })
            }
        })

        root.put("contacts", JSONArray().apply {
            snapshot.contacts.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("name", c.name)
                    put("upiId", c.upiId)
                    put("phone", c.phone)
                    if (c.avatarUrl != null) put("avatarUrl", c.avatarUrl)
                    put("initials", c.initials)
                    put("colorHex", c.colorHex)
                })
            }
        })

        root.put("groups", JSONArray().apply {
            snapshot.groups.forEach { g ->
                put(JSONObject().apply {
                    put("id", g.id)
                    put("name", g.name)
                    put("memberIdsCsv", g.memberIdsCsv)
                    put("colorHex", g.colorHex)
                    put("createdAt", g.createdAt)
                })
            }
        })

        root.put("savedQrs", JSONArray().apply {
            snapshot.savedQrs.forEach { q ->
                put(JSONObject().apply {
                    put("id", q.id)
                    put("appName", q.appName)
                    if (!q.appPackage.isNullOrBlank()) put("appPackage", q.appPackage)
                    put("upiId", q.upiId)
                    put("label", q.label)
                    put("rawPayload", q.rawPayload)
                    put("createdAt", q.createdAt)
                    put("qrStyle", q.qrStyle)
                    put("qrColorMode", q.qrColorMode)
                    if (q.qrPrimaryColor != null) put("qrPrimaryColor", q.qrPrimaryColor)
                    if (q.qrSecondaryColor != null) put("qrSecondaryColor", q.qrSecondaryColor)
                    put("qrRotationDeg", q.qrRotationDeg.toDouble())
                    put("qrLinePosition", q.qrLinePosition.toDouble())
                    put("qrCircleRadius", q.qrCircleRadius.toDouble())
                })
            }
        })

        return root.toString()
    }

    private fun decodeSnapshot(raw: String): AccountSnapshot {
        val root = JSONObject(raw)
        val pObj = root.optJSONObject("profile") ?: JSONObject()
        val sObj = root.optJSONObject("settings") ?: JSONObject()

        val customApps = mutableListOf<String>()
        root.optJSONArray("customApps")?.let { arr ->
            for (i in 0 until arr.length()) {
                val app = arr.optString(i)
                if (app.isNotBlank()) customApps.add(app)
            }
        }

        val transactions = mutableListOf<TransactionEntity>()
        root.optJSONArray("transactions")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                transactions.add(
                    TransactionEntity(
                        id = o.optLong("id", 0L),
                        title = o.optString("title"),
                        payeeName = o.optString("payeeName"),
                        payeeUpiId = o.optString("payeeUpiId"),
                        amount = o.optDouble("amount", 0.0),
                        timestamp = o.optLong("timestamp", 0L),
                        paymentApp = o.optString("paymentApp", "GPay"),
                        category = o.optString("category", "Food & Drink"),
                        location = o.optString("location"),
                        latitude = if (o.has("latitude") && !o.isNull("latitude")) o.optDouble("latitude") else null,
                        longitude = if (o.has("longitude") && !o.isNull("longitude")) o.optDouble("longitude") else null,
                        note = o.optString("note"),
                        hasVoiceNote = o.optBoolean("hasVoiceNote", false),
                        voiceNoteDurationSec = o.optInt("voiceNoteDurationSec", 0),
                        voiceFilePath = if (o.has("voiceFilePath") && !o.isNull("voiceFilePath")) o.optString("voiceFilePath") else null,
                        receiptUri = if (o.has("receiptUri") && !o.isNull("receiptUri")) o.optString("receiptUri") else null,
                        transactionType = o.optString("transactionType", "SOLO"),
                        isOwedToUser = o.optBoolean("isOwedToUser", false),
                        isSettled = o.optBoolean("isSettled", false),
                        groupId = if (o.has("groupId") && !o.isNull("groupId")) o.optString("groupId") else null
                    )
                )
            }
        }

        val splitShares = mutableListOf<SplitShareEntity>()
        root.optJSONArray("splitShares")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                splitShares.add(
                    SplitShareEntity(
                        id = o.optLong("id", 0L),
                        transactionId = o.optLong("transactionId", 0L),
                        participantId = o.optString("participantId"),
                        participantName = o.optString("participantName"),
                        participantUpiId = o.optString("participantUpiId"),
                        participantAvatarUrl = if (o.has("participantAvatarUrl") && !o.isNull("participantAvatarUrl")) o.optString("participantAvatarUrl") else null,
                        shareAmount = o.optDouble("shareAmount", 0.0),
                        isSettled = o.optBoolean("isSettled", false),
                        isCurrentUser = o.optBoolean("isCurrentUser", false),
                        lastNudgedAt = o.optLong("lastNudgedAt", 0L)
                    )
                )
            }
        }

        val contacts = mutableListOf<ContactEntity>()
        root.optJSONArray("contacts")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                contacts.add(
                    ContactEntity(
                        id = o.optString("id"),
                        name = o.optString("name"),
                        upiId = o.optString("upiId"),
                        phone = o.optString("phone"),
                        avatarUrl = if (o.has("avatarUrl") && !o.isNull("avatarUrl")) o.optString("avatarUrl") else null,
                        initials = o.optString("initials"),
                        colorHex = o.optString("colorHex", "#7B5CF5")
                    )
                )
            }
        }

        val groups = mutableListOf<GroupEntity>()
        root.optJSONArray("groups")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                groups.add(
                    GroupEntity(
                        id = o.optString("id"),
                        name = o.optString("name"),
                        memberIdsCsv = o.optString("memberIdsCsv"),
                        colorHex = o.optString("colorHex", "#7B5CF5"),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
        }

        val savedQrs = mutableListOf<SavedQrItem>()
        root.optJSONArray("savedQrs")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id")
                val rawPayload = o.optString("rawPayload")
                if (id.isNotBlank() && rawPayload.isNotBlank()) {
                    savedQrs.add(
                        SavedQrItem(
                            id = id,
                            appName = o.optString("appName", "UPI"),
                            appPackage = if (o.has("appPackage") && !o.isNull("appPackage")) {
                                o.optString("appPackage").takeIf { it.isNotBlank() }
                            } else null,
                            upiId = o.optString("upiId"),
                            label = o.optString("label"),
                            rawPayload = rawPayload,
                            createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                            qrStyle = o.optString("qrStyle", com.example.data.model.QrModuleStyle.CLASSIC.name)
                                .ifBlank { com.example.data.model.QrModuleStyle.CLASSIC.name },
                            qrColorMode = o.optString("qrColorMode", com.example.data.model.QrColorMode.LINEAR.name)
                                .ifBlank { com.example.data.model.QrColorMode.LINEAR.name },
                            qrPrimaryColor = if (o.has("qrPrimaryColor") && !o.isNull("qrPrimaryColor")) o.optInt("qrPrimaryColor") else null,
                            qrSecondaryColor = if (o.has("qrSecondaryColor") && !o.isNull("qrSecondaryColor")) o.optInt("qrSecondaryColor") else null,
                            qrRotationDeg = o.optDouble("qrRotationDeg", 45.0).toFloat().coerceIn(0f, 360f),
                            qrLinePosition = o.optDouble("qrLinePosition", 0.5).toFloat().coerceIn(0f, 1f),
                            qrCircleRadius = o.optDouble("qrCircleRadius", 0.85).toFloat().coerceIn(0.25f, 1.4f)
                        )
                    )
                }
            }
        }

        return AccountSnapshot(
            profile = UserProfile(
                name = pObj.optString("name"),
                phone = pObj.optString("phone"),
                upiId = pObj.optString("upiId"),
                defaultApp = pObj.optString("defaultApp", "GPay").ifBlank { "GPay" },
                defaultAppPackage = if (pObj.has("defaultAppPackage") && !pObj.isNull("defaultAppPackage")) {
                    pObj.optString("defaultAppPackage").takeIf { it.isNotBlank() }
                } else null,
                avatarUrl = if (pObj.has("avatarUrl") && !pObj.isNull("avatarUrl")) {
                    pObj.optString("avatarUrl").takeIf { it.isNotBlank() }
                } else null
            ),
            settings = AppSettings(
                amoledMode = sObj.optBoolean("amoledMode", false),
                glassStrength = sObj.optDouble("glassStrength", 0.45).toFloat().coerceIn(0f, 1f),
                outlineMode = sObj.optBoolean("outlineMode", false),
                autoLearnQrNames = sObj.optBoolean("autoLearnQrNames", true),
                hapticsEnabled = sObj.optBoolean("hapticsEnabled", true),
                setupCompleted = sObj.optBoolean("setupCompleted", true)
            ),
            customApps = customApps,
            transactions = transactions,
            splitShares = splitShares,
            contacts = contacts,
            groups = groups,
            savedQrs = savedQrs,
            appVersion = root.optString("appVersion"),
            savedAt = root.optLong("savedAt", System.currentTimeMillis())
        )
    }
}
