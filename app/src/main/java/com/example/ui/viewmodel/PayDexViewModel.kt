package com.example.ui.viewmodel

import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.model.AppLockPrefs
import com.example.data.model.AppSettings
import com.example.data.model.ContactEntity
import com.example.data.model.ContactItem
import com.example.data.model.GroupEntity
import com.example.data.model.GroupItem
import com.example.data.model.SavedQrItem
import com.example.data.model.SplitShareEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.UserProfile
import com.example.data.repository.AccountAuthResult
import com.example.data.repository.LocalAccount
import com.example.data.repository.PayDexRepository
import com.example.util.AudioRecorderHelper
import com.example.util.AudioRecorderManager
import com.example.util.DriveAuthOutcome
import com.example.util.DriveDeleteResult
import com.example.util.DriveDownloadResult
import com.example.util.DriveListResult
import com.example.util.DriveUploadResult
import com.example.util.GoogleDriveBackupHelper
import java.security.MessageDigest
import java.security.SecureRandom
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.text.DecimalFormat
import java.util.Calendar
import java.util.UUID
import kotlin.math.roundToInt

enum class ScreenState {
    HOME,
    BENTO_LEDGER,
    SCANNER,
    ENTER_AMOUNT,
    RECORD_CASH,
    PEOPLE,
    PERSON_DETAIL,
    GROUPS,
    GROUP_DETAIL,
    SELECT_GROUP,
    SELECT_INDIVIDUALS,
    SPLIT_PAYMENT,
    JOURNAL,
    ANALYTICS,
    MY_QRS,
    EDIT_QR,
    PAYMENT_DETAIL,
    SPLIT_BREAKDOWN
}

enum class BentoLedgerType {
    OWED_TO_YOU,
    YOU_OWE,
    PENDING_DUES,
    SETTLED
}

enum class JournalFilter {
    ALL, SOLO, SPLIT, PENDING
}

enum class SplitMode {
    EQUAL, MANUAL, SHARES, PERCENT
}

enum class PeopleBalanceFilter {
    ALL, OWES_YOU, YOU_OWE
}

data class ParticipantShare(
    val contact: ContactItem,
    val shareAmount: Double,
    val percent: Double = 0.0,
    val shares: Int = 1,
    val isIncluded: Boolean = true,
    val isCurrentUser: Boolean = false,
    val isSettled: Boolean = false
)

data class DraftPayment(
    val payeeName: String = "",
    val payeeUpiId: String = "",
    val amountText: String = "",
    val note: String = "",
    val hasVoiceNote: Boolean = false,
    val voiceDurationSec: Int = 0,
    val voiceFilePath: String? = null,
    val isRecordingVoice: Boolean = false,
    val isPlayingVoice: Boolean = false,
    val receiptUri: String? = null,
    val selectedApp: String = "GPay",
    val selectedAppPackage: String? = null,
    val isSplit: Boolean = false,
    val splitMode: SplitMode = SplitMode.EQUAL,
    val participants: List<ParticipantShare> = emptyList(),
    val category: String = "Food & Drink",
    val location: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val groupId: String? = null
)

data class CategoryBreakdownItem(
    val category: String,
    val amount: Double,
    val percent: Int
)

data class SpendInsight(
    val totalSpend: Double,
    val rentPercent: Int,
    val dinnerPercent: Int,
    val shoppingPercent: Int,
    val utilitiesPercent: Int,
    val categories: List<CategoryBreakdownItem> = emptyList()
)

data class ContactBalanceSummary(
    val contact: ContactItem,
    val owedToYouAmount: Double,
    val youOweAmount: Double,
    val netBalance: Double // positive = owes you, negative = you owe
)

data class DriveSyncState(
    val connected: Boolean = false,
    val connectedEmail: String? = null,
    val autoBackup: Boolean = true,
    val isBusy: Boolean = false,
    val lastSyncedAt: Long = 0L,
    val lastBackupBytes: Long = 0L,
    val lastError: String? = null
)

data class DriveBackupProfileInfo(
    val profileId: String,
    val name: String,
    val entryCount: Int,
    val modifiedAt: Long,
    val fileId: String,
    val appVersion: String
)

data class AppLockState(
    val enabled: Boolean = false,
    val hasPin: Boolean = false,
    val biometricEnabled: Boolean = false,
    val isUnlocked: Boolean = true
)

class PayDexViewModel(private val repository: PayDexRepository) : ViewModel() {

    private val _currentScreen = MutableStateFlow(ScreenState.HOME)
    val currentScreen: StateFlow<ScreenState> = _currentScreen.asStateFlow()

    private val _screenBackStack = mutableListOf<ScreenState>()
    private var _splitOriginScreen: ScreenState = ScreenState.ENTER_AMOUNT
    private var _scannerOriginScreen: ScreenState = ScreenState.ENTER_AMOUNT

    private val _activeBentoLedgerType = MutableStateFlow(BentoLedgerType.OWED_TO_YOU)
    val activeBentoLedgerType: StateFlow<BentoLedgerType> = _activeBentoLedgerType.asStateFlow()

    // User Profile, App Settings & Custom Payment Apps
    private val _userProfile = MutableStateFlow(repository.loadUserProfile())
    val userProfile: StateFlow<UserProfile> = _userProfile.asStateFlow()

    private val _appSettings = MutableStateFlow(repository.loadAppSettings())
    val appSettings: StateFlow<AppSettings> = _appSettings.asStateFlow()

    private val _customPaymentApps = MutableStateFlow(repository.loadCustomPaymentApps())
    val customPaymentApps: StateFlow<List<String>> = _customPaymentApps.asStateFlow()

    // Modal & Sheet toggles
    private val _showSplitSelectModal = MutableStateFlow(false)
    val showSplitSelectModal: StateFlow<Boolean> = _showSplitSelectModal.asStateFlow()

    private val _editingTransactionId = MutableStateFlow<Long?>(null)
    val editingTransactionId: StateFlow<Long?> = _editingTransactionId.asStateFlow()

    val recordCashTimestamp = MutableStateFlow<Long>(System.currentTimeMillis())
    val recordCashStatus = MutableStateFlow("PAID") // PAID, OWED_TO_YOU, YOU_OWE

    private val _showDeleteConfirm = MutableStateFlow(false)
    val showDeleteConfirm: StateFlow<Boolean> = _showDeleteConfirm.asStateFlow()

    private val _showPaymentSuccess = MutableStateFlow(false)
    val showPaymentSuccess: StateFlow<Boolean> = _showPaymentSuccess.asStateFlow()

    private val _lastIndexedApp = MutableStateFlow("GPay")
    val lastIndexedApp: StateFlow<String> = _lastIndexedApp.asStateFlow()

    private val _lastIndexedSnapshot = MutableStateFlow<Pair<Double, String>?>(null)
    val lastIndexedSnapshot: StateFlow<Pair<Double, String>?> = _lastIndexedSnapshot.asStateFlow()

    private val _lastExternalAppLaunched = MutableStateFlow(false)
    val lastExternalAppLaunched: StateFlow<Boolean> = _lastExternalAppLaunched.asStateFlow()

    private val _showAddIndividualSheet = MutableStateFlow(false)
    val showAddIndividualSheet: StateFlow<Boolean> = _showAddIndividualSheet.asStateFlow()

    private val _editingContact = MutableStateFlow<ContactItem?>(null)
    val editingContact: StateFlow<ContactItem?> = _editingContact.asStateFlow()

    private val _showCreateGroupSheet = MutableStateFlow(false)
    val showCreateGroupSheet: StateFlow<Boolean> = _showCreateGroupSheet.asStateFlow()

    private val _showProfileSheet = MutableStateFlow(false)
    val showProfileSheet: StateFlow<Boolean> = _showProfileSheet.asStateFlow()

    private val _showWalletSheet = MutableStateFlow(false)
    val showWalletSheet: StateFlow<Boolean> = _showWalletSheet.asStateFlow()

    private val _showSettingsSheet = MutableStateFlow(false)
    val showSettingsSheet: StateFlow<Boolean> = _showSettingsSheet.asStateFlow()

    private val _showSetupOverride = MutableStateFlow(false)
    val showSetupOverride: StateFlow<Boolean> = _showSetupOverride.asStateFlow()

    private val _setupStartAtLogin = MutableStateFlow(false)
    val setupStartAtLogin: StateFlow<Boolean> = _setupStartAtLogin.asStateFlow()

    private val _activeAccount = MutableStateFlow<LocalAccount?>(repository.accountManager.getActiveAccount())
    val activeAccount: StateFlow<LocalAccount?> = _activeAccount.asStateFlow()

    private val _savedAccounts = MutableStateFlow<List<LocalAccount>>(repository.accountManager.listAccounts())
    val savedAccounts: StateFlow<List<LocalAccount>> = _savedAccounts.asStateFlow()

    private val _savedQrs = MutableStateFlow<List<SavedQrItem>>(repository.loadSavedQrs())
    val savedQrs: StateFlow<List<SavedQrItem>> = _savedQrs.asStateFlow()

    private val _defaultQrPreset = MutableStateFlow<com.example.data.model.QrStylePreset?>(repository.loadDefaultQrPreset())
    val defaultQrPreset: StateFlow<com.example.data.model.QrStylePreset?> = _defaultQrPreset.asStateFlow()

    private val _editingQrId = MutableStateFlow<String?>(null)
    val editingQrId: StateFlow<String?> = _editingQrId.asStateFlow()

    private val _driveSyncState = MutableStateFlow(
        repository.loadDrivePrefs().let {
            DriveSyncState(
                connected = it.connected,
                connectedEmail = it.connectedEmail,
                autoBackup = it.autoBackup,
                lastSyncedAt = it.lastSyncedAt,
                lastBackupBytes = it.lastBackupBytes
            )
        }
    )
    val driveSyncState: StateFlow<DriveSyncState> = _driveSyncState.asStateFlow()

    private val _driveFoundProfiles = MutableStateFlow<List<DriveBackupProfileInfo>>(emptyList())
    val driveFoundProfiles: StateFlow<List<DriveBackupProfileInfo>> = _driveFoundProfiles.asStateFlow()

    private val _showDriveFoundProfilesDialog = MutableStateFlow(false)
    val showDriveFoundProfilesDialog: StateFlow<Boolean> = _showDriveFoundProfilesDialog.asStateFlow()

    private val _driveRemoteBackups = MutableStateFlow<List<DriveBackupProfileInfo>>(emptyList())
    val driveRemoteBackups: StateFlow<List<DriveBackupProfileInfo>> = _driveRemoteBackups.asStateFlow()

    private val _showDriveManageDialog = MutableStateFlow(false)
    val showDriveManageDialog: StateFlow<Boolean> = _showDriveManageDialog.asStateFlow()

    private val _isLoadingRemoteBackups = MutableStateFlow(false)
    val isLoadingRemoteBackups: StateFlow<Boolean> = _isLoadingRemoteBackups.asStateFlow()

    private var _appLockPrefs: AppLockPrefs = repository.loadAppLockPrefs()
    private val _appLockState = MutableStateFlow(
        AppLockState(
            enabled = _appLockPrefs.enabled,
            hasPin = _appLockPrefs.hasPin,
            biometricEnabled = _appLockPrefs.biometricEnabled,
            isUnlocked = !_appLockPrefs.enabled
        )
    )
    val appLockState: StateFlow<AppLockState> = _appLockState.asStateFlow()

    private var cachedDriveToken: String? = null

    private var backupJob: Job? = null
    private var driveAutoBackupJob: Job? = null

    private val _showNotificationsSheet = MutableStateFlow(false)
    val showNotificationsSheet: StateFlow<Boolean> = _showNotificationsSheet.asStateFlow()

    private val _showSwitchPayeeSheet = MutableStateFlow(false)
    val showSwitchPayeeSheet: StateFlow<Boolean> = _showSwitchPayeeSheet.asStateFlow()

    private val _showReceiptViewerModal = MutableStateFlow(false)
    val showReceiptViewerModal: StateFlow<Boolean> = _showReceiptViewerModal.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    // Journal search, filter & category drilldown
    val searchQuery = MutableStateFlow("")
    val activeFilter = MutableStateFlow(JournalFilter.ALL)
    val activeCategoryFilter = MutableStateFlow<String?>(null)

    // People & Groups searches
    val peopleSearchQuery = MutableStateFlow("")
    val groupSearchQuery = MutableStateFlow("")

    // Active detail selections
    private val _selectedTransactionId = MutableStateFlow<Long?>(null)
    val selectedTransactionId: StateFlow<Long?> = _selectedTransactionId.asStateFlow()

    private val _selectedContactId = MutableStateFlow<String?>(null)
    val selectedContactId: StateFlow<String?> = _selectedContactId.asStateFlow()

    private val _selectedGroupId = MutableStateFlow<String?>(null)
    val selectedGroupId: StateFlow<String?> = _selectedGroupId.asStateFlow()

    // Draft Payment
    private val _draftPayment = MutableStateFlow(
        DraftPayment(
            selectedApp = _userProfile.value.defaultApp,
            selectedAppPackage = _userProfile.value.defaultAppPackage
        )
    )
    val draftPayment: StateFlow<DraftPayment> = _draftPayment.asStateFlow()

    private var voiceTimerJob: Job? = null
    private var voicePlaybackJob: Job? = null

