package com.example.data.repository

import android.content.Context
import com.example.BuildConfig
import com.example.data.dao.TransactionDao
import com.example.data.model.AppLockPrefs
import com.example.data.model.AppSettings
import com.example.data.model.ContactEntity
import com.example.data.model.ContactItem
import com.example.data.model.DrivePrefs
import com.example.data.model.GroupEntity
import com.example.data.model.SavedQrItem
import com.example.data.model.SplitShareEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

class PayDexRepository(
    private val dao: TransactionDao,
    private val context: Context? = null
) {
    val appContext: Context? get() = context

    private val prefs by lazy {
        context?.getSharedPreferences("paydex_prefs", Context.MODE_PRIVATE)
    }

    val accountManager: LocalAccountManager by lazy {
        LocalAccountManager(context)
    }

    val allTransactions: Flow<List<TransactionEntity>> = dao.getAllTransactions()
    val allSplitShares: Flow<List<SplitShareEntity>> = dao.getAllSplitShares()
    val allContacts: Flow<List<ContactItem>> = dao.getAllContacts().map { list ->
        list.map { it.toContactItem() }
    }
    val allGroupEntities: Flow<List<GroupEntity>> = dao.getAllGroups()

    fun getTransactionById(id: Long): Flow<TransactionEntity?> = dao.getTransactionById(id)
    fun getSplitSharesForTransaction(txId: Long): Flow<List<SplitShareEntity>> = dao.getSplitSharesForTransaction(txId)

    suspend fun insertTransaction(transaction: TransactionEntity): Long = dao.insertTransaction(transaction)
    suspend fun updateTransaction(transaction: TransactionEntity) = dao.updateTransaction(transaction)
    suspend fun updateTransactionSettlement(id: Long, isSettled: Boolean, txType: String) =
        dao.updateTransactionSettlement(id, isSettled, txType)

    suspend fun deleteTransaction(id: Long) {
        dao.deleteTransactionById(id)
        dao.deleteSplitSharesForTransaction(id)
    }

    suspend fun insertSplitShares(shares: List<SplitShareEntity>) = dao.insertSplitShares(shares)
    suspend fun deleteSplitSharesForTransaction(txId: Long) = dao.deleteSplitSharesForTransaction(txId)
    suspend fun updateSplitShare(share: SplitShareEntity) = dao.updateSplitShare(share)
    suspend fun updateSplitShareSettled(shareId: Long, isSettled: Boolean) = dao.updateSplitShareSettled(shareId, isSettled)
    suspend fun settleAllSharesForParticipant(name: String) = dao.settleAllSharesForParticipant(name)
    suspend fun settleAllSharesForParticipantByIdOrName(participantId: String, name: String) =
        dao.settleAllSharesForParticipantByIdOrName(participantId, name)
    suspend fun settleAllSharesForTransaction(txId: Long) = dao.settleAllSharesForTransaction(txId)
    suspend fun updateSplitShareNudged(shareId: Long, timestamp: Long) = dao.updateSplitShareNudged(shareId, timestamp)

    // Contacts CRUD
    suspend fun insertContact(contact: ContactEntity) = dao.insertContact(contact)
    suspend fun updateContact(contact: ContactEntity) = dao.updateContact(contact)
    suspend fun deleteContactById(contactId: String) = dao.deleteContactById(contactId)

    // Groups CRUD
    suspend fun insertGroup(group: GroupEntity) = dao.insertGroup(group)
    suspend fun updateGroup(group: GroupEntity) = dao.updateGroup(group)
    suspend fun deleteGroupById(groupId: String) = dao.deleteGroupById(groupId)

    // User Profile Persistence (clean empty defaults — zero mock identity)
    fun loadUserProfile(): UserProfile {
        val p = prefs ?: return UserProfile()
        return UserProfile(
            name = p.getString("user_name", "") ?: "",
            phone = p.getString("user_phone", "") ?: "",
            upiId = p.getString("user_upi", "") ?: "",
            defaultApp = p.getString("default_app", "GPay") ?: "GPay",
            defaultAppPackage = p.getString("default_app_pkg", null)?.takeIf { it.isNotBlank() },
            avatarUrl = p.getString("user_avatar_url", null)?.takeIf { it.isNotBlank() }
        )
    }

    fun saveUserProfile(profile: UserProfile) {
        prefs?.edit()?.apply {
            putString("user_name", profile.name)
            putString("user_phone", profile.phone)
            putString("user_upi", profile.upiId)
            putString("default_app", profile.defaultApp)
            if (!profile.defaultAppPackage.isNullOrBlank()) {
                putString("default_app_pkg", profile.defaultAppPackage)
            } else {
                remove("default_app_pkg")
            }
            if (!profile.avatarUrl.isNullOrBlank()) {
                putString("user_avatar_url", profile.avatarUrl)
            } else {
                remove("user_avatar_url")
            }
            apply()
        }
    }

    fun loadSavedQrs(): List<SavedQrItem> {
        val raw = prefs?.getString("saved_qrs_json", "[]") ?: "[]"
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { idx ->
                val o = arr.optJSONObject(idx) ?: return@mapNotNull null
                val id = o.optString("id")
                val payload = o.optString("rawPayload")
                if (id.isBlank() || payload.isBlank()) return@mapNotNull null
                SavedQrItem(
                    id = id,
                    appName = o.optString("appName", "UPI"),
                    appPackage = if (o.has("appPackage") && !o.isNull("appPackage")) {
                        o.optString("appPackage").takeIf { it.isNotBlank() }
                    } else null,
                    upiId = o.optString("upiId"),
                    label = o.optString("label"),
                    rawPayload = payload,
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
            }.sortedByDescending { it.createdAt }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveSavedQrs(items: List<SavedQrItem>) {
        val arr = JSONArray()
        items.forEach { q ->
            arr.put(
                JSONObject().apply {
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
                }
            )
        }
        prefs?.edit()?.putString("saved_qrs_json", arr.toString())?.apply()
    }

    fun loadDefaultQrPreset(): com.example.data.model.QrStylePreset? {
        val raw = prefs?.getString("qr_default_preset_json", null) ?: return null
        if (raw.isBlank()) return null
        return try {
            val o = JSONObject(raw)
            com.example.data.model.QrStylePreset(
                style = o.optString("style", com.example.data.model.QrModuleStyle.CLASSIC.name)
                    .ifBlank { com.example.data.model.QrModuleStyle.CLASSIC.name },
                colorMode = o.optString("colorMode", com.example.data.model.QrColorMode.LINEAR.name)
                    .ifBlank { com.example.data.model.QrColorMode.LINEAR.name },
                primaryColor = if (o.has("primaryColor") && !o.isNull("primaryColor")) o.optInt("primaryColor") else null,
                secondaryColor = if (o.has("secondaryColor") && !o.isNull("secondaryColor")) o.optInt("secondaryColor") else null,
                rotationDeg = o.optDouble("rotationDeg", 45.0).toFloat().coerceIn(0f, 360f),
                linePosition = o.optDouble("linePosition", 0.5).toFloat().coerceIn(0f, 1f),
                circleRadius = o.optDouble("circleRadius", 0.85).toFloat().coerceIn(0.25f, 1.4f)
            )
        } catch (_: Exception) {
            null
        }
    }

    fun saveDefaultQrPreset(preset: com.example.data.model.QrStylePreset?) {
        if (preset == null) {
            prefs?.edit()?.remove("qr_default_preset_json")?.apply()
            return
        }
        val o = JSONObject().apply {
            put("style", preset.style)
            put("colorMode", preset.colorMode)
            if (preset.primaryColor != null) put("primaryColor", preset.primaryColor)
            if (preset.secondaryColor != null) put("secondaryColor", preset.secondaryColor)
            put("rotationDeg", preset.rotationDeg.toDouble())
            put("linePosition", preset.linePosition.toDouble())
            put("circleRadius", preset.circleRadius.toDouble())
        }
        prefs?.edit()?.putString("qr_default_preset_json", o.toString())?.apply()
    }

    fun loadCustomPaymentApps(): List<String> {
        val raw = prefs?.getString("custom_apps", "") ?: ""
        return if (raw.isBlank()) emptyList() else raw.split(",").filter { it.isNotBlank() }
    }

    fun saveCustomPaymentApps(apps: List<String>) {
        prefs?.edit()?.putString("custom_apps", apps.joinToString(","))?.apply()
    }

    fun loadAppSettings(): AppSettings {
        val p = prefs ?: return AppSettings()
        return AppSettings(
            amoledMode = p.getBoolean("amoled_mode", false),
            outlineMode = p.getBoolean("outline_mode", false),
            autoLearnQrNames = p.getBoolean("auto_learn_qr_names", true),
            hapticsEnabled = p.getBoolean("haptics_enabled", true),
            setupCompleted = p.getBoolean("setup_completed", false),
            glassStrength = p.getFloat("glass_strength", 0.45f).coerceIn(0f, 1f)
        )
    }

    fun saveAppSettings(settings: AppSettings) {
        prefs?.edit()
            ?.putBoolean("amoled_mode", settings.amoledMode)
            ?.putBoolean("outline_mode", settings.outlineMode)
            ?.putBoolean("auto_learn_qr_names", settings.autoLearnQrNames)
            ?.putBoolean("haptics_enabled", settings.hapticsEnabled)
            ?.putBoolean("setup_completed", settings.setupCompleted)
            ?.putFloat("glass_strength", settings.glassStrength.coerceIn(0f, 1f))
            ?.apply()
    }

    fun loadDrivePrefs(): DrivePrefs {
        val p = prefs ?: return DrivePrefs()
        return DrivePrefs(
            connected = p.getBoolean("drive_connected", false),
            connectedEmail = p.getString("drive_connected_email", null)?.takeIf { it.isNotBlank() },
            autoBackup = p.getBoolean("drive_auto_backup", true),
            lastSyncedAt = p.getLong("drive_last_synced_at", 0L),
            lastBackupBytes = p.getLong("drive_last_backup_bytes", 0L)
        )
    }

    fun saveDrivePrefs(
        connected: Boolean,
        autoBackup: Boolean,
        lastSyncedAt: Long,
        lastBackupBytes: Long,
        connectedEmail: String? = loadDrivePrefs().connectedEmail
    ) {
        prefs?.edit()?.apply {
            putBoolean("drive_connected", connected)
            if (!connectedEmail.isNullOrBlank()) {
                putString("drive_connected_email", connectedEmail)
            } else {
                remove("drive_connected_email")
            }
            putBoolean("drive_auto_backup", autoBackup)
            putLong("drive_last_synced_at", lastSyncedAt)
            putLong("drive_last_backup_bytes", lastBackupBytes)
            apply()
        }
    }

    fun loadAppLockPrefs(): AppLockPrefs {
        val p = prefs ?: return AppLockPrefs()
        return AppLockPrefs(
            enabled = p.getBoolean("app_lock_enabled", false),
            pinSalt = p.getString("app_lock_pin_salt", "") ?: "",
            pinHash = p.getString("app_lock_pin_hash", "") ?: "",
            biometricEnabled = p.getBoolean("app_lock_biometric", false)
        )
    }

    fun saveAppLockPrefs(lock: AppLockPrefs) {
        prefs?.edit()
            ?.putBoolean("app_lock_enabled", lock.enabled)
            ?.putString("app_lock_pin_salt", lock.pinSalt)
            ?.putString("app_lock_pin_hash", lock.pinHash)
            ?.putBoolean("app_lock_biometric", lock.biometricEnabled)
            ?.apply()
    }

    suspend fun clearAllData() {
        dao.clearAllSplitShares()
        dao.clearAllTransactions()
        dao.clearAllGroups()
        dao.clearAllContacts()
    }

    suspend fun captureSnapshot(): AccountSnapshot {
        return AccountSnapshot(
            profile = loadUserProfile(),
            settings = loadAppSettings(),
            customApps = loadCustomPaymentApps(),
            transactions = dao.getAllTransactionsOnce(),
            splitShares = dao.getAllSplitSharesOnce(),
            contacts = dao.getAllContactsOnce(),
            groups = dao.getAllGroupsOnce(),
            savedQrs = loadSavedQrs(),
            appVersion = BuildConfig.VERSION_NAME,
            savedAt = System.currentTimeMillis()
        )
    }

    suspend fun restoreSnapshot(snapshot: AccountSnapshot) {
        clearAllData()
        if (snapshot.contacts.isNotEmpty()) dao.insertContacts(snapshot.contacts)
        if (snapshot.groups.isNotEmpty()) dao.insertGroups(snapshot.groups)
        if (snapshot.transactions.isNotEmpty()) dao.insertTransactions(snapshot.transactions)
        if (snapshot.splitShares.isNotEmpty()) dao.insertSplitShares(snapshot.splitShares)
        saveUserProfile(snapshot.profile)
        saveAppSettings(snapshot.settings.copy(setupCompleted = true))
        saveCustomPaymentApps(snapshot.customApps)
        saveSavedQrs(snapshot.savedQrs)
    }

    suspend fun saveActiveAccountSnapshot(): Boolean {
        val activeId = accountManager.getActiveAccountId()
        if (activeId.isBlank()) return false
        return accountManager.saveSnapshot(activeId, captureSnapshot())
    }

    fun buildTransactionsCsv(transactions: List<TransactionEntity>): String {
        fun esc(s: String): String = "\"${s.replace("\"", "\"\"")}\""
        val sb = StringBuilder("id,timestamp,payeeName,payeeUpiId,amount,paymentApp,category,type,owedToUser,settled,location,latitude,longitude,note\n")
        transactions.forEach { tx ->
            sb.append(
                listOf(
                    tx.id.toString(),
                    tx.timestamp.toString(),
                    esc(tx.payeeName),
                    esc(tx.payeeUpiId),
                    tx.amount.toString(),
                    esc(tx.paymentApp),
                    esc(tx.category),
                    esc(tx.transactionType),
                    tx.isOwedToUser.toString(),
                    tx.isSettled.toString(),
                    esc(tx.location),
                    tx.latitude?.toString().orEmpty(),
                    tx.longitude?.toString().orEmpty(),
                    esc(tx.note)
                ).joinToString(",")
            ).append('\n')
        }
        return sb.toString()
    }
}
