package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val payeeName: String,
    val payeeUpiId: String,
    val amount: Double,
    val timestamp: Long,
    val paymentApp: String = "GPay", // GPay, PhonePe, Paytm, Amazon, Cash, or custom
    val category: String = "Food & Drink", // Food & Drink, Dinner, Rent, Shopping, Utilities
    val location: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val note: String = "",
    val hasVoiceNote: Boolean = false,
    val voiceNoteDurationSec: Int = 12,
    val voiceFilePath: String? = null,
    val receiptUri: String? = null,
    val transactionType: String = "SOLO", // SOLO, SPLIT, PENDING
    val isOwedToUser: Boolean = false,
    val isSettled: Boolean = false,
    val groupId: String? = null
)

@Entity(tableName = "split_shares")
data class SplitShareEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val transactionId: Long,
    val participantId: String = "",
    val participantName: String,
    val participantUpiId: String = "",
    val participantAvatarUrl: String? = null,
    val shareAmount: Double,
    val isSettled: Boolean = false,
    val isCurrentUser: Boolean = false,
    val lastNudgedAt: Long = 0L
)

@Entity(tableName = "contacts")
data class ContactEntity(
    @PrimaryKey val id: String,
    val name: String,
    val upiId: String,
    val phone: String = "",
    val avatarUrl: String? = null,
    val initials: String = "",
    val colorHex: String = "#7B5CF5"
) {
    fun toContactItem(): ContactItem = ContactItem(
        id = id,
        name = name,
        upiId = upiId,
        phone = phone,
        avatarUrl = avatarUrl,
        initials = initials.ifEmpty {
            name.split(" ").mapNotNull { it.firstOrNull()?.toString() }.take(2).joinToString("").uppercase()
        },
        colorHex = colorHex
    )
}

@Entity(tableName = "groups")
data class GroupEntity(
    @PrimaryKey val id: String,
    val name: String,
    val memberIdsCsv: String, // comma-separated contact IDs
    val colorHex: String = "#7B5CF5",
    val createdAt: Long = System.currentTimeMillis()
)

data class ContactItem(
    val id: String,
    val name: String,
    val upiId: String,
    val phone: String = "",
    val avatarUrl: String?,
    val initials: String = "",
    val colorHex: String = "#7B5CF5"
) {
    fun toEntity(): ContactEntity = ContactEntity(
        id = id,
        name = name,
        upiId = upiId,
        phone = phone,
        avatarUrl = avatarUrl,
        initials = initials,
        colorHex = colorHex
    )
}

data class GroupItem(
    val id: String,
    val name: String,
    val members: List<ContactItem>,
    val colorHex: String,
    val extraCountText: String
)

data class UserProfile(
    val name: String = "",
    val phone: String = "",
    val upiId: String = "",
    val defaultApp: String = "GPay",
    val defaultAppPackage: String? = null,
    val avatarUrl: String? = null
)

enum class QrModuleStyle(val label: String) {
    CLASSIC("Classic"),
    DOT("Dot"),
    LEAF("Leaf"),
    RIBBON("Ribbon"),
    PRISM("Prism")
}

enum class QrColorMode(val label: String) {
    SOLID("Solid"),
    LINEAR("Linear"),
    RADIAL("Radial")
}

data class QrStylePreset(
    val style: String = QrModuleStyle.CLASSIC.name,
    val colorMode: String = QrColorMode.LINEAR.name,
    val primaryColor: Int? = null,
    val secondaryColor: Int? = null,
    val rotationDeg: Float = 45f,
    val linePosition: Float = 0.5f,
    val circleRadius: Float = 0.85f
)

data class SavedQrItem(
    val id: String,
    val appName: String,
    val appPackage: String? = null,
    val upiId: String,
    val label: String = "",
    val rawPayload: String,
    val createdAt: Long = System.currentTimeMillis(),
    val qrStyle: String = QrModuleStyle.CLASSIC.name,
    val qrColorMode: String = QrColorMode.LINEAR.name,
    val qrPrimaryColor: Int? = null,
    val qrSecondaryColor: Int? = null,
    val qrRotationDeg: Float = 45f,
    val qrLinePosition: Float = 0.5f,
    val qrCircleRadius: Float = 0.85f
) {
    fun toStylePreset(): QrStylePreset = QrStylePreset(
        style = qrStyle,
        colorMode = qrColorMode,
        primaryColor = qrPrimaryColor,
        secondaryColor = qrSecondaryColor,
        rotationDeg = qrRotationDeg,
        linePosition = qrLinePosition,
        circleRadius = qrCircleRadius
    )

    fun withStylePreset(preset: QrStylePreset): SavedQrItem = copy(
        qrStyle = preset.style,
        qrColorMode = preset.colorMode,
        qrPrimaryColor = preset.primaryColor,
        qrSecondaryColor = preset.secondaryColor,
        qrRotationDeg = preset.rotationDeg,
        qrLinePosition = preset.linePosition,
        qrCircleRadius = preset.circleRadius
    )
}

data class AppSettings(
    val amoledMode: Boolean = false,
    val outlineMode: Boolean = false,
    val autoLearnQrNames: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val setupCompleted: Boolean = false,
    val glassStrength: Float = 0.45f
)

data class DrivePrefs(
    val connected: Boolean = false,
    val connectedEmail: String? = null,
    val autoBackup: Boolean = true,
    val lastSyncedAt: Long = 0L,
    val lastBackupBytes: Long = 0L
)

data class AppLockPrefs(
    val enabled: Boolean = false,
    val pinSalt: String = "",
    val pinHash: String = "",
    val biometricEnabled: Boolean = false
) {
    val hasPin: Boolean get() = pinHash.isNotBlank()
}