    // Room Data Streams
    val allTransactions: StateFlow<List<TransactionEntity>> = repository.allTransactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allSplitShares: StateFlow<List<SplitShareEntity>> = repository.allSplitShares
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            combine(
                repository.allTransactions,
                repository.allSplitShares,
                repository.allContacts,
                repository.allGroupEntities
            ) { txs, shares, contacts, groups ->
                listOf(txs.size, shares.size, contacts.size, groups.size, txs.hashCode(), shares.hashCode(), contacts.hashCode(), groups.hashCode())
            }.drop(1).collect {
                if (_activeAccount.value != null) {
                    scheduleOfflineBackup()
                }
                if (_driveSyncState.value.connected && _driveSyncState.value.autoBackup) {
                    scheduleDriveAutoBackup()
                }
            }
        }
    }

    val customContacts: StateFlow<List<ContactItem>> = repository.allContacts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customGroups: StateFlow<List<GroupItem>> = combine(
        repository.allGroupEntities,
        customContacts
    ) { groupEntities, contactsList ->
        groupEntities.map { entity ->
            val ids = entity.memberIdsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            val memberItems = ids.mapNotNull { id -> contactsList.find { it.id == id } }
            GroupItem(
                id = entity.id,
                name = entity.name,
                members = memberItems,
                colorHex = entity.colorHex,
                extraCountText = "${memberItems.size} ${if (memberItems.size == 1) "member" else "members"}"
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val contacts: List<ContactItem>
        get() = customContacts.value

    val groups: List<GroupItem>
        get() = customGroups.value

    // Selected contacts for split
    val selectedIndividualIds = MutableStateFlow<Set<String>>(emptySet())

    // Selected Transaction for Details
    val selectedTransaction: StateFlow<TransactionEntity?> = combine(
        allTransactions, _selectedTransactionId
    ) { list, id ->
        if (id == null) null else list.find { it.id == id }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Selected Contact for Person Detail Screen
    val selectedContact: StateFlow<ContactItem?> = combine(
        customContacts, _selectedContactId
    ) { list, id ->
        if (id == null) null else list.find { it.id == id }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Selected Group for Group Detail Screen
    val selectedGroup: StateFlow<GroupItem?> = combine(
        customGroups, _selectedGroupId
    ) { list, id ->
        if (id == null) null else list.find { it.id == id }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Selected Split Shares for Details
    val selectedSplitShares: StateFlow<List<SplitShareEntity>> = combine(
        allSplitShares, _selectedTransactionId, allTransactions
    ) { shares, id, txs ->
        val targetTxId = id ?: txs.firstOrNull { it.transactionType == "SPLIT" }?.id
        if (targetTxId == null) emptyList()
        else shares.filter { it.transactionId == targetTxId }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Per-Contact Net Balance Map (100% live from Room)
    val contactBalances: StateFlow<Map<String, ContactBalanceSummary>> = combine(
        customContacts, allTransactions, allSplitShares
    ) { contactList, txs, shares ->
        contactList.associate { contact ->
            val owedShares = shares.filter {
                !it.isCurrentUser && !it.isSettled &&
                    (it.participantId == contact.id || it.participantName.equals(contact.name, ignoreCase = true))
            }.sumOf { it.shareAmount }

            val owedPendingTxs = txs.filter {
                it.isOwedToUser && !it.isSettled && it.transactionType != "SPLIT" &&
                    (it.payeeName.equals(contact.name, ignoreCase = true) || it.payeeUpiId.equals(contact.upiId, ignoreCase = true))
            }.sumOf { it.amount }

            val youOweTxs = txs.filter {
                !it.isOwedToUser && !it.isSettled &&
                    (it.payeeName.equals(contact.name, ignoreCase = true) || it.payeeUpiId.equals(contact.upiId, ignoreCase = true))
            }.sumOf { it.amount }

            val totalOwedToYou = owedShares + owedPendingTxs
            val net = totalOwedToYou - youOweTxs
            contact.id to ContactBalanceSummary(
                contact = contact,
                owedToYouAmount = totalOwedToYou,
                youOweAmount = youOweTxs,
                netBalance = net
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    // Filtered Journal (with search, filter pill, AND category filter)
    val filteredTransactions: StateFlow<List<TransactionEntity>> = combine(
        allTransactions, searchQuery, activeFilter, activeCategoryFilter
    ) { list, query, filter, catFilter ->
        list.filter { item ->
            val matchesQuery = query.isBlank() ||
                item.title.contains(query, ignoreCase = true) ||
                item.payeeName.contains(query, ignoreCase = true) ||
                item.note.contains(query, ignoreCase = true) ||
                item.category.contains(query, ignoreCase = true) ||
                item.location.contains(query, ignoreCase = true)

            val matchesFilter = when (filter) {
                JournalFilter.ALL -> true
                JournalFilter.SOLO -> item.transactionType == "SOLO"
                JournalFilter.SPLIT -> item.transactionType == "SPLIT"
                JournalFilter.PENDING -> item.transactionType == "PENDING" || !item.isSettled
            }

            val matchesCategory = if (catFilter.isNullOrBlank()) true else {
                when {
                    catFilter.equals("Dinner", ignoreCase = true) -> {
                        item.category.equals("Dinner", ignoreCase = true) ||
                            item.category.equals("Food & Drink", ignoreCase = true)
                    }
                    catFilter.equals("Utilities", ignoreCase = true) -> {
                        !item.category.equals("Rent", ignoreCase = true) &&
                            !item.category.equals("Dinner", ignoreCase = true) &&
                            !item.category.equals("Food & Drink", ignoreCase = true) &&
                            !item.category.equals("Shopping", ignoreCase = true)
                    }
                    else -> item.category.equals(catFilter, ignoreCase = true)
                }
            }

            matchesQuery && matchesFilter && matchesCategory
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val peopleBalanceFilter = MutableStateFlow(PeopleBalanceFilter.ALL)

    // Filtered People with Name/UPI and Balance Filter (+ / -)
    val filteredPeople: StateFlow<List<ContactItem>> = combine(
        customContacts, peopleSearchQuery, peopleBalanceFilter, contactBalances
    ) { list, query, filter, balances ->
        val searched = if (query.isBlank()) list
        else list.filter {
            it.name.contains(query, ignoreCase = true) || it.upiId.contains(query, ignoreCase = true)
        }
        when (filter) {
            PeopleBalanceFilter.ALL -> searched
            PeopleBalanceFilter.OWES_YOU -> searched.filter { (balances[it.id]?.netBalance ?: 0.0) > 0.01 }
            PeopleBalanceFilter.YOU_OWE -> searched.filter { (balances[it.id]?.netBalance ?: 0.0) < -0.01 }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Filtered Groups
    val filteredGroups: StateFlow<List<GroupItem>> = combine(
        customGroups, groupSearchQuery
    ) { list, query ->
        if (query.isBlank()) list
        else list.filter { it.name.contains(query, ignoreCase = true) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // 100% Dynamic Bento Dashboard Totals
    val owedToYou: StateFlow<Double> = allTransactions.combine(allSplitShares) { txs, shares ->
        val splitOwed = shares.filter { !it.isCurrentUser && !it.isSettled }.sumOf { it.shareAmount }
        val pendingOwed = txs.filter { it.isOwedToUser && !it.isSettled && it.transactionType != "SPLIT" }.sumOf { it.amount }
        splitOwed + pendingOwed
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val youOwe: StateFlow<Double> = allTransactions.map { txs ->
        txs.filter { !it.isOwedToUser && !it.isSettled && it.transactionType != "SPLIT" }.sumOf { it.amount }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val pendingCount: StateFlow<Int> = allTransactions.combine(allSplitShares) { txs, shares ->
        val pendingShares = shares.count { !it.isCurrentUser && !it.isSettled }
        val pendingTxs = txs.count { !it.isSettled && it.transactionType != "SPLIT" }
        pendingShares + pendingTxs
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val settledTotal: StateFlow<Double> = allTransactions.combine(allSplitShares) { txs, shares ->
        val settledShares = shares.filter { !it.isCurrentUser && it.isSettled }.sumOf { it.shareAmount }
        val settledSoloTxs = txs.filter { it.isSettled && it.transactionType != "SPLIT" }.sumOf { it.amount }
        settledShares + settledSoloTxs
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val lastPayment: StateFlow<TransactionEntity?> = allTransactions.map { txs ->
        txs.maxByOrNull { it.timestamp }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // 100% Dynamic Monthly Spend Insights Breakdown
    val spendInsight: StateFlow<SpendInsight> = allTransactions.map { txs ->
        val total = txs.sumOf { it.amount }
        if (total <= 0.0) {
            SpendInsight(0.0, 0, 0, 0, 0)
        } else {
            val rentSum = txs.filter { it.category.equals("Rent", ignoreCase = true) }.sumOf { it.amount }
            val dinnerAndFoodSum = txs.filter {
                it.category.equals("Dinner", ignoreCase = true) ||
                    it.category.equals("Food & Drink", ignoreCase = true)
            }.sumOf { it.amount }
            val shoppingSum = txs.filter { it.category.equals("Shopping", ignoreCase = true) }.sumOf { it.amount }
            val utilitiesSum = txs.filter {
                !it.category.equals("Rent", ignoreCase = true) &&
                    !it.category.equals("Dinner", ignoreCase = true) &&
                    !it.category.equals("Food & Drink", ignoreCase = true) &&
                    !it.category.equals("Shopping", ignoreCase = true)
            }.sumOf { it.amount }

            val rentPct = ((rentSum / total) * 100).roundToInt()
            val dinnerPct = ((dinnerAndFoodSum / total) * 100).roundToInt()
            val shoppingPct = ((shoppingSum / total) * 100).roundToInt()
            val utilitiesPct = (100 - rentPct - dinnerPct - shoppingPct).coerceAtLeast(0)

            SpendInsight(
                totalSpend = total,
                rentPercent = rentPct,
                dinnerPercent = dinnerPct,
                shoppingPercent = shoppingPct,
                utilitiesPercent = utilitiesPct,
                categories = listOf(
                    CategoryBreakdownItem("Rent", rentSum, rentPct),
                    CategoryBreakdownItem("Dinner", dinnerAndFoodSum, dinnerPct),
                    CategoryBreakdownItem("Shopping", shoppingSum, shoppingPct),
                    CategoryBreakdownItem("Utilities", utilitiesSum, utilitiesPct)
                )
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SpendInsight(0.0, 0, 0, 0, 0))

    // Navigation
    fun navigateTo(screen: ScreenState) {
        if (_currentScreen.value == screen) return
        if (screen == ScreenState.SCANNER) {
            _scannerOriginScreen = if (_currentScreen.value == ScreenState.RECORD_CASH) {
                ScreenState.RECORD_CASH
            } else {
                ScreenState.ENTER_AMOUNT
            }
        }
        if (_currentScreen.value == ScreenState.ENTER_AMOUNT || _currentScreen.value == ScreenState.RECORD_CASH) {
            if (screen != ScreenState.SCANNER &&
                screen != ScreenState.SELECT_GROUP &&
                screen != ScreenState.SELECT_INDIVIDUALS &&
                screen != ScreenState.SPLIT_PAYMENT
            ) {
                stopActiveVoiceIfNeeded()
            }
        }
        _screenBackStack.add(_currentScreen.value)
        _currentScreen.value = screen
    }

    fun navigateToTab(screen: ScreenState) {
        if (_currentScreen.value == screen) return
        stopActiveVoiceIfNeeded()
        _editingTransactionId.value = null
        _screenBackStack.clear()
        if (screen != ScreenState.HOME) {
            _screenBackStack.add(ScreenState.HOME)
        }
        _currentScreen.value = screen
    }

    private fun stopActiveVoiceIfNeeded() {
        if (_draftPayment.value.isRecordingVoice || _draftPayment.value.isPlayingVoice) {
            recorderManager?.cancelRecording()
            recorderManager?.stopPlayback()
            voiceTimerJob?.cancel()
            voicePlaybackJob?.cancel()
            _draftPayment.update { it.copy(isRecordingVoice = false, isPlayingVoice = false) }
        }
    }

    fun openBentoLedger(type: BentoLedgerType) {
        _activeBentoLedgerType.value = type
        if (_currentScreen.value != ScreenState.BENTO_LEDGER) {
            navigateTo(ScreenState.BENTO_LEDGER)
        }
    }

    fun openPersonDetail(contact: ContactItem) {
        _selectedContactId.value = contact.id
        navigateTo(ScreenState.PERSON_DETAIL)
    }

    fun openGroupDetail(group: GroupItem) {
        _selectedGroupId.value = group.id
        navigateTo(ScreenState.GROUP_DETAIL)
    }

    fun openAnalytics() = navigateTo(ScreenState.ANALYTICS)

    fun openMyQrs() {
        _showWalletSheet.value = true
    }

    fun openWalletSheet() {
        _showWalletSheet.value = true
    }

    fun closeWalletSheet() {
        _showWalletSheet.value = false
    }

    fun openQrEditor(qrId: String) {
        _editingQrId.value = qrId
        _showWalletSheet.value = false
        navigateTo(ScreenState.EDIT_QR)
    }

    fun closeQrEditorAndShowWallet() {
        _editingQrId.value = null
        if (_currentScreen.value == ScreenState.EDIT_QR) {
            if (_screenBackStack.isNotEmpty()) {
                _currentScreen.value = _screenBackStack.removeAt(_screenBackStack.lastIndex)
            } else {
                _currentScreen.value = ScreenState.HOME
            }
        }
        _showWalletSheet.value = true
    }

    fun saveDefaultQrPreset(preset: com.example.data.model.QrStylePreset) {
        _defaultQrPreset.value = preset
        repository.saveDefaultQrPreset(preset)
        scheduleOfflineBackup()
        scheduleDriveAutoBackup()
    }

    fun clearDefaultQrPreset() {
        _defaultQrPreset.value = null
        repository.saveDefaultQrPreset(null)
        scheduleOfflineBackup()
        scheduleDriveAutoBackup()
    }

    fun addSavedQr(item: SavedQrItem) {
        val clean = item.copy(
            id = item.id.ifBlank { "qr_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}" },
            label = item.label.trim(),
            upiId = item.upiId.trim(),
            rawPayload = item.rawPayload.trim()
        )
        if (clean.rawPayload.isBlank()) return
        val updated = listOf(clean) + _savedQrs.value.filterNot { it.id == clean.id }
        _savedQrs.value = updated
        repository.saveSavedQrs(updated)
        scheduleOfflineBackup()
        scheduleDriveAutoBackup()
    }

    fun updateSavedQr(item: SavedQrItem) {
        val current = _savedQrs.value
        val idx = current.indexOfFirst { it.id == item.id }
        if (idx < 0) {
            addSavedQr(item)
            return
        }
        val updated = current.toMutableList().apply { set(idx, item) }
        _savedQrs.value = updated
        repository.saveSavedQrs(updated)
        scheduleOfflineBackup()
        scheduleDriveAutoBackup()
    }

    fun deleteSavedQr(id: String) {
        val updated = _savedQrs.value.filterNot { it.id == id }
        _savedQrs.value = updated
        repository.saveSavedQrs(updated)
        scheduleOfflineBackup()
        scheduleDriveAutoBackup()
    }

    fun isValidIndianPhone(raw: String): Boolean {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return true
        val cleaned = trimmed.replace(Regex("[\\s\\-()]"), "")
        return Regex("^(\\+?91)?[6-9]\\d{9}$").matches(cleaned)
    }

    // --- App Lock (optional single PIN + Fingerprint) ---
    fun enableAppPin(pin: String) {
        val clean = pin.trim()
        if (clean.length < 4) return
        val salt = generateLockSalt()
        val hash = hashLockPin(clean, salt)
        _appLockPrefs = _appLockPrefs.copy(
            enabled = true,
            pinSalt = salt,
            pinHash = hash
        )
        repository.saveAppLockPrefs(_appLockPrefs)
        _appLockState.value = AppLockState(
            enabled = true,
            hasPin = true,
            biometricEnabled = _appLockPrefs.biometricEnabled,
            isUnlocked = true
        )
    }

    fun setBiometricLockEnabled(enabled: Boolean) {
        val shouldEnable = enabled || _appLockPrefs.hasPin
        _appLockPrefs = _appLockPrefs.copy(
            enabled = shouldEnable,
            biometricEnabled = enabled
        )
        repository.saveAppLockPrefs(_appLockPrefs)
        _appLockState.value = AppLockState(
            enabled = _appLockPrefs.enabled,
            hasPin = _appLockPrefs.hasPin,
            biometricEnabled = _appLockPrefs.biometricEnabled,
            isUnlocked = true
        )
    }

    fun disableAppLock() {
        _appLockPrefs = AppLockPrefs(enabled = false, pinSalt = "", pinHash = "", biometricEnabled = false)
        repository.saveAppLockPrefs(_appLockPrefs)
        _appLockState.value = AppLockState(enabled = false, hasPin = false, biometricEnabled = false, isUnlocked = true)
    }

    fun unlockWithPin(pin: String): Boolean {
        if (!_appLockPrefs.hasPin) {
            _appLockState.update { it.copy(isUnlocked = true) }
            return true
        }
        val expected = hashLockPin(pin.trim(), _appLockPrefs.pinSalt)
        val ok = expected == _appLockPrefs.pinHash
        if (ok) _appLockState.update { it.copy(isUnlocked = true) }
        return ok
    }

    fun unlockWithBiometric() {
        _appLockState.update { it.copy(isUnlocked = true) }
    }

    fun lockApp() {
        if (_appLockPrefs.enabled) {
            _appLockState.update { it.copy(isUnlocked = false) }
        }
    }

    private fun generateLockSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun hashLockPin(pin: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$salt:$pin".toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    // --- Offline Profiles ("books") ---
    fun createNewProfile(
        name: String,
        phone: String = "",
        upiId: String = "",
        defaultApp: String = _userProfile.value.defaultApp,
        defaultAppPackage: String? = _userProfile.value.defaultAppPackage
    ) {
        viewModelScope.launch {
            backupJob?.cancel()
            // Persist current book before creating/switching
            val prevId = _activeAccount.value?.id
            if (!prevId.isNullOrBlank()) {
                repository.accountManager.saveSnapshot(prevId, repository.captureSnapshot())
            }
            repository.clearAllData()
            val book = repository.accountManager.createProfileBook(
                displayName = name.trim().ifBlank { "Personal" },
                phone = phone.trim(),
                upiId = upiId.trim(),
                defaultApp = defaultApp.ifBlank { "GPay" },
                defaultAppPackage = defaultAppPackage,
                appVersion = BuildConfig.VERSION_NAME
            )
            val newProfile = UserProfile(
                name = book.displayName,
                phone = book.phone,
                upiId = book.upiId,
                defaultApp = book.defaultApp,
                defaultAppPackage = book.defaultAppPackage
            )
            _userProfile.value = newProfile
            repository.saveUserProfile(newProfile)
            _savedQrs.value = emptyList()
            repository.saveSavedQrs(emptyList())
            val settings = _appSettings.value.copy(setupCompleted = true)
            _appSettings.value = settings
            repository.saveAppSettings(settings)
            _draftPayment.value = DraftPayment(
                selectedApp = newProfile.defaultApp,
                selectedAppPackage = newProfile.defaultAppPackage
            )
            repository.accountManager.saveSnapshot(book.id, repository.captureSnapshot())
            refreshSavedAccounts()
            _selectedTransactionId.value = null
            _selectedContactId.value = null
            _selectedGroupId.value = null
            _screenBackStack.clear()
            _currentScreen.value = ScreenState.HOME
        }
    }

    fun switchProfile(profileId: String, closeOverlays: Boolean = false) {
        if (profileId.isBlank() || profileId == _activeAccount.value?.id) {
            if (closeOverlays) {
                _showSettingsSheet.value = false
                _showProfileSheet.value = false
            }
            return
        }
        viewModelScope.launch {
            backupJob?.cancel()
            val prevId = _activeAccount.value?.id
            if (!prevId.isNullOrBlank()) {
                repository.accountManager.saveSnapshot(prevId, repository.captureSnapshot())
            }
            val target = repository.accountManager.listAccounts().find { it.id == profileId } ?: return@launch
            val snap = repository.accountManager.loadSnapshot(profileId)
            if (snap != null) {
                repository.restoreSnapshot(snap)
                _userProfile.value = repository.loadUserProfile()
                _appSettings.value = repository.loadAppSettings()
                _customPaymentApps.value = repository.loadCustomPaymentApps()
                _savedQrs.value = repository.loadSavedQrs()
            } else {
                repository.clearAllData()
                val profile = UserProfile(
                    name = target.displayName,
                    phone = target.phone,
                    upiId = target.upiId,
                    defaultApp = target.defaultApp,
                    defaultAppPackage = target.defaultAppPackage,
                    avatarUrl = target.avatarUrl
                )
                _userProfile.value = profile
                repository.saveUserProfile(profile)
                _savedQrs.value = emptyList()
                repository.saveSavedQrs(emptyList())
            }
            repository.accountManager.setActiveAccountId(target.id)
            _draftPayment.value = DraftPayment(
                selectedApp = _userProfile.value.defaultApp,
                selectedAppPackage = _userProfile.value.defaultAppPackage
            )
            refreshSavedAccounts()
            _selectedTransactionId.value = null
            _selectedContactId.value = null
            _selectedGroupId.value = null
            if (closeOverlays) {
                _showSettingsSheet.value = false
                _showProfileSheet.value = false
            }
            _screenBackStack.clear()
            _currentScreen.value = ScreenState.HOME
        }
    }

    fun toggleProfileBackup(profileId: String, enabled: Boolean) {
        repository.accountManager.setProfileBackupEnabled(profileId, enabled)
        refreshSavedAccounts()
        if (enabled && _driveSyncState.value.connected && _driveSyncState.value.autoBackup) {
            val acc = _savedAccounts.value.find { it.id == profileId }
            if (acc != null && (acc.lastBackedUpAt == 0L || acc.hasUnsyncedChanges)) {
                val appCtx = repository.appContext
                if (appCtx != null) {
                    val token = cachedDriveToken
                    if (!token.isNullOrBlank()) {
                        performDriveUpload(token, profileId, silent = true)
                    } else {
                        GoogleDriveBackupHelper.requestAuthorization(appCtx) { outcome ->
                            if (outcome is DriveAuthOutcome.Authorized) {
                                cachedDriveToken = outcome.accessToken
                                fetchAndSaveDriveEmail(outcome.accessToken)
                                performDriveUpload(outcome.accessToken, profileId, silent = true)
                            }
                        }
                    }
                }
            }
        }
    }

    fun deleteProfileFromPhone(profileId: String) {
        viewModelScope.launch {
            val wasActive = _activeAccount.value?.id == profileId
            repository.accountManager.deleteAccount(profileId)
            refreshSavedAccounts()
            if (wasActive) {
                val next = _savedAccounts.value.firstOrNull()
                if (next != null) {
                    switchProfile(next.id)
                } else {
                    repository.clearAllData()
                    val blank = UserProfile()
                    _userProfile.value = blank
                    repository.saveUserProfile(blank)
                    _savedQrs.value = emptyList()
                    repository.saveSavedQrs(emptyList())
                    val reset = _appSettings.value.copy(setupCompleted = false)
                    _appSettings.value = reset
                    repository.saveAppSettings(reset)
                    _showSettingsSheet.value = false
                    _showSetupOverride.value = true
                }
            }
        }
    }

    fun deleteProfileBackupOnly(
        context: Context,
        profileId: String,
        accessToken: String? = null,
        onResolution: ((IntentSender) -> Unit)? = null
    ) {
        val runDelete: (String) -> Unit = { token ->
            cachedDriveToken = token
            _driveSyncState.update { it.copy(isBusy = true, lastError = null) }
            viewModelScope.launch {
                when (val res = GoogleDriveBackupHelper.deleteProfileBackup(token, profileId)) {
                    is DriveDeleteResult.Success -> {
                        repository.accountManager.clearProfileBackupMeta(profileId)
                        _driveRemoteBackups.update { list -> list.filterNot { it.profileId == profileId } }
                        refreshSavedAccounts()
                        _driveSyncState.update { it.copy(isBusy = false, lastError = null) }
                    }
                    is DriveDeleteResult.Error -> {
                        _driveSyncState.update { it.copy(isBusy = false, lastError = res.message) }
                    }
                }
            }
        }
        val token = accessToken?.takeIf { it.isNotBlank() } ?: cachedDriveToken
        if (!token.isNullOrBlank()) {
            runDelete(token)
        } else {
            authorizeGoogleDrive(context, { onResolution?.invoke(it) }, runDelete)
        }
    }

    fun deleteProfileEverywhere(
        context: Context,
        profileId: String,
        accessToken: String? = null,
        onResolution: ((IntentSender) -> Unit)? = null
    ) {
        val runDelete: (String) -> Unit = { token ->
            cachedDriveToken = token
            _driveSyncState.update { it.copy(isBusy = true, lastError = null) }
            viewModelScope.launch {
                when (val res = GoogleDriveBackupHelper.deleteProfileBackup(token, profileId)) {
                    is DriveDeleteResult.Success -> {
                        _driveRemoteBackups.update { list -> list.filterNot { it.profileId == profileId } }
                        _driveSyncState.update { it.copy(isBusy = false, lastError = null) }
                        deleteProfileFromPhone(profileId)
                    }
                    is DriveDeleteResult.Error -> {
                        _driveSyncState.update { it.copy(isBusy = false, lastError = res.message) }
                    }
                }
            }
        }
        val token = accessToken?.takeIf { it.isNotBlank() } ?: cachedDriveToken
        if (!token.isNullOrBlank()) {
            runDelete(token)
        } else {
            authorizeGoogleDrive(context, { onResolution?.invoke(it) }, runDelete)
        }
    }

    fun navigateBack(): Boolean {
        if (_showReceiptViewerModal.value) {
            _showReceiptViewerModal.value = false
            return true
        }
        if (_showSwitchPayeeSheet.value) {
            _showSwitchPayeeSheet.value = false
            return true
        }
        if (_showWalletSheet.value) {
            _showWalletSheet.value = false
            return true
        }
        if (_showSettingsSheet.value) {
            _showSettingsSheet.value = false
            return true
        }
        if (_showProfileSheet.value) {
            _showProfileSheet.value = false
            return true
        }
        if (_showNotificationsSheet.value) {
            _showNotificationsSheet.value = false
            return true
        }
        if (_showAddIndividualSheet.value) {
            _showAddIndividualSheet.value = false
            _editingContact.value = null
            return true
        }
        if (_showCreateGroupSheet.value) {
            _showCreateGroupSheet.value = false
            return true
        }
        if (_showSplitSelectModal.value) {
            _showSplitSelectModal.value = false
            return true
        }
        if (_showDeleteConfirm.value) {
            _showDeleteConfirm.value = false
            return true
        }
        if (_screenBackStack.isNotEmpty()) {
            if (_currentScreen.value == ScreenState.RECORD_CASH) {
                stopActiveVoiceIfNeeded()
                _editingTransactionId.value = null
            } else if (_currentScreen.value == ScreenState.ENTER_AMOUNT) {
                stopActiveVoiceIfNeeded()
            }
            _currentScreen.value = _screenBackStack.removeAt(_screenBackStack.lastIndex)
            return true
        }
        if (_currentScreen.value != ScreenState.HOME) {
            stopActiveVoiceIfNeeded()
            if (_currentScreen.value == ScreenState.RECORD_CASH) {
                _editingTransactionId.value = null
            }
            _currentScreen.value = ScreenState.HOME
            return true
        }
        return false
    }

    // Modal controls
    fun openSplitSelectModal() {
        _splitOriginScreen = if (_currentScreen.value == ScreenState.RECORD_CASH) {
            ScreenState.RECORD_CASH
        } else {
            ScreenState.ENTER_AMOUNT
        }
        _showSplitSelectModal.value = true
    }
    fun closeSplitSelectModal() { _showSplitSelectModal.value = false }

    fun openAddIndividualSheet(contactToEdit: ContactItem? = null) {
        _editingContact.value = contactToEdit
        _showAddIndividualSheet.value = true
    }
    fun closeAddIndividualSheet() {
        _showAddIndividualSheet.value = false
        _editingContact.value = null
    }

    fun openCreateGroupSheet() { _showCreateGroupSheet.value = true }
    fun closeCreateGroupSheet() { _showCreateGroupSheet.value = false }

    fun openProfileSheet() { _showProfileSheet.value = true }
    fun closeProfileSheet() { _showProfileSheet.value = false }

    fun openSettingsSheet() { _showSettingsSheet.value = true }
    fun closeSettingsSheet() { _showSettingsSheet.value = false }

    fun openSetup(startAtLogin: Boolean = false) {
        _showSettingsSheet.value = false
        _showProfileSheet.value = false
        _setupStartAtLogin.value = startAtLogin
        refreshSavedAccounts()
        _showSetupOverride.value = true
    }

    fun refreshSavedAccounts() {
        _savedAccounts.value = repository.accountManager.listAccounts()
        _activeAccount.value = repository.accountManager.getActiveAccount()
    }

    private fun scheduleOfflineBackup() {
        val activeId = _activeAccount.value?.id ?: return
        backupJob?.cancel()
        backupJob = viewModelScope.launch(Dispatchers.IO) {
            delay(400)
            repository.accountManager.saveSnapshot(activeId, repository.captureSnapshot())
            _savedAccounts.value = repository.accountManager.listAccounts()
            _activeAccount.value = repository.accountManager.getActiveAccount()
        }
    }

    private fun persistDriveState(state: DriveSyncState = _driveSyncState.value) {
        repository.saveDrivePrefs(
            connected = state.connected,
            autoBackup = state.autoBackup,
            lastSyncedAt = state.lastSyncedAt,
            lastBackupBytes = state.lastBackupBytes,
            connectedEmail = state.connectedEmail
        )
    }

    private fun scheduleDriveAutoBackup() {
        val appCtx = repository.appContext ?: return
        if (!_driveSyncState.value.connected || !_driveSyncState.value.autoBackup) return
        val activeAcc = _activeAccount.value
        if (activeAcc != null) {
            repository.accountManager.markProfileDirty(activeAcc.id)
            refreshSavedAccounts()
            if (!activeAcc.backupEnabled) return
        }
        driveAutoBackupJob?.cancel()
        driveAutoBackupJob = viewModelScope.launch(Dispatchers.IO) {
            delay(15_000L)
            if (!_driveSyncState.value.connected || !_driveSyncState.value.autoBackup || _driveSyncState.value.isBusy) {
                return@launch
            }
            // Silent check only — never pop consent UI automatically
            GoogleDriveBackupHelper.requestAuthorization(appCtx) { outcome ->
                if (outcome is DriveAuthOutcome.Authorized) {
                    cachedDriveToken = outcome.accessToken
                    performDriveUpload(outcome.accessToken, _activeAccount.value?.id, silent = true)
                }
            }
        }
    }

    fun authorizeGoogleDrive(
        context: Context,
        onResolution: (IntentSender) -> Unit,
        onAuthorized: (String) -> Unit
    ) {
        _driveSyncState.update { it.copy(isBusy = true, lastError = null) }
        GoogleDriveBackupHelper.requestAuthorization(context) { outcome ->
            when (outcome) {
                is DriveAuthOutcome.Authorized -> {
                    cachedDriveToken = outcome.accessToken
                    val updated = _driveSyncState.value.copy(
                        connected = true,
                        isBusy = false,
                        lastError = null
                    )
                    _driveSyncState.value = updated
                    persistDriveState(updated)
                    fetchAndSaveDriveEmail(outcome.accessToken)
                    onAuthorized(outcome.accessToken)
                }
                is DriveAuthOutcome.NeedsResolution -> {
                    _driveSyncState.update { it.copy(isBusy = false, lastError = null) }
                    onResolution(outcome.intentSender)
                }
                is DriveAuthOutcome.Error -> {
                    _driveSyncState.update { it.copy(isBusy = false, lastError = outcome.message) }
                }
            }
        }
    }

    fun handleDriveAuthResult(
        context: Context,
        data: Intent?,
        onAuthorized: (String) -> Unit
    ) {
        when (val outcome = GoogleDriveBackupHelper.parseAuthorizationResult(context, data)) {
            is DriveAuthOutcome.Authorized -> {
                cachedDriveToken = outcome.accessToken
                val updated = _driveSyncState.value.copy(
                    connected = true,
                    isBusy = false,
                    lastError = null
                )
                _driveSyncState.value = updated
                persistDriveState(updated)
                fetchAndSaveDriveEmail(outcome.accessToken)
                onAuthorized(outcome.accessToken)
            }
            is DriveAuthOutcome.NeedsResolution -> {
                _driveSyncState.update { it.copy(isBusy = false, lastError = "Additional authorization required") }
            }
            is DriveAuthOutcome.Error -> {
                _driveSyncState.update { it.copy(isBusy = false, lastError = outcome.message) }
            }
        }
    }

    private fun fetchAndSaveDriveEmail(accessToken: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val email = GoogleDriveBackupHelper.fetchConnectedEmail(accessToken)
            if (!email.isNullOrBlank()) {
                val updated = _driveSyncState.value.copy(connectedEmail = email)
                _driveSyncState.value = updated
                persistDriveState(updated)
            }
        }
    }

    /**
     * Silently refreshes the connected Gmail address on legacy installs where
     * `drive_connected == true` but `drive_connected_email` wasn't saved yet.
     */
    fun ensureDriveEmailLoaded(context: Context) {
        if (!_driveSyncState.value.connected || !_driveSyncState.value.connectedEmail.isNullOrBlank()) return
        val cached = cachedDriveToken
        if (!cached.isNullOrBlank()) {
            fetchAndSaveDriveEmail(cached)
            return
        }
        GoogleDriveBackupHelper.requestAuthorization(context) { outcome ->
            if (outcome is DriveAuthOutcome.Authorized) {
                cachedDriveToken = outcome.accessToken
                fetchAndSaveDriveEmail(outcome.accessToken)
            }
        }
    }

    /**
     * Connects Google Drive (or switches Gmail), checks for existing backups FIRST:
     * - If backups exist in Drive, shows Found Profiles choice (never overwrites/clobbers blindly).
     * - If no backups exist yet, uploads the active profile if its backup toggle is enabled.
     */
    fun connectDriveAndCheck(
        context: Context,
        accessToken: String? = null,
        onResolution: ((IntentSender) -> Unit)? = null
    ) {
        val runCheck: (String) -> Unit = { token ->
            cachedDriveToken = token
            fetchAndSaveDriveEmail(token)
            _driveSyncState.update { it.copy(connected = true, isBusy = true, lastError = null) }
            persistDriveState(_driveSyncState.value)
            viewModelScope.launch(Dispatchers.IO) {
                when (val listRes = GoogleDriveBackupHelper.listBackupProfiles(token)) {
                    is DriveListResult.Success -> {
                        if (listRes.files.isNotEmpty()) {
                            val infos = listRes.files.map { f ->
                                DriveBackupProfileInfo(
                                    profileId = f.profileId,
                                    name = f.displayName,
                                    entryCount = f.entryCount,
                                    modifiedAt = f.modifiedAt,
                                    fileId = f.fileId,
                                    appVersion = f.appVersion
                                )
                            }
                            _driveFoundProfiles.value = infos
                            _driveRemoteBackups.value = infos
                            _showDriveFoundProfilesDialog.value = true
                            _driveSyncState.update { it.copy(isBusy = false, lastError = null) }
                        } else {
                            // No existing backup on this Gmail — upload active profile cleanly if enabled
                            val active = _activeAccount.value
                            if (active == null || active.backupEnabled) {
                                performDriveUpload(token, active?.id, silent = false)
                            } else {
                                _driveSyncState.update { it.copy(isBusy = false, lastError = null) }
                            }
                        }
                    }
                    is DriveListResult.Error -> {
                        _driveSyncState.update { it.copy(isBusy = false, lastError = listRes.message) }
                    }
                }
            }
        }
        if (!accessToken.isNullOrBlank()) {
            runCheck(accessToken)
        } else {
            authorizeGoogleDrive(
                context = context,
                onResolution = { sender -> onResolution?.invoke(sender) },
                onAuthorized = runCheck
            )
        }
    }

    fun openDriveManageBackups(
        context: Context,
        accessToken: String? = null,
        onResolution: ((IntentSender) -> Unit)? = null
    ) {
        val runLoad: (String) -> Unit = { token ->
            cachedDriveToken = token
            _showDriveManageDialog.value = true
            _isLoadingRemoteBackups.value = true
            _driveSyncState.update { it.copy(lastError = null) }
            viewModelScope.launch(Dispatchers.IO) {
                when (val res = GoogleDriveBackupHelper.listBackupProfiles(token)) {
                    is DriveListResult.Success -> {
                        val infos = res.files.map { f ->
                            DriveBackupProfileInfo(
                                profileId = f.profileId,
                                name = f.displayName,
                                entryCount = f.entryCount,
                                modifiedAt = f.modifiedAt,
                                fileId = f.fileId,
                                appVersion = f.appVersion
                            )
                        }
                        _driveRemoteBackups.value = infos
                        _isLoadingRemoteBackups.value = false
                    }
                    is DriveListResult.Error -> {
                        _isLoadingRemoteBackups.value = false
                        _driveSyncState.update { it.copy(lastError = res.message) }
                    }
                }
            }
        }
        val token = accessToken?.takeIf { it.isNotBlank() } ?: cachedDriveToken
        if (!token.isNullOrBlank()) {
            runLoad(token)
        } else {
            authorizeGoogleDrive(context, { onResolution?.invoke(it) }, runLoad)
        }
    }

    fun closeDriveManageBackups() {
        _showDriveManageDialog.value = false
    }

    fun deleteSingleDriveBackup(
        context: Context,
        info: DriveBackupProfileInfo,
        accessToken: String? = null,
        onResolution: ((IntentSender) -> Unit)? = null
    ) {
        val runDelete: (String) -> Unit = { token ->
            cachedDriveToken = token
            _isLoadingRemoteBackups.value = true
            _driveSyncState.update { it.copy(isBusy = true, lastError = null) }
            viewModelScope.launch(Dispatchers.IO) {
                when (val res = GoogleDriveBackupHelper.deleteBackupFile(token, info.fileId, info.profileId)) {
                    is DriveDeleteResult.Success -> {
                        _driveRemoteBackups.update { list -> list.filterNot { it.fileId == info.fileId } }
                        _driveFoundProfiles.update { list -> list.filterNot { it.fileId == info.fileId } }
                        repository.accountManager.clearProfileBackupMeta(info.profileId)
                        refreshSavedAccounts()
                        _isLoadingRemoteBackups.value = false
                        _driveSyncState.update { it.copy(isBusy = false, lastError = null) }
                    }
                    is DriveDeleteResult.Error -> {
                        _isLoadingRemoteBackups.value = false
                        _driveSyncState.update { it.copy(isBusy = false, lastError = res.message) }
                    }
                }
            }
        }
        val token = accessToken?.takeIf { it.isNotBlank() } ?: cachedDriveToken
        if (!token.isNullOrBlank()) {
            runDelete(token)
        } else {
            authorizeGoogleDrive(context, { onResolution?.invoke(it) }, runDelete)
        }
    }

    fun restoreSingleDriveBackup(
        context: Context,
        info: DriveBackupProfileInfo,
        accessToken: String? = null,
        onResolution: ((IntentSender) -> Unit)? = null
    ) {
        val runRestore: (String) -> Unit = { token ->
            cachedDriveToken = token
            _showDriveManageDialog.value = false
            _driveFoundProfiles.value = listOf(info)
            performRestoreDriveList(token, replaceLocal = false)
        }
        val token = accessToken?.takeIf { it.isNotBlank() } ?: cachedDriveToken
        if (!token.isNullOrBlank()) {
            runRestore(token)
        } else {
            authorizeGoogleDrive(context, { onResolution?.invoke(it) }, runRestore)
        }
    }

    fun backupProfileToDrive(
        context: Context,
        profileId: String? = null,
        onResolution: ((IntentSender) -> Unit)? = null
    ) {
        val targetId = profileId ?: _activeAccount.value?.id
        val token = cachedDriveToken
        if (!token.isNullOrBlank()) {
            performDriveUpload(token, targetId, silent = false)
            return
        }
        authorizeGoogleDrive(
            context = context,
            onResolution = { sender -> onResolution?.invoke(sender) },
            onAuthorized = { freshToken -> performDriveUpload(freshToken, targetId, silent = false) }
        )
    }

    fun backupToDrive(
        context: Context,
        accessToken: String? = null,
        onResolution: ((IntentSender) -> Unit)? = null
    ) {
        val targetId = _activeAccount.value?.id
        if (!accessToken.isNullOrBlank()) {
            cachedDriveToken = accessToken
            performDriveUpload(accessToken, targetId, silent = false)
            return
        }
        authorizeGoogleDrive(
            context = context,
            onResolution = { sender -> onResolution?.invoke(sender) },
            onAuthorized = { token -> performDriveUpload(token, targetId, silent = false) }
        )
    }

    private fun performDriveUpload(accessToken: String, profileId: String?, silent: Boolean) {
        if (!silent) {
            _driveSyncState.update { it.copy(isBusy = true, lastError = null) }
        }
        viewModelScope.launch(Dispatchers.IO) {
            val activeId = _activeAccount.value?.id
            val resolvedId = profileId ?: activeId ?: "personal"
            val snapshot = if (profileId == null || profileId == activeId) {
                repository.captureSnapshot().also {
                    if (!activeId.isNullOrBlank()) repository.accountManager.saveSnapshot(activeId, it)
                }
            } else {
                repository.accountManager.loadSnapshot(profileId) ?: repository.captureSnapshot()
            }
            val json = repository.accountManager.exportSnapshotJson(snapshot)
            val result = GoogleDriveBackupHelper.uploadProfileBackup(
                accessToken = accessToken,
                profileId = resolvedId,
                profileName = snapshot.profile.name.ifBlank { "Personal" },
                entryCount = snapshot.transactions.size,
                appVersion = BuildConfig.VERSION_NAME,
                json = json
            )
            when (result) {
                is DriveUploadResult.Success -> {
                    repository.accountManager.markProfileBackedUp(resolvedId, result.syncedAt, BuildConfig.VERSION_NAME)
                    refreshSavedAccounts()
                    val updated = _driveSyncState.value.copy(
                        connected = true,
                        isBusy = false,
                        lastSyncedAt = result.syncedAt,
                        lastBackupBytes = result.bytes,
                        lastError = null
                    )
                    _driveSyncState.value = updated
                    persistDriveState(updated)
                }
                is DriveUploadResult.Error -> {
                    repository.accountManager.markProfileBackupFailed(resolvedId)
                    refreshSavedAccounts()
                    _driveSyncState.update {
                        it.copy(
                            isBusy = false,
                            lastError = if (silent) it.lastError else result.message
                        )
                    }
                }
            }
        }
    }

    fun refreshDriveFoundProfiles(
        context: Context,
        onResolution: ((IntentSender) -> Unit)? = null
    ) {
        val runList: (String) -> Unit = { token ->
            _driveSyncState.update { it.copy(isBusy = true, lastError = null) }
            viewModelScope.launch(Dispatchers.IO) {
                when (val res = GoogleDriveBackupHelper.listBackupProfiles(token)) {
                    is DriveListResult.Success -> {
                        val infos = res.files.map { f ->
                            DriveBackupProfileInfo(
                                profileId = f.profileId,
                                name = f.displayName,
                                entryCount = f.entryCount,
                                modifiedAt = f.modifiedAt,
                                fileId = f.fileId,
                                appVersion = f.appVersion
                            )
                        }
                        _driveFoundProfiles.value = infos
                        _showDriveFoundProfilesDialog.value = infos.isNotEmpty()
                        _driveSyncState.update {
                            it.copy(
                                isBusy = false,
                                lastError = if (infos.isEmpty()) "No PayDex backup found on Google Drive yet" else null
                            )
                        }
                    }
                    is DriveListResult.Error -> {
                        _driveSyncState.update { it.copy(isBusy = false, lastError = res.message) }
                    }
                }
            }
        }
        val token = cachedDriveToken
        if (!token.isNullOrBlank()) {
            runList(token)
        } else {
            authorizeGoogleDrive(context, { onResolution?.invoke(it) }, runList)
        }
    }

    fun restoreFromDrive(
        context: Context,
        accessToken: String? = null,
        onResolution: ((IntentSender) -> Unit)? = null
    ) {
        if (!accessToken.isNullOrBlank()) {
            cachedDriveToken = accessToken
            scanOrRestoreDrive(accessToken)
            return
        }
        authorizeGoogleDrive(
            context = context,
            onResolution = { sender -> onResolution?.invoke(sender) },
            onAuthorized = { token -> scanOrRestoreDrive(token) }
        )
    }

    private fun scanOrRestoreDrive(accessToken: String) {
        _driveSyncState.update { it.copy(isBusy = true, lastError = null) }
        viewModelScope.launch(Dispatchers.IO) {
            when (val listRes = GoogleDriveBackupHelper.listBackupProfiles(accessToken)) {
                is DriveListResult.Success -> {
                    if (listRes.files.isEmpty()) {
                        _driveSyncState.update {
                            it.copy(isBusy = false, lastError = "No PayDex backup found on Google Drive yet")
                        }
                        return@launch
                    }
                    val infos = listRes.files.map { f ->
                        DriveBackupProfileInfo(
                            profileId = f.profileId,
                            name = f.displayName,
                            entryCount = f.entryCount,
                            modifiedAt = f.modifiedAt,
                            fileId = f.fileId,
                            appVersion = f.appVersion
                        )
                    }
                    _driveFoundProfiles.value = infos
                    _showDriveFoundProfilesDialog.value = true
                    _driveSyncState.update { it.copy(isBusy = false, lastError = null) }
                }
                is DriveListResult.Error -> {
                    _driveSyncState.update { it.copy(isBusy = false, lastError = listRes.message) }
                }
            }
        }
    }

    fun restoreDriveProfilesKeepAlongside(
        context: Context,
        onResolution: ((IntentSender) -> Unit)? = null
    ) {
        val run: (String) -> Unit = { token -> performRestoreDriveList(token, replaceLocal = false) }
        val token = cachedDriveToken
        if (!token.isNullOrBlank()) run(token)
        else authorizeGoogleDrive(context, { onResolution?.invoke(it) }, run)
    }

    fun restoreDriveProfilesReplaceLocal(
        context: Context,
        onResolution: ((IntentSender) -> Unit)? = null
    ) {
        val run: (String) -> Unit = { token -> performRestoreDriveList(token, replaceLocal = true) }
        val token = cachedDriveToken
        if (!token.isNullOrBlank()) run(token)
        else authorizeGoogleDrive(context, { onResolution?.invoke(it) }, run)
    }

    fun leaveDriveProfilesInBackup() {
        _showDriveFoundProfilesDialog.value = false
    }

    private fun performRestoreDriveList(accessToken: String, replaceLocal: Boolean) {
        val foundList = _driveFoundProfiles.value
        if (foundList.isEmpty()) {
            _showDriveFoundProfilesDialog.value = false
            return
        }
        _showDriveFoundProfilesDialog.value = false
        _driveSyncState.update { it.copy(isBusy = true, lastError = null) }

        viewModelScope.launch {
            if (replaceLocal) {
                repository.accountManager.listAccounts().forEach {
                    repository.accountManager.deleteAccount(it.id)
                }
                repository.clearAllData()
            } else {
                // Save current local book first so nothing is lost
                val activeId = _activeAccount.value?.id
                if (!activeId.isNullOrBlank()) {
                    repository.accountManager.saveSnapshot(activeId, repository.captureSnapshot())
                }
            }

            val existingAccounts = repository.accountManager.listAccounts().associateBy { it.id }
            var totalBytes = 0L
            var lastRestoredId: String? = null

            for (info in foundList) {
                val dl = GoogleDriveBackupHelper.downloadFileById(accessToken, info.fileId)
                if (dl !is DriveDownloadResult.Success) continue
                val snap = repository.accountManager.importSnapshotJson(dl.json) ?: continue
                totalBytes += dl.bytes

                val localMatch = existingAccounts[info.profileId]
                val finalId: String
                val finalName: String
                if (!replaceLocal && localMatch != null && localMatch.hasUnsyncedChanges) {
                    // Never merge: preserve both by creating a clearly labeled copy
                    finalId = "${info.profileId}_drive_${System.currentTimeMillis()}"
                    finalName = "${snap.profile.name.ifBlank { info.name }} (copy from this phone)"
                } else {
                    finalId = info.profileId
                    finalName = snap.profile.name.ifBlank { info.name }
                }

                val savedBook = repository.accountManager.createProfileBook(
                    displayName = finalName,
                    phone = snap.profile.phone,
                    upiId = snap.profile.upiId,
                    defaultApp = snap.profile.defaultApp,
                    defaultAppPackage = snap.profile.defaultAppPackage,
                    appVersion = snap.appVersion.ifBlank { info.appVersion },
                    preferredId = finalId
                )
                repository.accountManager.saveSnapshot(
                    savedBook.id,
                    snap.copy(profile = snap.profile.copy(name = finalName))
                )
                repository.accountManager.markProfileBackedUp(
                    savedBook.id,
                    info.modifiedAt.takeIf { it > 0L } ?: System.currentTimeMillis(),
                    snap.appVersion.ifBlank { info.appVersion }
                )
                lastRestoredId = savedBook.id
            }

            if (lastRestoredId != null) {
                val activeSnap = repository.accountManager.loadSnapshot(lastRestoredId)
                if (activeSnap != null) {
                    repository.restoreSnapshot(activeSnap)
                    _userProfile.value = repository.loadUserProfile()
                    _appSettings.value = repository.loadAppSettings()
                    _customPaymentApps.value = repository.loadCustomPaymentApps()
                    _savedQrs.value = repository.loadSavedQrs()
                    _draftPayment.value = DraftPayment(
                        selectedApp = _userProfile.value.defaultApp,
                        selectedAppPackage = _userProfile.value.defaultAppPackage
                    )
                }
                repository.accountManager.setActiveAccountId(lastRestoredId)
                refreshSavedAccounts()
                _setupStartAtLogin.value = false
                _showSetupOverride.value = false
                _screenBackStack.clear()
                _currentScreen.value = ScreenState.HOME
                val updated = _driveSyncState.value.copy(
                    connected = true,
                    isBusy = false,
                    lastSyncedAt = System.currentTimeMillis(),
                    lastBackupBytes = totalBytes,
                    lastError = null
                )
                _driveSyncState.value = updated
                persistDriveState(updated)
            } else {
                _driveSyncState.update {
                    it.copy(isBusy = false, lastError = "Could not restore backup files from Drive")
                }
            }
        }
    }

    fun setDriveAutoBackup(enabled: Boolean) {
        val updated = _driveSyncState.value.copy(autoBackup = enabled)
        _driveSyncState.value = updated
        persistDriveState(updated)
        if (!enabled) {
            driveAutoBackupJob?.cancel()
        }
    }

    fun disconnectDrive() {
        driveAutoBackupJob?.cancel()
        cachedDriveToken = null
        val updated = _driveSyncState.value.copy(
            connected = false,
            connectedEmail = null,
            isBusy = false,
            lastError = null
        )
        _driveSyncState.value = updated
        persistDriveState(updated)
    }

    fun clearDriveError() {
        _driveSyncState.update { it.copy(lastError = null) }
    }

    fun createAccountAndCompleteSetup(
        name: String,
        identifier: String,
        upiId: String,
        defaultApp: String,
        pin: String,
        amoledMode: Boolean = _appSettings.value.amoledMode,
        defaultAppPackage: String? = _userProfile.value.defaultAppPackage,
        onError: (String) -> Unit = {}
    ) {
        when (val result = repository.accountManager.createAccount(
            displayName = name,
            identifier = identifier,
            upiId = upiId,
            defaultApp = defaultApp,
            pin = pin,
            defaultAppPackage = defaultAppPackage
        )) {
            is AccountAuthResult.Error -> onError(result.message)
            is AccountAuthResult.Success -> {
                val updatedProfile = _userProfile.value.copy(
                    name = result.account.displayName,
                    upiId = result.account.upiId,
                    defaultApp = result.account.defaultApp,
                    defaultAppPackage = result.account.defaultAppPackage
                )
                _userProfile.value = updatedProfile
                repository.saveUserProfile(updatedProfile)
                _draftPayment.update {
                    it.copy(
                        selectedApp = updatedProfile.defaultApp,
                        selectedAppPackage = updatedProfile.defaultAppPackage
                    )
                }
                val updatedSettings = _appSettings.value.copy(
                    amoledMode = amoledMode,
                    outlineMode = if (amoledMode) _appSettings.value.outlineMode else false,
                    setupCompleted = true
                )
                _appSettings.value = updatedSettings
                repository.saveAppSettings(updatedSettings)
                _activeAccount.value = result.account
                _savedAccounts.value = repository.accountManager.listAccounts()
                _setupStartAtLogin.value = false
                _showSetupOverride.value = false
                viewModelScope.launch(Dispatchers.IO) {
                    repository.accountManager.saveSnapshot(result.account.id, repository.captureSnapshot())
                    refreshSavedAccounts()
                }
            }
        }
    }

    fun signInAndRestoreAccount(
        identifier: String,
        pin: String,
        onError: (String) -> Unit = {}
    ) {
        when (val result = repository.accountManager.signIn(identifier, pin)) {
            is AccountAuthResult.Error -> onError(result.message)
            is AccountAuthResult.Success -> {
                viewModelScope.launch {
                    val snap = result.snapshot
                    if (snap != null) {
                        repository.restoreSnapshot(snap)
                        _userProfile.value = repository.loadUserProfile()
                        _appSettings.value = repository.loadAppSettings()
                        _customPaymentApps.value = repository.loadCustomPaymentApps()
                    } else {
                        val profile = UserProfile(
                            name = result.account.displayName,
                            upiId = result.account.upiId,
                            defaultApp = result.account.defaultApp,
                            defaultAppPackage = result.account.defaultAppPackage,
                            avatarUrl = result.account.avatarUrl
                        )
                        _userProfile.value = profile
                        repository.saveUserProfile(profile)
                        val updatedSettings = _appSettings.value.copy(setupCompleted = true)
                        _appSettings.value = updatedSettings
                        repository.saveAppSettings(updatedSettings)
                    }
                    _draftPayment.value = DraftPayment(
                        selectedApp = _userProfile.value.defaultApp,
                        selectedAppPackage = _userProfile.value.defaultAppPackage
                    )
                    _activeAccount.value = result.account
                    _savedAccounts.value = repository.accountManager.listAccounts()
                    _setupStartAtLogin.value = false
                    _showSetupOverride.value = false
                    _screenBackStack.clear()
                    _currentScreen.value = ScreenState.HOME
                }
            }
        }
    }

    fun logoutAndSaveOffline() {
        viewModelScope.launch {
            backupJob?.cancel()
            val activeId = _activeAccount.value?.id
            if (!activeId.isNullOrBlank()) {
                repository.accountManager.saveSnapshot(activeId, repository.captureSnapshot())
            }
            repository.accountManager.clearActiveSession()
            repository.clearAllData()
            val blankProfile = UserProfile()
            _userProfile.value = blankProfile
            repository.saveUserProfile(blankProfile)
            _customPaymentApps.value = emptyList()
            repository.saveCustomPaymentApps(emptyList())
            val resetSettings = _appSettings.value.copy(setupCompleted = false)
            _appSettings.value = resetSettings
            repository.saveAppSettings(resetSettings)
            _activeAccount.value = null
            _savedAccounts.value = repository.accountManager.listAccounts()
            _selectedTransactionId.value = null
            _selectedContactId.value = null
            _selectedGroupId.value = null
            _editingTransactionId.value = null
            _showSettingsSheet.value = false
            _showProfileSheet.value = false
            _draftPayment.value = DraftPayment()
            _screenBackStack.clear()
            _currentScreen.value = ScreenState.HOME
            _setupStartAtLogin.value = true
            _showSetupOverride.value = true
        }
    }

    fun exportBackupJson(context: Context) {
        viewModelScope.launch {
            val json = repository.accountManager.exportSnapshotJson(repository.captureSnapshot())
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_SUBJECT, "PayDex Offline Backup")
                putExtra(Intent.EXTRA_TEXT, json)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(Intent.createChooser(shareIntent, "Save Backup JSON"))
            } catch (_: Exception) {
                _snackbarMessage.value = "Could not share backup"
            }
        }
    }

    fun importBackupJson(rawJson: String) {
        val snap = repository.accountManager.importSnapshotJson(rawJson)
        if (snap == null) {
            _snackbarMessage.value = "Invalid backup file"
            return
        }
        viewModelScope.launch {
            repository.restoreSnapshot(snap)
            _userProfile.value = repository.loadUserProfile()
            _appSettings.value = repository.loadAppSettings()
            _customPaymentApps.value = repository.loadCustomPaymentApps()
            _draftPayment.value = DraftPayment(
                selectedApp = _userProfile.value.defaultApp,
                selectedAppPackage = _userProfile.value.defaultAppPackage
            )
            scheduleOfflineBackup()
            _showSettingsSheet.value = false
            _showSetupOverride.value = false
        }
    }

    fun completeSetup(
        name: String,
        upiId: String,
        defaultApp: String,
        defaultAppPackage: String? = _userProfile.value.defaultAppPackage,
        phone: String = _userProfile.value.phone
    ) {
        val cleanName = name.trim().ifBlank { "Personal" }
        val updatedProfile = _userProfile.value.copy(
            name = cleanName,
            phone = phone.trim(),
            upiId = upiId.trim(),
            defaultApp = defaultApp.ifBlank { "GPay" },
            defaultAppPackage = defaultAppPackage?.takeIf { it.isNotBlank() }
        )
        _userProfile.value = updatedProfile
        repository.saveUserProfile(updatedProfile)
        if (_activeAccount.value == null) {
            val book = repository.accountManager.createProfileBook(
                displayName = cleanName,
                phone = updatedProfile.phone,
                upiId = updatedProfile.upiId,
                defaultApp = updatedProfile.defaultApp,
                defaultAppPackage = updatedProfile.defaultAppPackage,
                appVersion = BuildConfig.VERSION_NAME
            )
            _activeAccount.value = book
            _savedAccounts.value = repository.accountManager.listAccounts()
        }
        _draftPayment.update {
            it.copy(
                selectedApp = updatedProfile.defaultApp,
                selectedAppPackage = updatedProfile.defaultAppPackage
            )
        }
        val updatedSettings = _appSettings.value.copy(setupCompleted = true)
        _appSettings.value = updatedSettings
        repository.saveAppSettings(updatedSettings)
        _setupStartAtLogin.value = false
        _showSetupOverride.value = false
        scheduleOfflineBackup()
    }

    fun skipSetup() {
        val updatedSettings = _appSettings.value.copy(setupCompleted = true)
        _appSettings.value = updatedSettings
        repository.saveAppSettings(updatedSettings)
        _setupStartAtLogin.value = false
        _showSetupOverride.value = false
    }

    fun updateAmoledMode(enabled: Boolean) {
        val updated = _appSettings.value.copy(
            amoledMode = enabled,
            outlineMode = if (enabled) _appSettings.value.outlineMode else false
        )
        _appSettings.value = updated
        repository.saveAppSettings(updated)
        scheduleOfflineBackup()
    }

    fun updateOutlineMode(enabled: Boolean) {
        val updated = _appSettings.value.copy(outlineMode = enabled)
        _appSettings.value = updated
        repository.saveAppSettings(updated)
        scheduleOfflineBackup()
    }

    fun updateAutoLearnQrNames(enabled: Boolean) {
        val updated = _appSettings.value.copy(autoLearnQrNames = enabled)
        _appSettings.value = updated
        repository.saveAppSettings(updated)
        scheduleOfflineBackup()
    }

    fun updateHapticsEnabled(enabled: Boolean) {
        val updated = _appSettings.value.copy(hapticsEnabled = enabled)
        _appSettings.value = updated
        repository.saveAppSettings(updated)
        scheduleOfflineBackup()
    }

    fun updateGlassStrength(value: Float) {
        val clamped = value.coerceIn(0f, 1f)
        val updated = _appSettings.value.copy(glassStrength = clamped)
        _appSettings.value = updated
        repository.saveAppSettings(updated)
        scheduleOfflineBackup()
    }

    fun exportCsv(context: Context) {
        val list = allTransactions.value
        if (list.isEmpty()) {
            _snackbarMessage.value = "No entries to export"
            return
        }
        val csv = repository.buildTransactionsCsv(list)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_SUBJECT, "PayDex Export")
            putExtra(Intent.EXTRA_TEXT, csv)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(Intent.createChooser(shareIntent, "Export CSV"))
        } catch (_: Exception) {
            _snackbarMessage.value = "Could not share export"
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.clearAllData()
            _selectedTransactionId.value = null
            _selectedContactId.value = null
            _selectedGroupId.value = null
            _editingTransactionId.value = null
            _showSettingsSheet.value = false
            _draftPayment.value = DraftPayment(
                selectedApp = _userProfile.value.defaultApp,
                selectedAppPackage = _userProfile.value.defaultAppPackage
            )
            scheduleOfflineBackup()
            _currentScreen.value = ScreenState.HOME
            _screenBackStack.clear()
        }
    }

    fun openNotificationsSheet() { _showNotificationsSheet.value = true }
    fun closeNotificationsSheet() { _showNotificationsSheet.value = false }

    fun openSwitchPayeeSheet() { _showSwitchPayeeSheet.value = true }
    fun closeSwitchPayeeSheet() { _showSwitchPayeeSheet.value = false }

    fun openReceiptViewerModal() { _showReceiptViewerModal.value = true }
    fun closeReceiptViewerModal() { _showReceiptViewerModal.value = false }

    fun updateUserProfile(
        name: String,
        upiId: String,
        defaultApp: String,
        defaultAppPackage: String? = _userProfile.value.defaultAppPackage,
        avatarUrl: String? = _userProfile.value.avatarUrl,
        phone: String = _userProfile.value.phone,
        closeSheet: Boolean = true
    ) {
        val updated = _userProfile.value.copy(
            name = name.trim(),
            phone = phone.trim(),
            upiId = upiId.trim(),
            defaultApp = defaultApp.ifBlank { "GPay" },
            defaultAppPackage = defaultAppPackage?.takeIf { it.isNotBlank() },
            avatarUrl = avatarUrl?.takeIf { it.isNotBlank() }
        )
        _userProfile.value = updated
        repository.saveUserProfile(updated)
        _draftPayment.update {
            it.copy(
                selectedApp = updated.defaultApp,
                selectedAppPackage = updated.defaultAppPackage
            )
        }
        _activeAccount.value?.let { acc ->
            repository.accountManager.updateProfileBook(
                acc.copy(
                    displayName = updated.name.ifBlank { acc.displayName },
                    phone = updated.phone,
                    upiId = updated.upiId,
                    defaultApp = updated.defaultApp,
                    defaultAppPackage = updated.defaultAppPackage,
                    avatarUrl = updated.avatarUrl
                )
            )
            refreshSavedAccounts()
        }
        if (closeSheet) _showProfileSheet.value = false
        scheduleOfflineBackup()
    }

    fun setUserPresetAvatar(presetSpec: String) {
        val previousUrl = _userProfile.value.avatarUrl
        val updated = _userProfile.value.copy(avatarUrl = presetSpec)
        _userProfile.value = updated
        repository.saveUserProfile(updated)
        scheduleOfflineBackup()
        scheduleDriveAutoBackup()
        // Clean up any prior local photo file so storage stays tidy
        if (!previousUrl.isNullOrBlank() && !previousUrl.startsWith("preset:")) {
            viewModelScope.launch(Dispatchers.IO) {
                try {
                    val prevPath = Uri.parse(previousUrl).path
                    if (prevPath != null && prevPath.contains("/avatars/")) {
                        File(prevPath).delete()
                    }
                } catch (_: Exception) { }
            }
        }
    }

    fun updateUserAvatar(context: Context, sourceUriString: String) {
        val appCtx = context.applicationContext
        val rawId = _activeAccount.value?.id?.takeIf { it.isNotBlank() } ?: "default"
        val safeId = rawId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val previousUrl = _userProfile.value.avatarUrl

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val avatarsDir = File(appCtx.filesDir, "avatars").apply {
                    if (!exists()) mkdirs()
                }
                val destFile = File(avatarsDir, "profile_${safeId}_${System.currentTimeMillis()}.jpg")
                val sourceUri = Uri.parse(sourceUriString)
                val inputStream = appCtx.contentResolver.openInputStream(sourceUri)
                    ?: sourceUri.path?.let { File(it).takeIf(File::exists)?.inputStream() }

                if (inputStream == null) {
                    _snackbarMessage.value = "Could not load selected photo"
                    return@launch
                }

                inputStream.use { input ->
                    destFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }

                // Clean up older avatar files for this account so disk stays tidy
                avatarsDir.listFiles()?.forEach { file ->
                    if (file.absolutePath != destFile.absolutePath && file.name.startsWith("profile_${safeId}")) {
                        file.delete()
                    }
                }
                previousUrl?.let { prev ->
                    val prevPath = Uri.parse(prev).path
                    if (prevPath != null && prevPath != destFile.absolutePath && prevPath.contains("/avatars/")) {
                        File(prevPath).delete()
                    }
                }

                val persistedUri = Uri.fromFile(destFile).toString()
                val updated = _userProfile.value.copy(avatarUrl = persistedUri)
                _userProfile.value = updated
                repository.saveUserProfile(updated)
                scheduleOfflineBackup()
            } catch (_: Exception) {
                _snackbarMessage.value = "Could not save photo"
            }
        }
    }

    fun removeUserAvatar() {
        val previousUrl = _userProfile.value.avatarUrl
        viewModelScope.launch(Dispatchers.IO) {
            previousUrl?.let { prev ->
                val prevPath = Uri.parse(prev).path
                if (prevPath != null && prevPath.contains("/avatars/")) {
                    File(prevPath).delete()
                }
            }
            val updated = _userProfile.value.copy(avatarUrl = null)
            _userProfile.value = updated
            repository.saveUserProfile(updated)
            scheduleOfflineBackup()
        }
    }

    fun addCustomPaymentApp(appName: String) {
        val clean = appName.trim()
        if (clean.isNotEmpty()) {
            val current = _customPaymentApps.value
            if (!current.contains(clean)) {
                val updated = current + clean
                _customPaymentApps.value = updated
                repository.saveCustomPaymentApps(updated)
                scheduleOfflineBackup()
            }
            selectPaymentApp(clean)
        }
    }

    fun openDeleteConfirm() { _showDeleteConfirm.value = true }
    fun closeDeleteConfirm() { _showDeleteConfirm.value = false }

    fun dismissPaymentSuccess() {
        _showPaymentSuccess.value = false
        _lastIndexedSnapshot.value = null
        _currentScreen.value = ScreenState.PAYMENT_DETAIL
    }

    fun dismissPaymentSuccessToHome() {
        _showPaymentSuccess.value = false
        _lastIndexedSnapshot.value = null
        _draftPayment.value = DraftPayment(
            selectedApp = _userProfile.value.defaultApp,
            selectedAppPackage = _userProfile.value.defaultAppPackage
        )
        _screenBackStack.clear()
        _currentScreen.value = ScreenState.HOME
    }

    fun deleteIndexedTransactionFromSuccess() {
        val txId = _selectedTransactionId.value
        viewModelScope.launch {
            if (txId != null) {
                repository.deleteTransaction(txId)
            }
            _showPaymentSuccess.value = false
            _lastIndexedSnapshot.value = null
            _selectedTransactionId.value = null
            _draftPayment.value = DraftPayment(
                selectedApp = _userProfile.value.defaultApp,
                selectedAppPackage = _userProfile.value.defaultAppPackage
            )
            _screenBackStack.clear()
            _currentScreen.value = ScreenState.HOME
        }
    }

    fun clearSnackbar() { _snackbarMessage.value = null }

    fun showToastMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    // Category Filter on Journal
    fun toggleCategoryFilter(category: String?) {
        if (activeCategoryFilter.value.equals(category, ignoreCase = true)) {
            activeCategoryFilter.value = null
        } else {
            activeCategoryFilter.value = category
        }
    }

    // Dynamic Contact & Group Persistence in Room
    fun addOrUpdateContact(name: String, upiId: String, phone: String, colorHex: String) {
        val editing = _editingContact.value
        val id = editing?.id ?: "c_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        val initials = name.split(" ")
            .mapNotNull { it.firstOrNull()?.toString() }
            .take(2)
            .joinToString("")
            .uppercase()

        val formattedUpi = if (upiId.contains("@")) upiId else "${upiId.lowercase().replace(" ", "")}@upi"
        val entity = ContactEntity(
            id = id,
            name = name.trim(),
            upiId = formattedUpi,
            phone = phone.trim(),
            avatarUrl = editing?.avatarUrl,
            initials = if (initials.isNotBlank()) initials else name.take(2).uppercase(),
            colorHex = colorHex.ifBlank { "#7B5CF5" }
        )

        viewModelScope.launch {
            repository.insertContact(entity)
            _showAddIndividualSheet.value = false
            _editingContact.value = null
        }
    }

    fun deleteContact(contactId: String) {
        viewModelScope.launch {
            repository.deleteContactById(contactId)
            if (_currentScreen.value == ScreenState.PERSON_DETAIL) {
                navigateBack()
            }
        }
    }

    fun createGroup(name: String, colorHex: String, memberIds: List<String>) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) {
            _snackbarMessage.value = "Please enter a group name"
            return
        }
        val newId = "g_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        val finalIds = if (memberIds.isEmpty()) {
            customContacts.value.take(3).map { it.id }
        } else {
            memberIds
        }

        val groupEntity = GroupEntity(
            id = newId,
            name = trimmed,
            memberIdsCsv = finalIds.joinToString(","),
            colorHex = colorHex.ifBlank { "#7B5CF5" }
        )

        viewModelScope.launch {
            repository.insertGroup(groupEntity)
            _showCreateGroupSheet.value = false
        }
    }

    fun updateGroupMembers(groupId: String, newMemberIds: List<String>) {
        if (newMemberIds.isEmpty()) {
            _snackbarMessage.value = "Select at least 1 member for the group"
            return
        }
        val existing = customGroups.value.find { it.id == groupId } ?: return
        viewModelScope.launch {
            repository.updateGroup(
                GroupEntity(
                    id = existing.id,
                    name = existing.name,
                    memberIdsCsv = newMemberIds.joinToString(","),
                    colorHex = existing.colorHex
                )
            )
        }
    }

    fun deleteGroup(groupId: String) {
        viewModelScope.launch {
            repository.deleteGroupById(groupId)
            if (_currentScreen.value == ScreenState.GROUP_DETAIL) {
                navigateBack()
            }
        }
    }

    // Direct actions on contacts
    fun initiatePayToContact(contact: ContactItem, suggestedAmount: String = "") {
        _draftPayment.update {
            it.copy(
                payeeName = contact.name,
                payeeUpiId = contact.upiId,
                amountText = suggestedAmount,
                isSplit = false,
                groupId = null
            )
        }
        navigateTo(ScreenState.ENTER_AMOUNT)
    }

    fun setDraftPayee(name: String, upiId: String) {
        val cleanName = name.trim().ifBlank { "Payee" }
        val cleanUpi = upiId.trim()
        val finalUpi = when {
            cleanUpi.contains("@") -> cleanUpi
            cleanUpi.isNotBlank() -> "${cleanUpi.lowercase().replace(" ", "")}@upi"
            else -> ""
        }
        _draftPayment.update {
            it.copy(
                payeeName = cleanName,
                payeeUpiId = finalUpi
            )
        }
        _showSwitchPayeeSheet.value = false
        if (_currentScreen.value == ScreenState.SCANNER) {
            routeBackFromScanner()
        } else if (_currentScreen.value != ScreenState.ENTER_AMOUNT &&
            _currentScreen.value != ScreenState.RECORD_CASH
        ) {
            navigateTo(ScreenState.ENTER_AMOUNT)
        }
    }

    private fun routeBackFromScanner() {
        val target = _scannerOriginScreen
        val existingIdx = _screenBackStack.lastIndexOf(target)
        if (existingIdx >= 0) {
            while (_screenBackStack.size > existingIdx) {
                _screenBackStack.removeAt(_screenBackStack.lastIndex)
            }
            _currentScreen.value = target
        } else {
            _currentScreen.value = target
        }
    }

    fun initiateSplitWithContact(contact: ContactItem) {
        _splitOriginScreen = ScreenState.ENTER_AMOUNT
        val participants = listOf(
            ParticipantShare(contact = contact, shareAmount = 0.0),
            ParticipantShare(
                contact = ContactItem("you", "You", _userProfile.value.upiId, "", null, "Y", "#2B9BE8"),
                shareAmount = 0.0,
                isCurrentUser = true,
                isSettled = true
            )
        )
        _draftPayment.update {
            it.copy(
                payeeName = contact.name,
                payeeUpiId = contact.upiId,
                isSplit = true,
                participants = participants,
                groupId = null
            )
        }
        recalculateSplits()
        navigateTo(ScreenState.SPLIT_PAYMENT)
    }

    // Scanner with auto-learning from saved contacts, past transactions, and device phonebook
    fun onQrScanned(
        payeeName: String,
        upiId: String,
        suggestedAmount: String = "",
        suggestedNote: String = "",
        deviceContactName: String? = null
    ) {
        val cleanUpi = upiId.trim()
        val qrHasRealName = !com.example.util.UpiQrParser.isGenericPayeeName(payeeName)
        val autoLearn = _appSettings.value.autoLearnQrNames
        val matchedContact = if (autoLearn) customContacts.value.find {
            it.upiId.equals(cleanUpi, ignoreCase = true)
        } else null
        val learnedTxName = if (autoLearn) allTransactions.value
            .sortedByDescending { it.timestamp }
            .firstOrNull { tx ->
                tx.payeeUpiId.equals(cleanUpi, ignoreCase = true) &&
                    !com.example.util.UpiQrParser.isGenericPayeeName(tx.payeeName)
            }?.payeeName?.trim() else null
        val cleanDeviceContact = deviceContactName?.trim()?.takeIf { it.isNotBlank() }

        val resolvedName = when {
            matchedContact != null && !com.example.util.UpiQrParser.isGenericPayeeName(matchedContact.name) ->
                matchedContact.name
            !learnedTxName.isNullOrBlank() ->
                learnedTxName
            !cleanDeviceContact.isNullOrBlank() ->
                cleanDeviceContact
            qrHasRealName ->
                payeeName.trim()
            else ->
                ""
        }

        val cleanNote = if (com.example.util.UpiQrParser.isGenericNote(suggestedNote)) "" else suggestedNote.trim()
        val returningToRecordCash = _scannerOriginScreen == ScreenState.RECORD_CASH

        _draftPayment.update { current ->
            current.copy(
                payeeName = resolvedName,
                payeeUpiId = cleanUpi,
                amountText = when {
                    suggestedAmount.isNotBlank() -> suggestedAmount
                    returningToRecordCash -> current.amountText
                    else -> ""
                },
                note = when {
                    cleanNote.isNotBlank() -> cleanNote
                    returningToRecordCash -> current.note
                    else -> ""
                },
                isSplit = if (returningToRecordCash) current.isSplit else false
            )
        }
        routeBackFromScanner()
    }

    fun updateDraftLocationWithCoords(location: String, latitude: Double?, longitude: Double?) {
        _draftPayment.update {
            it.copy(
                location = location.trim(),
                latitude = latitude,
                longitude = longitude
            )
        }
    }

    fun updateRecordCashTimestamp(timestamp: Long) {
        recordCashTimestamp.value = timestamp
    }

    fun openRecordCashScreen() {
        _editingTransactionId.value = null
        recordCashTimestamp.value = System.currentTimeMillis()
        recordCashStatus.value = "PAID"
        _draftPayment.value = DraftPayment(
            payeeName = "",
            payeeUpiId = "",
            amountText = "",
            note = "",
            category = "Food & Drink",
            location = "",
            selectedApp = _userProfile.value.defaultApp,
            selectedAppPackage = _userProfile.value.defaultAppPackage,
            isSplit = false,
            groupId = null
        )
        navigateTo(ScreenState.RECORD_CASH)
    }

    fun openEditInRecordCash(tx: TransactionEntity?) {
        if (tx == null) return
        _editingTransactionId.value = tx.id
        recordCashTimestamp.value = tx.timestamp
        recordCashStatus.value = when {
            tx.transactionType == "SPLIT" -> "PAID"
            !tx.isSettled && tx.isOwedToUser -> "OWED_TO_YOU"
            !tx.isSettled && !tx.isOwedToUser -> "YOU_OWE"
            else -> "PAID"
        }
        val df = DecimalFormat("#.##")
        val existingParticipants = if (tx.transactionType == "SPLIT") {
            allSplitShares.value.filter { it.transactionId == tx.id }.map { share ->
                val matchedContact = customContacts.value.find {
                    it.id == share.participantId || it.name.equals(share.participantName, ignoreCase = true)
                } ?: ContactItem(
                    id = share.participantId.ifBlank { "p_${share.id}" },
                    name = share.participantName,
                    upiId = share.participantUpiId,
                    phone = "",
                    avatarUrl = share.participantAvatarUrl,
                    colorHex = "#7B5CF5"
                )
                val pct = if (tx.amount > 0) (share.shareAmount / tx.amount) * 100.0 else 0.0
                ParticipantShare(
                    contact = matchedContact,
                    shareAmount = share.shareAmount,
                    percent = pct,
                    isCurrentUser = share.isCurrentUser,
                    isSettled = share.isSettled
                )
            }
        } else {
            emptyList()
        }
        val isUnequalSplit = existingParticipants.size >= 2 &&
            existingParticipants.zipWithNext().any { (a, b) -> kotlin.math.abs(a.shareAmount - b.shareAmount) > 0.5 }
        _draftPayment.value = DraftPayment(
            payeeName = tx.payeeName,
            payeeUpiId = tx.payeeUpiId,
            amountText = df.format(tx.amount),
            note = tx.note,
            hasVoiceNote = tx.hasVoiceNote,
            voiceDurationSec = tx.voiceNoteDurationSec,
            voiceFilePath = tx.voiceFilePath,
            isRecordingVoice = false,
            isPlayingVoice = false,
            receiptUri = tx.receiptUri,
            selectedApp = tx.paymentApp,
            isSplit = tx.transactionType == "SPLIT",
            splitMode = if (isUnequalSplit) SplitMode.PERCENT else SplitMode.EQUAL,
            participants = existingParticipants,
            category = tx.category,
            location = tx.location,
            latitude = tx.latitude,
            longitude = tx.longitude,
            groupId = tx.groupId
        )
        navigateTo(ScreenState.RECORD_CASH)
    }

    fun clearEditingTransaction() {
        _editingTransactionId.value = null
    }

    fun updateExistingTransaction(
        amount: Double,
        payeeName: String,
        category: String,
        note: String,
        location: String,
        timestamp: Long,
        receiptUri: String?,
        paymentApp: String
    ) {
        val id = _editingTransactionId.value ?: return
        val existingTx = allTransactions.value.find { it.id == id } ?: return
        val draft = _draftPayment.value
        val finalPayee = payeeName.ifBlank { existingTx.payeeName }
        val finalTitle = if (existingTx.payeeName.equals(existingTx.title, ignoreCase = true) || existingTx.title.isBlank()) {
            finalPayee
        } else {
            existingTx.title
        }

        val status = recordCashStatus.value
        val (txType, isOwed, isSettled) = when {
            draft.isSplit -> {
                val allOthersSettled = draft.participants.filter { !it.isCurrentUser }.let {
                    it.isNotEmpty() && it.all { p -> p.isSettled }
                }
                Triple("SPLIT", true, allOthersSettled)
            }
            status == "OWED_TO_YOU" -> Triple("PENDING", true, false)
            status == "YOU_OWE" -> Triple("PENDING", false, false)
            else -> Triple("SOLO", false, true)
        }

        viewModelScope.launch {
            val updatedTx = existingTx.copy(
                title = finalTitle,
                payeeName = finalPayee,
                payeeUpiId = if (draft.payeeUpiId.isNotBlank()) draft.payeeUpiId else existingTx.payeeUpiId,
                amount = amount,
                timestamp = timestamp,
                paymentApp = paymentApp,
                category = category,
                location = location.ifBlank { existingTx.location },
                latitude = draft.latitude ?: existingTx.latitude,
                longitude = draft.longitude ?: existingTx.longitude,
                note = note,
                hasVoiceNote = draft.hasVoiceNote,
                voiceNoteDurationSec = if (draft.hasVoiceNote) draft.voiceDurationSec else 0,
                voiceFilePath = if (draft.hasVoiceNote) draft.voiceFilePath else null,
                receiptUri = receiptUri,
                transactionType = txType,
                isOwedToUser = isOwed,
                isSettled = isSettled,
                groupId = if (draft.isSplit) draft.groupId else existingTx.groupId
            )
            repository.updateTransaction(updatedTx)

            if (draft.isSplit && draft.participants.isNotEmpty()) {
                repository.deleteSplitSharesForTransaction(id)
                val shares = draft.participants.filter { it.isIncluded || it.isCurrentUser }.map { p ->
                    SplitShareEntity(
                        transactionId = id,
                        participantId = p.contact.id,
                        participantName = p.contact.name,
                        participantUpiId = p.contact.upiId,
                        participantAvatarUrl = p.contact.avatarUrl,
                        shareAmount = p.shareAmount,
                        isSettled = p.isCurrentUser || p.isSettled,
                        isCurrentUser = p.isCurrentUser
                    )
                }
                repository.insertSplitShares(shares)
            } else if (!draft.isSplit) {
                repository.deleteSplitSharesForTransaction(id)
            }

            _selectedTransactionId.value = id
            _editingTransactionId.value = null
            navigateBack()
        }
    }

    // Draft Payment modifications
    fun updateDraftAmount(newAmount: String) {
        val sanitized = newAmount.filter { it.isDigit() || it == '.' }
        _draftPayment.update { it.copy(amountText = sanitized) }
        recalculateSplits()
    }

    fun updateDraftNote(note: String) {
        _draftPayment.update { it.copy(note = note) }
    }

    fun updateDraftCategory(category: String) {
        _draftPayment.update { it.copy(category = category) }
    }

    fun updateDraftLocation(location: String) {
        _draftPayment.update { it.copy(location = location) }
    }

    private var recorderManager: AudioRecorderManager? = null

    private fun getRecorderManager(context: Context): AudioRecorderManager {
        return recorderManager ?: AudioRecorderManager(context.applicationContext).also {
            recorderManager = it
        }
    }

    // Real Microphone Voice Note Recording via MediaRecorder
    fun startRecordingVoiceNote(context: Context) {
        val manager = getRecorderManager(context)
        val started = manager.startRecording()
        if (started) {
            _draftPayment.update {
                it.copy(
                    isRecordingVoice = true,
                    hasVoiceNote = false,
                    voiceDurationSec = 0,
                    voiceFilePath = null,
                    isPlayingVoice = false
                )
            }
            voiceTimerJob?.cancel()
            voiceTimerJob = viewModelScope.launch {
                manager.recordingDurationSec.collect { sec ->
                    _draftPayment.update { it.copy(voiceDurationSec = sec) }
                }
            }
        } else {
            _snackbarMessage.value = "Could not access microphone"
        }
    }

    fun stopRecordingVoiceNote(context: Context) {
        val manager = getRecorderManager(context)
        voiceTimerJob?.cancel()
        val result = manager.stopRecording()
        if (result != null) {
            val (path, durationSec) = result
            _draftPayment.update {
                it.copy(
                    isRecordingVoice = false,
                    hasVoiceNote = true,
                    voiceDurationSec = durationSec,
                    voiceFilePath = path,
                    isPlayingVoice = false
                )
            }
        } else {
            _draftPayment.update {
                it.copy(
                    isRecordingVoice = false,
                    hasVoiceNote = false,
                    voiceDurationSec = 0,
                    voiceFilePath = null
                )
            }
        }
    }

    fun deleteDraftVoiceNote() {
        recorderManager?.stopPlayback()
        recorderManager?.cancelRecording()
        voiceTimerJob?.cancel()
        voicePlaybackJob?.cancel()
        _draftPayment.update {
            it.copy(
                hasVoiceNote = false,
                isRecordingVoice = false,
                isPlayingVoice = false,
                voiceDurationSec = 0,
                voiceFilePath = null
            )
        }
    }

    // Real Audio Playback via MediaPlayer
    fun toggleVoicePlayback(context: Context) {
        val current = _draftPayment.value
        if (!current.hasVoiceNote) return
        val manager = getRecorderManager(context)
        val filePath = current.voiceFilePath
            ?: AudioRecorderHelper.getOrCreateSampleAudioFile(context)

        if (current.isPlayingVoice) {
            manager.pausePlayback()
            _draftPayment.update { it.copy(isPlayingVoice = false) }
        } else {
            val played = manager.playAudio(filePath, current.voiceDurationSec) {
                _draftPayment.update { it.copy(isPlayingVoice = false) }
            }
            if (played) {
                _draftPayment.update { it.copy(isPlayingVoice = true) }
            }
        }
    }

    fun toggleVoiceNote(context: Context? = null) {
        val ctx = context ?: repository.appContext
        if (ctx == null) return
        val current = _draftPayment.value
        if (current.isRecordingVoice) {
            stopRecordingVoiceNote(ctx)
        } else if (!current.hasVoiceNote) {
            startRecordingVoiceNote(ctx)
        } else {
            toggleVoicePlayback(ctx)
        }
    }

    fun attachReceipt(uri: String?) {
        if (uri != null) {
            _draftPayment.update { it.copy(receiptUri = uri) }
        }
    }

    fun removeDraftReceipt() {
        _draftPayment.update { it.copy(receiptUri = null) }
    }

    fun selectPaymentApp(appName: String, packageName: String? = null) {
        _draftPayment.update {
            it.copy(
                selectedApp = appName,
                selectedAppPackage = packageName
            )
        }
    }

    // Split setup
    fun selectGroupForSplit(group: GroupItem, memberIdsToInclude: Set<String>? = null) {
        closeSplitSelectModal()
        if (_currentScreen.value == ScreenState.GROUPS || _currentScreen.value == ScreenState.GROUP_DETAIL) {
            _splitOriginScreen = ScreenState.ENTER_AMOUNT
        }
        val membersToUse = if (memberIdsToInclude != null) {
            group.members.filter { memberIdsToInclude.contains(it.id) }
        } else {
            group.members
        }
        if (membersToUse.isEmpty()) {
            _snackbarMessage.value = "Select at least 1 group member to split with"
            return
        }
        val participants = mutableListOf<ParticipantShare>()
        membersToUse.forEach { contact ->
            participants.add(ParticipantShare(contact = contact, shareAmount = 0.0))
        }
        val youContact = ContactItem("you", "You", _userProfile.value.upiId, "", null, "Y", "#2B9BE8")
        participants.add(ParticipantShare(contact = youContact, shareAmount = 0.0, isCurrentUser = true, isSettled = true))

        _draftPayment.update {
            it.copy(
                payeeName = if (it.payeeName.isBlank() || it.payeeName.endsWith("Split")) "Merchant" else it.payeeName,
                payeeUpiId = if (it.payeeUpiId.isBlank() || it.payeeUpiId.contains("@group")) "upi@merchant" else it.payeeUpiId,
                isSplit = true,
                participants = participants,
                groupId = group.id
            )
        }
        recalculateSplits()
        navigateTo(ScreenState.SPLIT_PAYMENT)
    }

    fun removeParticipantFromSplit(index: Int) {
        val current = _draftPayment.value.participants.toMutableList()
        if (index in current.indices && !current[index].isCurrentUser) {
            current.removeAt(index)
            _draftPayment.update { it.copy(participants = current) }
            recalculateSplits()
        }
    }

    /**
     * GPay-style include/exclude toggle: "You" is always locked included and
     * toggling anyone else immediately auto-adjusts remaining shares.
     */
    fun toggleParticipantIncluded(index: Int) {
        val current = _draftPayment.value.participants.toMutableList()
        if (index !in current.indices) return
        val target = current[index]
        if (target.isCurrentUser) return // "You" cannot be unselected

        val newIncluded = !target.isIncluded
        current[index] = target.copy(
            isIncluded = newIncluded,
            shares = if (newIncluded) target.shares.coerceAtLeast(1) else 0,
            shareAmount = if (newIncluded) target.shareAmount else 0.0,
            percent = if (newIncluded) target.percent else 0.0
        )
        _draftPayment.update { it.copy(participants = current) }
        recalculateSplits(forceResetManual = _draftPayment.value.splitMode == SplitMode.MANUAL)
    }

    fun updateShareCount(index: Int, delta: Int) {
        val current = _draftPayment.value.participants.toMutableList()
        if (index !in current.indices) return
        val target = current[index]
        if (!target.isIncluded && !target.isCurrentUser) return
        val next = (target.shares + delta).coerceIn(1, 99)
        current[index] = target.copy(shares = next)
        _draftPayment.update { it.copy(participants = current) }
        recalculateSplits()
    }

    fun toggleIndividualSelection(contactId: String) {
        val current = selectedIndividualIds.value.toMutableSet()
        if (current.contains(contactId)) {
            current.remove(contactId)
        } else {
            current.add(contactId)
        }
        selectedIndividualIds.value = current
    }

    fun confirmIndividualsForSplit() {
        val selected = customContacts.value.filter { selectedIndividualIds.value.contains(it.id) }
        if (selected.isEmpty()) {
            _snackbarMessage.value = "Select at least 1 person to split with"
            return
        }
        closeSplitSelectModal()
        val participants = mutableListOf<ParticipantShare>()
        selected.forEach { contact ->
            participants.add(ParticipantShare(contact = contact, shareAmount = 0.0))
        }
        val youContact = ContactItem("you", "You", _userProfile.value.upiId, "", null, "Y", "#2B9BE8")
        participants.add(ParticipantShare(contact = youContact, shareAmount = 0.0, isCurrentUser = true, isSettled = true))

        _draftPayment.update {
            it.copy(
                payeeName = if (it.payeeName.isBlank() || it.payeeName.endsWith("Split")) "Merchant" else it.payeeName,
                isSplit = true,
                participants = participants,
                groupId = null
            )
        }
        recalculateSplits()
        navigateTo(ScreenState.SPLIT_PAYMENT)
    }

    fun setSplitMode(mode: SplitMode) {
        val current = _draftPayment.value.participants.map { p ->
            if (p.isIncluded || p.isCurrentUser) {
                p.copy(shares = if (mode == SplitMode.SHARES) p.shares.coerceAtLeast(1) else p.shares)
            } else p
        }
        _draftPayment.update { it.copy(splitMode = mode, participants = current) }
        recalculateSplits()
    }

    fun resetSplitShares() {
        val reset = _draftPayment.value.participants.map {
            it.copy(isIncluded = true, shares = 1, shareAmount = 0.0, percent = 0.0)
        }
        _draftPayment.update { it.copy(splitMode = SplitMode.EQUAL, participants = reset) }
        recalculateSplits()
    }

    fun updateManualShare(index: Int, newAmountStr: String) {
        val sanitized = newAmountStr.filter { it.isDigit() || it == '.' }
        val amount = sanitized.toDoubleOrNull() ?: 0.0
        val total = _draftPayment.value.amountText.toDoubleOrNull() ?: 500.0
        val current = _draftPayment.value.participants.toMutableList()
        if (index in current.indices) {
            val target = current[index]
            if (!target.isIncluded && !target.isCurrentUser) return
            val pct = if (total > 0) (amount / total) * 100.0 else 0.0
            current[index] = target.copy(shareAmount = amount, percent = pct)
            _draftPayment.update { it.copy(participants = current) }
        }
    }

    fun updatePercentShare(index: Int, newPercentStr: String) {
        val sanitized = newPercentStr.filter { it.isDigit() || it == '.' }
        val pct = sanitized.toDoubleOrNull() ?: 0.0
        val total = _draftPayment.value.amountText.toDoubleOrNull() ?: 500.0
        val current = _draftPayment.value.participants.toMutableList()
        if (index in current.indices) {
            val target = current[index]
            if (!target.isIncluded && !target.isCurrentUser) return
            val share = total * (pct / 100.0)
            current[index] = target.copy(shareAmount = share, percent = pct)
            _draftPayment.update { it.copy(participants = current) }
        }
    }

    private fun recalculateSplits(forceResetManual: Boolean = false) {
        val total = _draftPayment.value.amountText.toDoubleOrNull()?.takeIf { it > 0.0 } ?: 500.0
        val list = _draftPayment.value.participants
        if (list.isEmpty()) return

        val included = list.filter { it.isIncluded || it.isCurrentUser }
        val count = included.size.coerceAtLeast(1)

        when (_draftPayment.value.splitMode) {
            SplitMode.EQUAL -> {
                val perPerson = total / count
                val equalPct = 100.0 / count
                val updated = list.map { p ->
                    if (p.isIncluded || p.isCurrentUser) p.copy(shareAmount = perPerson, percent = equalPct)
                    else p.copy(shareAmount = 0.0, percent = 0.0)
                }
                _draftPayment.update { it.copy(participants = updated) }
            }
            SplitMode.SHARES -> {
                val totalShares = included.sumOf { it.shares.coerceAtLeast(1) }.coerceAtLeast(1)
                val updated = list.map { p ->
                    if (p.isIncluded || p.isCurrentUser) {
                        val s = p.shares.coerceAtLeast(1)
                        val shareAmt = total * (s.toDouble() / totalShares.toDouble())
                        val pct = (s.toDouble() / totalShares.toDouble()) * 100.0
                        p.copy(shares = s, shareAmount = shareAmt, percent = pct)
                    } else {
                        p.copy(shares = 0, shareAmount = 0.0, percent = 0.0)
                    }
                }
                _draftPayment.update { it.copy(participants = updated) }
            }
            SplitMode.PERCENT -> {
                val activeHasPct = included.any { it.percent > 0.0 }
                val activePctSum = included.sumOf { it.percent }
                val shouldRebalance = !activeHasPct || kotlin.math.abs(activePctSum - 100.0) > 0.5
                if (shouldRebalance && forceResetManual || !activeHasPct) {
                    val equalPct = 100.0 / count
                    val updated = list.map { p ->
                        if (p.isIncluded || p.isCurrentUser) {
                            p.copy(shareAmount = total * (equalPct / 100.0), percent = equalPct)
                        } else {
                            p.copy(shareAmount = 0.0, percent = 0.0)
                        }
                    }
                    _draftPayment.update { it.copy(participants = updated) }
                } else {
                    val updated = list.map { p ->
                        if (p.isIncluded || p.isCurrentUser) p.copy(shareAmount = total * (p.percent / 100.0))
                        else p.copy(shareAmount = 0.0, percent = 0.0)
                    }
                    _draftPayment.update { it.copy(participants = updated) }
                }
            }
            SplitMode.MANUAL -> {
                if (forceResetManual || included.all { it.shareAmount == 0.0 }) {
                    val perPerson = total / count
                    val equalPct = 100.0 / count
                    val updated = list.map { p ->
                        if (p.isIncluded || p.isCurrentUser) p.copy(shareAmount = perPerson, percent = equalPct)
                        else p.copy(shareAmount = 0.0, percent = 0.0)
                    }
                    _draftPayment.update { it.copy(participants = updated) }
                }
            }
        }
    }

    fun confirmSplit() {
        val target = _splitOriginScreen
        val existingIdx = _screenBackStack.lastIndexOf(target)
        if (existingIdx >= 0) {
            while (_screenBackStack.size > existingIdx) {
                _screenBackStack.removeAt(_screenBackStack.lastIndex)
            }
        }
        _currentScreen.value = target
    }

    fun clearSplitFromDraft() {
        _draftPayment.update {
            it.copy(isSplit = false, participants = emptyList(), groupId = null)
        }
    }

    fun saveCashTransaction(
        amount: Double,
        payeeName: String,
        category: String,
        note: String,
        location: String,
        timestamp: Long,
        receiptUri: String? = null,
        paymentApp: String = _userProfile.value.defaultApp
    ) {
        val draft = _draftPayment.value
        val finalPayee = payeeName.trim().ifBlank { "Expense" }
        val finalTitle = finalPayee
        val status = recordCashStatus.value
        val (txType, isOwed, isSettled) = when {
            draft.isSplit -> Triple("SPLIT", true, false)
            status == "OWED_TO_YOU" -> Triple("PENDING", true, false)
            status == "YOU_OWE" -> Triple("PENDING", false, false)
            else -> Triple("SOLO", false, true)
        }

        viewModelScope.launch {
            val newTxId = repository.insertTransaction(
                TransactionEntity(
                    title = finalTitle,
                    payeeName = finalPayee,
                    payeeUpiId = draft.payeeUpiId.trim(),
                    amount = amount,
                    timestamp = timestamp,
                    paymentApp = paymentApp,
                    category = category,
                    location = location.trim(),
                    latitude = draft.latitude,
                    longitude = draft.longitude,
                    note = note.trim(),
                    hasVoiceNote = draft.hasVoiceNote,
                    voiceNoteDurationSec = draft.voiceDurationSec,
                    voiceFilePath = draft.voiceFilePath,
                    receiptUri = receiptUri ?: draft.receiptUri,
                    transactionType = txType,
                    isOwedToUser = isOwed,
                    isSettled = isSettled,
                    groupId = draft.groupId
                )
            )

            if (draft.isSplit && draft.participants.isNotEmpty()) {
                val shares = draft.participants.filter { it.isIncluded || it.isCurrentUser }.map { p ->
                    SplitShareEntity(
                        transactionId = newTxId,
                        participantId = p.contact.id,
                        participantName = p.contact.name,
                        participantUpiId = p.contact.upiId,
                        participantAvatarUrl = p.contact.avatarUrl,
                        shareAmount = p.shareAmount,
                        isSettled = p.isCurrentUser,
                        isCurrentUser = p.isCurrentUser
                    )
                }
                repository.insertSplitShares(shares)
            }

            _selectedTransactionId.value = newTxId
            _lastIndexedApp.value = paymentApp
            _lastIndexedSnapshot.value = amount to finalPayee
            _showPaymentSuccess.value = true
        }
    }

    // Pure UPI Tracker & Intent Hand-off (No fake bank gateway simulator!)
    fun executePayment(context: Context) {
        voiceTimerJob?.cancel()
        val draft = _draftPayment.value
        val amount = draft.amountText.toDoubleOrNull() ?: 0.0
        if (amount <= 0.0) {
            _snackbarMessage.value = "Enter amount"
            return
        }
        val payeeName = draft.payeeName.trim().ifBlank { "Expense" }
        val upiId = draft.payeeUpiId.trim()
        val note = draft.note.trim().ifBlank { "PayDex" }

        var launchedExternal = false
        if (!draft.selectedApp.equals("Cash", ignoreCase = true) && upiId.contains("@")) {
            launchedExternal = fireUpiIntent(
                context = context,
                upiId = upiId,
                payeeName = payeeName,
                amount = amount,
                note = note,
                selectedApp = draft.selectedApp,
                packageName = draft.selectedAppPackage
            )
        }

        _lastIndexedApp.value = draft.selectedApp
        _lastExternalAppLaunched.value = launchedExternal
        _lastIndexedSnapshot.value = amount to payeeName
        savePaymentAndShowIndexedConfirmation(amount)
    }

    fun fireUpiIntent(
        context: Context,
        upiId: String,
        payeeName: String,
        amount: Double,
        note: String,
        selectedApp: String = "GPay",
        packageName: String? = null
    ): Boolean {
        val df = DecimalFormat("0.00")
        val uriStr = "upi://pay?pa=${Uri.encode(upiId)}&pn=${Uri.encode(payeeName)}&am=${df.format(amount)}&cu=INR&tn=${Uri.encode(note)}"
        val resolvedPkg = packageName?.takeIf { it.isNotBlank() } ?: when (selectedApp) {
            "GPay", "Google Pay" -> "com.google.android.apps.nbu.paisa.user"
            "PhonePe" -> "com.phonepe.app"
            "Paytm" -> "net.one97.paytm"
            "Amazon", "Amazon Pay" -> "in.amazon.mShop.android.shopping"
            else -> null
        }
        val specificIntent = Intent(Intent.ACTION_VIEW, Uri.parse(uriStr)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (resolvedPkg != null) setPackage(resolvedPkg)
        }

        return try {
            context.startActivity(specificIntent)
            true
        } catch (_: Exception) {
            // Try generic UPI chooser if the specific package is not installed
            try {
                val genericIntent = Intent(Intent.ACTION_VIEW, Uri.parse(uriStr)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(genericIntent)
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    private fun savePaymentAndShowIndexedConfirmation(amount: Double) {
        val draft = _draftPayment.value

        viewModelScope.launch {
            val titleText = draft.payeeName.ifBlank { "Expense" }

            val newTxId = repository.insertTransaction(
                TransactionEntity(
                    title = titleText,
                    payeeName = draft.payeeName,
                    payeeUpiId = draft.payeeUpiId,
                    amount = amount,
                    timestamp = System.currentTimeMillis(),
                    paymentApp = draft.selectedApp,
                    category = draft.category,
                    location = draft.location,
                    latitude = draft.latitude,
                    longitude = draft.longitude,
                    note = draft.note,
                    hasVoiceNote = draft.hasVoiceNote,
                    voiceNoteDurationSec = draft.voiceDurationSec,
                    voiceFilePath = draft.voiceFilePath,
                    receiptUri = draft.receiptUri,
                    transactionType = if (draft.isSplit) "SPLIT" else "SOLO",
                    isOwedToUser = draft.isSplit,
                    isSettled = !draft.isSplit,
                    groupId = draft.groupId
                )
            )

            if (draft.isSplit && draft.participants.isNotEmpty()) {
                val shares = draft.participants.filter { it.isIncluded || it.isCurrentUser }.map { p ->
                    SplitShareEntity(
                        transactionId = newTxId,
                        participantId = p.contact.id,
                        participantName = p.contact.name,
                        participantUpiId = p.contact.upiId,
                        participantAvatarUrl = p.contact.avatarUrl,
                        shareAmount = p.shareAmount,
                        isSettled = p.isCurrentUser,
                        isCurrentUser = p.isCurrentUser
                    )
                }
                repository.insertSplitShares(shares)
            }

            _selectedTransactionId.value = newTxId
            _showPaymentSuccess.value = true
        }
    }

    // Pay a "You Owe" transaction via UPI and mark it settled
    fun payAndSettleTransaction(context: Context, tx: TransactionEntity) {
        fireUpiIntent(
            context = context,
            upiId = tx.payeeUpiId,
            payeeName = tx.payeeName,
            amount = tx.amount,
            note = tx.title,
            selectedApp = _userProfile.value.defaultApp
        )
        viewModelScope.launch {
            repository.updateTransactionSettlement(tx.id, isSettled = true, txType = "SOLO")
        }
    }

    fun toggleTransactionSettled(tx: TransactionEntity) {
        val newSettled = !tx.isSettled
        val newType = if (newSettled && tx.transactionType == "PENDING") "SOLO"
            else if (!newSettled && tx.transactionType == "SOLO") "PENDING"
            else tx.transactionType
        viewModelScope.launch {
            repository.updateTransactionSettlement(tx.id, isSettled = newSettled, txType = newType)
        }
    }

    fun settleAllWithContact(contact: ContactItem) {
        viewModelScope.launch {
            val affectedTxIds = allSplitShares.value
                .filter {
                    !it.isCurrentUser && !it.isSettled &&
                        (it.participantId == contact.id || it.participantName.equals(contact.name, ignoreCase = true))
                }
                .map { it.transactionId }
                .distinct()

            repository.settleAllSharesForParticipantByIdOrName(contact.id, contact.name)

            // Update parent split transactions if all non-current-user shares are now settled
            affectedTxIds.forEach { txId ->
                val remaining = allSplitShares.value.filter {
                    it.transactionId == txId && !it.isCurrentUser &&
                        !(it.participantId == contact.id || it.participantName.equals(contact.name, ignoreCase = true))
                }
                if (remaining.all { it.isSettled }) {
                    repository.updateTransactionSettlement(txId, isSettled = true, txType = "SPLIT")
                }
            }

            val contactPendingTxs = allTransactions.value.filter {
                !it.isSettled && it.transactionType != "SPLIT" &&
                    (it.payeeName.equals(contact.name, ignoreCase = true) || it.payeeUpiId.equals(contact.upiId, ignoreCase = true))
            }
            contactPendingTxs.forEach { tx ->
                repository.updateTransactionSettlement(tx.id, isSettled = true, txType = if (tx.transactionType == "PENDING") "SOLO" else tx.transactionType)
            }
        }
    }

    // Detail & Split Breakdown
    fun selectTransactionForDetails(txId: Long) {
        _selectedTransactionId.value = txId
        navigateTo(ScreenState.PAYMENT_DETAIL)
    }

    fun openSplitBreakdown(txId: Long? = null) {
        val targetId = txId ?: allTransactions.value.firstOrNull { it.transactionType == "SPLIT" }?.id
        if (targetId == null) {
            _snackbarMessage.value = "No split transactions yet"
            return
        }
        _selectedTransactionId.value = targetId
        navigateTo(ScreenState.SPLIT_BREAKDOWN)
    }

    fun toggleSplitSettlement(share: SplitShareEntity) {
        if (share.isCurrentUser) return
        viewModelScope.launch {
            val newSettled = !share.isSettled
            repository.updateSplitShareSettled(share.id, newSettled)
            val siblingOthers = allSplitShares.value.filter {
                it.transactionId == share.transactionId && !it.isCurrentUser && it.id != share.id
            }
            val parentNowSettled = newSettled && siblingOthers.all { it.isSettled }
            repository.updateTransactionSettlement(share.transactionId, isSettled = parentNowSettled, txType = "SPLIT")
        }
    }

    fun settleAllSharesForTransaction(txId: Long) {
        viewModelScope.launch {
            repository.settleAllSharesForTransaction(txId)
            repository.updateTransactionSettlement(txId, isSettled = true, txType = "SPLIT")
        }
    }

    fun nudgeParticipant(context: Context, share: SplitShareEntity) {
        viewModelScope.launch {
            repository.updateSplitShareNudged(share.id, System.currentTimeMillis())
            val profile = _userProfile.value
            val amt = share.shareAmount.toInt()
            val upiLine = if (profile.upiId.isNotBlank()) " Pay via UPI: ${profile.upiId}" else ""
            val message = "Hi ${share.participantName}, ₹$amt is pending.$upiLine"
            shareReminderText(context, message)
        }
    }

    fun nudgeContact(context: Context, contact: ContactItem, amount: Double) {
        nudgePayeeDirect(context, contact.name, amount)
    }

    fun nudgePayeeDirect(context: Context, payeeName: String, amount: Double) {
        val profile = _userProfile.value
        val amt = amount.toInt().coerceAtLeast(1)
        val upiLine = if (profile.upiId.isNotBlank()) " Pay via UPI: ${profile.upiId}" else ""
        val message = "Hi $payeeName, ₹$amt is pending.$upiLine"
        shareReminderText(context, message)
    }

    private fun shareReminderText(context: Context, message: String) {
        try {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val chooser = Intent.createChooser(sendIntent, "Send Payment Reminder via").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        } catch (_: Exception) {
            // Ignored if chooser fails in headless test
        }
    }

    // Payee Frequency Calculator (100% live from Room, current calendar month)
    fun getPayeeFrequencyStats(payeeName: String, transactions: List<TransactionEntity>): Pair<Int, Double> {
        val nowCal = Calendar.getInstance()
        val nowYear = nowCal.get(Calendar.YEAR)
        val nowMonth = nowCal.get(Calendar.MONTH)
        val matching = transactions.filter { tx ->
            val txCal = Calendar.getInstance().apply { timeInMillis = tx.timestamp }
            val sameMonth = txCal.get(Calendar.YEAR) == nowYear && txCal.get(Calendar.MONTH) == nowMonth
            sameMonth && (
                tx.payeeName.equals(payeeName, ignoreCase = true) ||
                    tx.title.equals(payeeName, ignoreCase = true)
                )
        }
        val count = matching.size
        val sum = matching.sumOf { it.amount }
        return count to sum
    }

    fun attachReceiptToSelectedTransaction(uri: String?) {
        val tx = selectedTransaction.value ?: return
        viewModelScope.launch {
            repository.updateTransaction(tx.copy(receiptUri = uri))
        }
    }

    fun deleteCurrentTransaction() {
        val tx = selectedTransaction.value ?: return
        viewModelScope.launch {
            repository.deleteTransaction(tx.id)
            _showDeleteConfirm.value = false
            _selectedTransactionId.value = null
            navigateBack()
        }
    }

    /**
     * Populates realistic Indian UPI contacts, groups, splits, pending dues, and settled
     * expenses across the last 45 days for manual UI & Analytics testing.
     * Never called automatically on fresh install.
     */
    fun seedTestData() {
        viewModelScope.launch {
            repository.clearAllData()

            val contacts = listOf(
                ContactEntity("c_demo_riya", "Riya Sharma", "riya.sharma@okaxis", "+919820111201", null, "RS", "#7B5CF5"),
                ContactEntity("c_demo_kabir", "Kabir Patel", "kabir.patel@ybl", "+919820111202", null, "KP", "#2B9BE8"),
                ContactEntity("c_demo_ananya", "Ananya Rao", "ananya.rao@paytm", "+919820111203", null, "AR", "#6DD400"),
                ContactEntity("c_demo_vikram", "Vikram Mehta", "vikram@ibl", "+919820111204", null, "VM", "#F5A623"),
                ContactEntity("c_demo_sneha", "Sneha Nair", "sneha.nair@okicici", "+919820111205", null, "SN", "#F2541B"),
                ContactEntity("c_demo_arjun", "Arjun Verma", "arjun.verma@axl", "+919820111206", null, "AV", "#9B7BFF")
            )
            contacts.forEach { repository.insertContact(it) }

            val now = System.currentTimeMillis()
            val dayMs = 86_400_000L

            val groups = listOf(
                GroupEntity("g_demo_flatmates", "Flatmates", "c_demo_riya,c_demo_kabir,c_demo_ananya", "#7B5CF5", now - 45 * dayMs),
                GroupEntity("g_demo_goa", "Goa Trip", "c_demo_kabir,c_demo_vikram,c_demo_sneha,c_demo_arjun", "#2B9BE8", now - 30 * dayMs),
                GroupEntity("g_demo_lunch", "Office Lunch", "c_demo_riya,c_demo_vikram,c_demo_sneha", "#F5A623", now - 14 * dayMs)
            )
            groups.forEach { repository.insertGroup(it) }

            val youName = _userProfile.value.name.ifBlank { "You" }
            val youUpi = _userProfile.value.upiId

            // 1. Today — Split Coffee (Office Lunch)
            val tx1 = repository.insertTransaction(
                TransactionEntity(
                    title = "Third Wave Coffee", payeeName = "Third Wave Coffee", payeeUpiId = "thirdwave@okhdfc",
                    amount = 1260.0, timestamp = now - 2 * 3_600_000L, paymentApp = "GPay", category = "Coffee",
                    location = "Koregaon Park, Pune", latitude = 18.5362, longitude = 73.8940,
                    note = "Afternoon team coffee", transactionType = "SPLIT", isOwedToUser = true, isSettled = false, groupId = "g_demo_lunch"
                )
            )
            repository.insertSplitShares(
                listOf(
                    SplitShareEntity(transactionId = tx1, participantId = "c_demo_riya", participantName = "Riya Sharma", participantUpiId = "riya.sharma@okaxis", shareAmount = 315.0, isSettled = true),
                    SplitShareEntity(transactionId = tx1, participantId = "c_demo_vikram", participantName = "Vikram Mehta", participantUpiId = "vikram@ibl", shareAmount = 315.0, isSettled = false),
                    SplitShareEntity(transactionId = tx1, participantId = "c_demo_sneha", participantName = "Sneha Nair", participantUpiId = "sneha.nair@okicici", shareAmount = 315.0, isSettled = false),
                    SplitShareEntity(transactionId = tx1, participantId = "you", participantName = youName, participantUpiId = youUpi, shareAmount = 315.0, isSettled = true, isCurrentUser = true)
                )
            )

            // 2. Day 1 — Solo Groceries
            repository.insertTransaction(
                TransactionEntity(
                    title = "Zepto Groceries", payeeName = "Zepto", payeeUpiId = "zepto@icici",
                    amount = 845.0, timestamp = now - 1 * dayMs, paymentApp = "Slice", category = "Groceries",
                    location = "Baner, Pune", latitude = 18.5590, longitude = 73.7868,
                    note = "Weekly essentials", transactionType = "SOLO", isOwedToUser = false, isSettled = true
                )
            )

            // 3. Day 2 — Pending Receivable (Owed)
            repository.insertTransaction(
                TransactionEntity(
                    title = "Airport Cab Share", payeeName = "Kabir Patel", payeeUpiId = "kabir.patel@ybl",
                    amount = 650.0, timestamp = now - 2 * dayMs, paymentApp = "Paytm", category = "Transport",
                    location = "FC Road, Pune", latitude = 18.5204, longitude = 73.8567,
                    note = "Cab back from airport", transactionType = "PENDING", isOwedToUser = true, isSettled = false
                )
            )

            // 4. Day 3 — Solo Food & Drink
            repository.insertTransaction(
                TransactionEntity(
                    title = "Vaishali South Indian", payeeName = "Vaishali Restaurant", payeeUpiId = "vaishali@okaxis",
                    amount = 540.0, timestamp = now - 3 * dayMs, paymentApp = "GPay", category = "Food & Drink",
                    location = "FC Road, Pune", latitude = 18.5204, longitude = 73.8567,
                    note = "SPDP & filter coffee", transactionType = "SOLO", isOwedToUser = false, isSettled = true
                )
            )

            // 5. Day 4 — Pending Payable (Owe)
            repository.insertTransaction(
                TransactionEntity(
                    title = "IMAX Movie Tickets", payeeName = "Vikram Mehta", payeeUpiId = "vikram@ibl",
                    amount = 920.0, timestamp = now - 4 * dayMs, paymentApp = "BHIM", category = "Entertainment",
                    location = "Viman Nagar, Pune", latitude = 18.5679, longitude = 73.9143,
                    note = "Weekend movie night", transactionType = "PENDING", isOwedToUser = false, isSettled = false
                )
            )

            // 6. Day 5 — Split Dinner (Flatmates)
            val tx6 = repository.insertTransaction(
                TransactionEntity(
                    title = "Flat Dinner & Drinks", payeeName = "Effingut", payeeUpiId = "effingut@hdfcbank",
                    amount = 3200.0, timestamp = now - 5 * dayMs, paymentApp = "GPay", category = "Food & Drink",
                    location = "Koregaon Park, Pune", latitude = 18.5362, longitude = 73.8940,
                    note = "Friday night dinner", transactionType = "SPLIT", isOwedToUser = true, isSettled = false, groupId = "g_demo_flatmates"
                )
            )
            repository.insertSplitShares(
                listOf(
                    SplitShareEntity(transactionId = tx6, participantId = "c_demo_riya", participantName = "Riya Sharma", participantUpiId = "riya.sharma@okaxis", shareAmount = 800.0, isSettled = false),
                    SplitShareEntity(transactionId = tx6, participantId = "c_demo_kabir", participantName = "Kabir Patel", participantUpiId = "kabir.patel@ybl", shareAmount = 800.0, isSettled = true),
                    SplitShareEntity(transactionId = tx6, participantId = "c_demo_ananya", participantName = "Ananya Rao", participantUpiId = "ananya.rao@paytm", shareAmount = 800.0, isSettled = false),
                    SplitShareEntity(transactionId = tx6, participantId = "you", participantName = youName, participantUpiId = youUpi, shareAmount = 800.0, isSettled = true, isCurrentUser = true)
                )
            )

            // 7. Day 6 — Solo Cash Transport
            repository.insertTransaction(
                TransactionEntity(
                    title = "Auto Ride", payeeName = "Local Auto", payeeUpiId = "",
                    amount = 210.0, timestamp = now - 6 * dayMs, paymentApp = "Cash", category = "Transport",
                    location = "Zeal College Road, Pune", latitude = 18.4488, longitude = 73.8260,
                    note = "Morning commute", transactionType = "SOLO", isOwedToUser = false, isSettled = true
                )
            )

            // 8. Day 9 — Solo Utilities
            repository.insertTransaction(
                TransactionEntity(
                    title = "MSEDCL Power Bill", payeeName = "MSEDCL", payeeUpiId = "msedcl@sbi",
                    amount = 1860.0, timestamp = now - 9 * dayMs, paymentApp = "Kotak", category = "Utilities",
                    location = "Shivajinagar, Pune", latitude = 18.5308, longitude = 73.8475,
                    note = "Electricity bill", transactionType = "SOLO", isOwedToUser = false, isSettled = true
                )
            )

            // 9. Day 12 — Split Goa Airbnb (Goa Trip)
            val tx9 = repository.insertTransaction(
                TransactionEntity(
                    title = "Goa Airbnb Advance", payeeName = "Airbnb India", payeeUpiId = "airbnb@razorpay",
                    amount = 12000.0, timestamp = now - 12 * dayMs, paymentApp = "Kotak", category = "Entertainment",
                    location = "Viman Nagar, Pune", latitude = 18.5679, longitude = 73.9143,
                    note = "Villa deposit for 5", transactionType = "SPLIT", isOwedToUser = true, isSettled = false, groupId = "g_demo_goa"
                )
            )
            repository.insertSplitShares(
                listOf(
                    SplitShareEntity(transactionId = tx9, participantId = "c_demo_kabir", participantName = "Kabir Patel", participantUpiId = "kabir.patel@ybl", shareAmount = 2400.0, isSettled = false),
                    SplitShareEntity(transactionId = tx9, participantId = "c_demo_vikram", participantName = "Vikram Mehta", participantUpiId = "vikram@ibl", shareAmount = 2400.0, isSettled = true),
                    SplitShareEntity(transactionId = tx9, participantId = "c_demo_sneha", participantName = "Sneha Nair", participantUpiId = "sneha.nair@okicici", shareAmount = 2400.0, isSettled = false),
                    SplitShareEntity(transactionId = tx9, participantId = "c_demo_arjun", participantName = "Arjun Verma", participantUpiId = "arjun.verma@axl", shareAmount = 2400.0, isSettled = true),
                    SplitShareEntity(transactionId = tx9, participantId = "you", participantName = youName, participantUpiId = youUpi, shareAmount = 2400.0, isSettled = true, isCurrentUser = true)
                )
            )

            // 10. Day 15 — Solo Shopping
            repository.insertTransaction(
                TransactionEntity(
                    title = "Westside Apparel", payeeName = "Westside", payeeUpiId = "westside@tata",
                    amount = 2790.0, timestamp = now - 15 * dayMs, paymentApp = "Slice", category = "Shopping",
                    location = "FC Road, Pune", latitude = 18.5204, longitude = 73.8567,
                    note = "Casual shirts", transactionType = "SOLO", isOwedToUser = false, isSettled = true
                )
            )

            // 11. Day 19 — Solo Coffee
            repository.insertTransaction(
                TransactionEntity(
                    title = "Blue Tokai Roast", payeeName = "Blue Tokai", payeeUpiId = "bluetokai@okaxis",
                    amount = 480.0, timestamp = now - 19 * dayMs, paymentApp = "Paytm", category = "Coffee",
                    location = "Koregaon Park, Pune", latitude = 18.5362, longitude = 73.8940,
                    note = "Cold brew beans", transactionType = "SOLO", isOwedToUser = false, isSettled = true
                )
            )

            // 12. Day 24 — Pending Receivable (Owed)
            repository.insertTransaction(
                TransactionEntity(
                    title = "Birthday Gift Share", payeeName = "Sneha Nair", payeeUpiId = "sneha.nair@okicici",
                    amount = 1150.0, timestamp = now - 24 * dayMs, paymentApp = "GPay", category = "Shopping",
                    location = "Baner, Pune", latitude = 18.5590, longitude = 73.7868,
                    note = "Group gift contribution", transactionType = "PENDING", isOwedToUser = true, isSettled = false
                )
            )

            // 13. Day 32 — Solo Groceries
            repository.insertTransaction(
                TransactionEntity(
                    title = "D-Mart Monthly", payeeName = "D-Mart", payeeUpiId = "dmart@hdfcbank",
                    amount = 3420.0, timestamp = now - 32 * dayMs, paymentApp = "BHIM", category = "Groceries",
                    location = "Baner, Pune", latitude = 18.5590, longitude = 73.7868,
                    note = "Household restock", transactionType = "SOLO", isOwedToUser = false, isSettled = true
                )
            )

            // 14. Day 41 — Split Rent (Flatmates)
            val tx14 = repository.insertTransaction(
                TransactionEntity(
                    title = "Monthly Apartment Rent", payeeName = "Flat Landlord", payeeUpiId = "landlord@icici",
                    amount = 24000.0, timestamp = now - 41 * dayMs, paymentApp = "Kotak", category = "Rent",
                    location = "Shivajinagar, Pune", latitude = 18.5308, longitude = 73.8475,
                    note = "Apartment rent split", transactionType = "SPLIT", isOwedToUser = true, isSettled = false, groupId = "g_demo_flatmates"
                )
            )
            repository.insertSplitShares(
                listOf(
                    SplitShareEntity(transactionId = tx14, participantId = "c_demo_riya", participantName = "Riya Sharma", participantUpiId = "riya.sharma@okaxis", shareAmount = 6000.0, isSettled = true),
                    SplitShareEntity(transactionId = tx14, participantId = "c_demo_kabir", participantName = "Kabir Patel", participantUpiId = "kabir.patel@ybl", shareAmount = 6000.0, isSettled = true),
                    SplitShareEntity(transactionId = tx14, participantId = "c_demo_ananya", participantName = "Ananya Rao", participantUpiId = "ananya.rao@paytm", shareAmount = 6000.0, isSettled = false),
                    SplitShareEntity(transactionId = tx14, participantId = "you", participantName = youName, participantUpiId = youUpi, shareAmount = 6000.0, isSettled = true, isCurrentUser = true)
                )
            )

            _selectedTransactionId.value = null
            _selectedContactId.value = null
            _selectedGroupId.value = null
            _showSettingsSheet.value = false
            scheduleOfflineBackup()
        }
    }

    override fun onCleared() {
        super.onCleared()
        recorderManager?.release()
    }
}
