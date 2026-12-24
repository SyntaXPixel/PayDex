package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.AppDatabase
import com.example.data.model.TransactionEntity
import com.example.data.repository.PayDexRepository
import com.example.ui.viewmodel.PayDexViewModel
import com.example.ui.viewmodel.ScreenState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PayDexWorkflowTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var repo: PayDexRepository
    private lateinit var viewModel: PayDexViewModel

    private fun TestScope.awaitUntil(timeoutMs: Long = 4000L, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            testScheduler.advanceUntilIdle()
            if (condition()) return
            Thread.sleep(25)
        }
        testScheduler.advanceUntilIdle()
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("paydex_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = PayDexRepository(db.transactionDao(), context)
        viewModel = PayDexViewModel(repo)
    }

    @After
    fun tearDown() {
        db.close()
        Dispatchers.resetMain()
    }

    @Test
    fun freshInstallStartsCompletelyEmptyWithNoMockData() = runTest(testDispatcher) {
        val jobs = listOf(
            launch { viewModel.allTransactions.collect {} },
            launch { viewModel.allSplitShares.collect {} },
            launch { viewModel.customContacts.collect {} },
            launch { viewModel.customGroups.collect {} },
            launch { viewModel.owedToYou.collect {} },
            launch { viewModel.youOwe.collect {} },
            launch { viewModel.pendingCount.collect {} },
            launch { viewModel.settledTotal.collect {} },
            launch { viewModel.spendInsight.collect {} }
        )
        awaitUntil { false }

        assertTrue(viewModel.allTransactions.value.isEmpty())
        assertTrue(viewModel.allSplitShares.value.isEmpty())
        assertTrue(viewModel.customContacts.value.isEmpty())
        assertTrue(viewModel.customGroups.value.isEmpty())
        assertEquals("", viewModel.userProfile.value.name)
        assertEquals("", viewModel.userProfile.value.upiId)
        assertEquals(0.0, viewModel.owedToYou.value, 0.01)
        assertEquals(0.0, viewModel.youOwe.value, 0.01)
        assertEquals(0, viewModel.pendingCount.value)
        assertEquals(0.0, viewModel.settledTotal.value, 0.01)
        assertEquals(0.0, viewModel.spendInsight.value.totalSpend, 0.01)

        jobs.forEach { it.cancel() }
    }

    @Test
    fun fullUserWorkflowCreateContactGroupSplitEditAndSettle() = runTest(testDispatcher) {
        val jobs = listOf(
            launch { viewModel.allTransactions.collect {} },
            launch { viewModel.allSplitShares.collect {} },
            launch { viewModel.customContacts.collect {} },
            launch { viewModel.customGroups.collect {} },
            launch { viewModel.owedToYou.collect {} },
            launch { viewModel.youOwe.collect {} },
            launch { viewModel.pendingCount.collect {} },
            launch { viewModel.settledTotal.collect {} }
        )

        // Add two real contacts & a group
        viewModel.addOrUpdateContact("Riya", "riya@upi", "", "#7B5CF5")
        viewModel.addOrUpdateContact("Kabir", "kabir@upi", "", "#2B9BE8")
        awaitUntil { viewModel.customContacts.value.size == 2 }

        val ids = viewModel.customContacts.value.map { it.id }
        viewModel.createGroup("Home", "#6DD400", ids)
        awaitUntil { viewModel.customGroups.value.size == 1 }

        // Start Add -> Split via Group -> Confirm Split returns to RECORD_CASH
        viewModel.openRecordCashScreen()
        assertEquals(ScreenState.RECORD_CASH, viewModel.currentScreen.value)
        viewModel.updateDraftAmount("900")
        viewModel.selectPaymentApp("PhonePe")
        viewModel.setDraftPayee("Cafe", "cafe@upi")
        viewModel.openSplitSelectModal()
        viewModel.closeSplitSelectModal()
        viewModel.navigateTo(ScreenState.SELECT_GROUP)
        viewModel.selectGroupForSplit(viewModel.customGroups.value.first())
        assertEquals(ScreenState.SPLIT_PAYMENT, viewModel.currentScreen.value)
        viewModel.confirmSplit()
        assertEquals(ScreenState.RECORD_CASH, viewModel.currentScreen.value)

        viewModel.saveCashTransaction(
            amount = 900.0,
            payeeName = "Cafe",
            category = "Coffee",
            note = "Morning",
            location = "",
            timestamp = System.currentTimeMillis(),
            receiptUri = null,
            paymentApp = "PhonePe"
        )
        awaitUntil { viewModel.allTransactions.value.size == 1 && viewModel.allSplitShares.value.size == 3 }

        assertEquals("PhonePe", viewModel.lastIndexedApp.value)
        assertEquals(900.0 to "Cafe", viewModel.lastIndexedSnapshot.value)
        assertEquals(600.0, viewModel.owedToYou.value, 0.01)
        assertEquals(2, viewModel.pendingCount.value)

        val saved = viewModel.allTransactions.value.first()
        viewModel.dismissPaymentSuccess()

        // Edit split amount replaces shares atomically without duplication
        viewModel.openEditInRecordCash(saved)
        viewModel.updateDraftAmount("1200")
        viewModel.updateExistingTransaction(
            amount = 1200.0,
            payeeName = "Cafe",
            category = "Coffee",
            note = "Updated",
            location = "",
            timestamp = saved.timestamp,
            receiptUri = null,
            paymentApp = "GPay"
        )
        awaitUntil {
            val shares = viewModel.allSplitShares.value.filter { it.transactionId == saved.id }
            shares.size == 3 && kotlin.math.abs(shares.sumOf { it.shareAmount } - 1200.0) < 0.05
        }
        assertEquals(800.0, viewModel.owedToYou.value, 0.01)

        // Settle all shares marks parent transaction settled
        viewModel.settleAllSharesForTransaction(saved.id)
        awaitUntil { viewModel.allTransactions.value.first().isSettled }
        assertEquals(0.0, viewModel.owedToYou.value, 0.01)
        assertEquals(0, viewModel.pendingCount.value)

        // Reopening one participant share flips parent back to unsettled
        val oneOther = viewModel.allSplitShares.value.first { !it.isCurrentUser }
        viewModel.toggleSplitSettlement(oneOther)
        awaitUntil { !viewModel.allTransactions.value.first().isSettled }

        // Delete all groups stays empty
        viewModel.deleteGroup(viewModel.customGroups.value.first().id)
        awaitUntil { viewModel.customGroups.value.isEmpty() }
        assertTrue(repo.allGroupEntities.first().isEmpty())

        jobs.forEach { it.cancel() }
    }

    @Test
    fun editPendingTransactionPreservesPayableStatusAndEmptyAmountIsRejected() = runTest(testDispatcher) {
        val collectJob = launch { viewModel.allTransactions.collect {} }

        viewModel.updateDraftAmount("")
        viewModel.executePayment(context)
        testScheduler.advanceUntilIdle()
        assertTrue(viewModel.allTransactions.value.isEmpty())
        assertNotNull(viewModel.snackbarMessage.value)

        // Add a You Owe entry via Record Cash status selector
        viewModel.openRecordCashScreen()
        viewModel.recordCashStatus.value = "YOU_OWE"
        viewModel.saveCashTransaction(
            amount = 250.0,
            payeeName = "Utility",
            category = "Utilities",
            note = "Power",
            location = "",
            timestamp = System.currentTimeMillis(),
            receiptUri = null,
            paymentApp = "GPay"
        )
        awaitUntil { viewModel.allTransactions.value.size == 1 }

        val payable = viewModel.allTransactions.value.first()
        viewModel.openEditInRecordCash(payable)
        assertEquals("YOU_OWE", viewModel.recordCashStatus.value)

        viewModel.updateExistingTransaction(
            amount = 400.0,
            payeeName = "Utility",
            category = "Utilities",
            note = "Updated",
            location = "",
            timestamp = payable.timestamp,
            receiptUri = null,
            paymentApp = "GPay"
        )
        awaitUntil { viewModel.allTransactions.value.first().amount == 400.0 }

        val updated = viewModel.allTransactions.value.first()
        assertEquals("PENDING", updated.transactionType)
        assertFalse(updated.isOwedToUser)
        assertFalse(updated.isSettled)

        collectJob.cancel()
    }

    @Test
    fun navigationUtilitiesBucketMonthlyFrequencyAndGuards() = runTest(testDispatcher) {
        val jobs = listOf(
            launch { viewModel.allTransactions.collect {} },
            launch { viewModel.filteredTransactions.collect {} }
        )

        repo.insertTransaction(TransactionEntity(title = "Coffee", payeeName = "Coffee", payeeUpiId = "", amount = 120.0, timestamp = System.currentTimeMillis(), category = "Coffee"))
        repo.insertTransaction(TransactionEntity(title = "Power", payeeName = "Power", payeeUpiId = "", amount = 320.0, timestamp = System.currentTimeMillis(), category = "Utilities"))
        repo.insertTransaction(TransactionEntity(title = "Rent", payeeName = "Rent", payeeUpiId = "", amount = 1000.0, timestamp = System.currentTimeMillis(), category = "Rent"))
        awaitUntil { viewModel.allTransactions.value.size == 3 }

        viewModel.navigateToTab(ScreenState.JOURNAL)
        viewModel.navigateToTab(ScreenState.PEOPLE)
        viewModel.navigateToTab(ScreenState.GROUPS)
        assertTrue(viewModel.navigateBack())
        assertEquals(ScreenState.HOME, viewModel.currentScreen.value)
        assertFalse(viewModel.navigateBack())

        // Utilities bucket filter matches Coffee (120) + Utilities (320)
        viewModel.toggleCategoryFilter("Utilities")
        awaitUntil { viewModel.filteredTransactions.value.size == 2 }
        assertEquals(440.0, viewModel.filteredTransactions.value.sumOf { it.amount }, 0.01)

        // Monthly frequency ignores last month
        val lastMonth = Calendar.getInstance().apply { add(Calendar.MONTH, -1) }.timeInMillis
        val stats = viewModel.getPayeeFrequencyStats(
            "Cafe",
            listOf(
                TransactionEntity(1, "Cafe", "Cafe", "", 250.0, System.currentTimeMillis()),
                TransactionEntity(2, "Cafe", "Cafe", "", 300.0, lastMonth)
            )
        )
        assertEquals(1 to 250.0, stats)

        viewModel.selectedIndividualIds.value = emptySet()
        viewModel.confirmIndividualsForSplit()
        assertEquals("Select at least 1 person to split with", viewModel.snackbarMessage.value)

        viewModel.updateGroupMembers("g1", emptyList())
        assertEquals("Select at least 1 member for the group", viewModel.snackbarMessage.value)

        viewModel.openRecordCashScreen()
        viewModel.navigateTo(ScreenState.SCANNER)
        viewModel.setDraftPayee("Store", "store@upi")
        assertEquals(ScreenState.RECORD_CASH, viewModel.currentScreen.value)
        assertTrue(viewModel.navigateBack())
        assertEquals(ScreenState.HOME, viewModel.currentScreen.value)

        viewModel.clearSnackbar()
        assertNull(viewModel.snackbarMessage.value)

        jobs.forEach { it.cancel() }
    }

    @Test
    fun upiQrParserAndOnQrScannedAutofillDetails() = runTest(testDispatcher) {
        val jobs = listOf(
            launch { viewModel.customContacts.collect {} },
            launch { viewModel.allTransactions.collect {} }
        )

        val realQr = com.example.util.UpiQrParser.parse(
            "upi://pay?pa=ramesh@okaxis&pn=Ramesh%20Kirana&am=250.00&tn=Milk&cu=INR"
        )
        assertNotNull(realQr)
        assertEquals("ramesh@okaxis", realQr!!.upiId)
        assertEquals("Ramesh Kirana", realQr.payeeName)
        assertEquals("250", realQr.amount)
        assertEquals("Milk", realQr.note)
        assertFalse(realQr.isGenericName)

        // Generic Paytm QR strips boilerplate note & flags generic name
        val paytm = com.example.util.UpiQrParser.parse(
            "upi://pay?pa=paytmqr5ft5ne@ptys&pn=Paytm&tn=Verified Paytm Account"
        )
        assertNotNull(paytm)
        assertTrue(paytm!!.isGenericName)
        assertEquals("", paytm.note)

        // Auto-learn UPI ID -> name from a previous transaction
        repo.insertTransaction(
            TransactionEntity(
                title = "Chai Stall",
                payeeName = "Chai Stall",
                payeeUpiId = "paytmqr5ft5ne@ptys",
                amount = 20.0,
                timestamp = System.currentTimeMillis(),
                location = "FC Road, Pune",
                latitude = 18.5204,
                longitude = 73.8567
            )
        )
        awaitUntil { viewModel.allTransactions.value.size == 1 }
        assertEquals(18.5204, viewModel.allTransactions.value.first().latitude!!, 0.0001)
        assertEquals(73.8567, viewModel.allTransactions.value.first().longitude!!, 0.0001)

        viewModel.navigateTo(ScreenState.SCANNER)
        viewModel.onQrScanned(paytm.payeeName, paytm.upiId, paytm.amount, paytm.note)
        assertEquals(ScreenState.ENTER_AMOUNT, viewModel.currentScreen.value)
        assertEquals("Chai Stall", viewModel.draftPayment.value.payeeName)
        assertEquals("paytmqr5ft5ne@ptys", viewModel.draftPayment.value.payeeUpiId)
        assertEquals("", viewModel.draftPayment.value.note)

        // Device contact name match wins over generic QR name
        viewModel.navigateTo(ScreenState.SCANNER)
        viewModel.onQrScanned("Paytm", "9876543210@paytm", deviceContactName = "Amit Sharma")
        assertEquals("Amit Sharma", viewModel.draftPayment.value.payeeName)

        // Saved PayDex contact overrides everything
        viewModel.addOrUpdateContact("Corner Tea", "paytmqr5ft5ne@ptys", "", "#7B5CF5")
        awaitUntil { viewModel.customContacts.value.size == 1 }
        viewModel.openRecordCashScreen()
        viewModel.updateDraftAmount("180")
        viewModel.navigateTo(ScreenState.SCANNER)
        viewModel.onQrScanned(paytm.payeeName, paytm.upiId)
        assertEquals(ScreenState.RECORD_CASH, viewModel.currentScreen.value)
        assertEquals("Corner Tea", viewModel.draftPayment.value.payeeName)
        assertEquals("180", viewModel.draftPayment.value.amountText)

        // Unknown generic QR leaves name empty so user can rename once cleanly
        viewModel.navigateTo(ScreenState.SCANNER)
        viewModel.onQrScanned("Paytm", "unknownqr@ptys")
        assertEquals("", viewModel.draftPayment.value.payeeName)

        // Coordinates persist on saveCashTransaction
        viewModel.openRecordCashScreen()
        viewModel.updateDraftLocationWithCoords("Baner, Pune", 18.5590, 73.7868)
        viewModel.saveCashTransaction(150.0, "Bakery", "Food & Drink", "", "Baner, Pune", System.currentTimeMillis())
        awaitUntil { viewModel.allTransactions.value.size == 2 }
        val bakery = viewModel.allTransactions.value.first { it.payeeName == "Bakery" }
        assertEquals(18.5590, bakery.latitude!!, 0.0001)
        assertEquals(73.7868, bakery.longitude!!, 0.0001)

        assertNull(com.example.util.UpiQrParser.parse("https://example.com"))

        jobs.forEach { it.cancel() }
    }

    @Test
    fun appSettingsAmoledCsvExportAndClearAllDataWork() = runTest(testDispatcher) {
        val jobs = listOf(
            launch { viewModel.allTransactions.collect {} },
            launch { viewModel.customContacts.collect {} }
        )

        assertFalse(viewModel.appSettings.value.amoledMode)
        assertFalse(viewModel.appSettings.value.outlineMode)
        viewModel.updateAmoledMode(true)
        viewModel.updateOutlineMode(true)
        viewModel.updateAutoLearnQrNames(false)
        viewModel.updateHapticsEnabled(false)
        viewModel.completeSetup("Test", "test@upi", "GPay")

        val reloaded = repo.loadAppSettings()
        assertTrue(reloaded.amoledMode)
        assertTrue(reloaded.outlineMode)
        assertFalse(reloaded.autoLearnQrNames)
        assertFalse(reloaded.hapticsEnabled)
        assertTrue(reloaded.setupCompleted)

        // Turning off Pure Black automatically turns off Outline Mode
        viewModel.updateAmoledMode(false)
        assertFalse(viewModel.appSettings.value.outlineMode)

        repo.insertTransaction(
            TransactionEntity(
                title = "Coffee",
                payeeName = "Coffee Shop",
                payeeUpiId = "coffee@upi",
                amount = 120.0,
                timestamp = 1700000000000L,
                location = "Pune",
                latitude = 18.52,
                longitude = 73.85
            )
        )
        awaitUntil { viewModel.allTransactions.value.size == 1 }
        val csv = repo.buildTransactionsCsv(viewModel.allTransactions.value)
        assertTrue(csv.contains("Coffee Shop"))
        assertTrue(csv.contains("18.52"))

        viewModel.clearAllData()
        awaitUntil { viewModel.allTransactions.value.isEmpty() }
        assertTrue(viewModel.customContacts.value.isEmpty())

        jobs.forEach { it.cancel() }
    }

    @Test
    fun offlineAccountCreateLogoutAndSignInRestoresAllData() = runTest(testDispatcher) {
        val jobs = listOf(
            launch { viewModel.allTransactions.collect {} },
            launch { viewModel.allSplitShares.collect {} },
            launch { viewModel.customContacts.collect {} },
            launch { viewModel.customGroups.collect {} }
        )

        context.getSharedPreferences("paydex_accounts", Context.MODE_PRIVATE).edit().clear().commit()
        viewModel.refreshSavedAccounts()

        var createErr: String? = null
        viewModel.createAccountAndCompleteSetup(
            name = "Aarav",
            identifier = "aarav@mail.com",
            upiId = "aarav@okaxis",
            defaultApp = "Slice",
            pin = "1234",
            amoledMode = true,
            onError = { createErr = it }
        )
        assertNull(createErr)
        assertEquals("aarav@mail.com", viewModel.activeAccount.value?.identifier)
        assertTrue(viewModel.appSettings.value.amoledMode)
        assertEquals("Slice", viewModel.userProfile.value.defaultApp)

        // Add real data: contact, group, custom app, transaction
        viewModel.addOrUpdateContact("Maya", "maya@upi", "", "#2B9BE8")
        awaitUntil { viewModel.customContacts.value.size == 1 }
        val mayaId = viewModel.customContacts.value.first().id
        viewModel.createGroup("Flatmates", "#6DD400", listOf(mayaId))
        viewModel.addCustomPaymentApp("MyBank")
        viewModel.saveCashTransaction(
            amount = 450.0,
            payeeName = "Dinner",
            category = "Food & Drink",
            note = "Offline test",
            location = "Pune",
            timestamp = 1700000000123L,
            paymentApp = "Slice"
        )
        awaitUntil { viewModel.allTransactions.value.size == 1 && viewModel.customGroups.value.size == 1 }

        // Logout saves snapshot offline and resets active session + Room tables
        viewModel.logoutAndSaveOffline()
        awaitUntil {
            viewModel.allTransactions.value.isEmpty() &&
                viewModel.customContacts.value.isEmpty() &&
                viewModel.customGroups.value.isEmpty() &&
                viewModel.activeAccount.value == null
        }
        assertTrue(viewModel.customContacts.value.isEmpty())
        assertTrue(viewModel.customGroups.value.isEmpty())
        assertTrue(viewModel.setupStartAtLogin.value)
        assertTrue(viewModel.showSetupOverride.value)
        assertEquals(1, viewModel.savedAccounts.value.size)
        assertEquals(1, viewModel.savedAccounts.value.first().transactionCount)

        // Wrong PIN rejected
        var wrongPinErr: String? = null
        viewModel.signInAndRestoreAccount("aarav@mail.com", "9999", onError = { wrongPinErr = it })
        assertEquals("Incorrect PIN", wrongPinErr)
        assertNull(viewModel.activeAccount.value)

        // Right PIN restores every single table, profile, custom app, and setting
        var signInErr: String? = null
        viewModel.signInAndRestoreAccount("aarav@mail.com", "1234", onError = { signInErr = it })
        assertNull(signInErr)
        awaitUntil {
            viewModel.allTransactions.value.size == 1 &&
                viewModel.customContacts.value.size == 1 &&
                viewModel.customGroups.value.size == 1
        }
        assertEquals("Aarav", viewModel.userProfile.value.name)
        assertEquals("Slice", viewModel.userProfile.value.defaultApp)
        assertTrue(viewModel.appSettings.value.amoledMode)
        assertTrue(viewModel.customPaymentApps.value.contains("MyBank"))
        assertEquals(450.0, viewModel.allTransactions.value.first().amount, 0.01)
        assertFalse(viewModel.showSetupOverride.value)

        // Round-trip JSON export/import check
        val snap = repo.captureSnapshot()
        val json = repo.accountManager.exportSnapshotJson(snap)
        val decoded = repo.accountManager.importSnapshotJson(json)
        assertNotNull(decoded)
        assertEquals(1, decoded!!.transactions.size)
        assertEquals("Aarav", decoded.profile.name)

        jobs.forEach { it.cancel() }
    }

    @Test
    fun gpayStyleSplitAutoAdjustsLocksYouAndSupportsShares() = runTest(testDispatcher) {
        val jobs = listOf(
            launch { viewModel.customContacts.collect {} },
            launch { viewModel.allTransactions.collect {} },
            launch { viewModel.allSplitShares.collect {} }
        )

        viewModel.addOrUpdateContact("A", "a@upi", "", "#7B5CF5")
        viewModel.addOrUpdateContact("B", "b@upi", "", "#2B9BE8")
        awaitUntil { viewModel.customContacts.value.size == 2 }

        viewModel.openRecordCashScreen()
        viewModel.updateDraftAmount("600")
        viewModel.selectedIndividualIds.value = viewModel.customContacts.value.map { it.id }.toSet()
        viewModel.confirmIndividualsForSplit()

        // 3 participants initially: A (200), B (200), You (200)
        assertEquals(3, viewModel.draftPayment.value.participants.size)
        assertEquals(200.0, viewModel.draftPayment.value.participants.first().shareAmount, 0.01)

        // Unselecting "You" is ignored (locked ON)
        val youIndex = viewModel.draftPayment.value.participants.indexOfFirst { it.isCurrentUser }
        viewModel.toggleParticipantIncluded(youIndex)
        assertTrue(viewModel.draftPayment.value.participants[youIndex].isIncluded)

        // Unselecting A auto-adjusts B and You to 300 each
        val aIndex = viewModel.draftPayment.value.participants.indexOfFirst { !it.isCurrentUser }
        viewModel.toggleParticipantIncluded(aIndex)
        assertFalse(viewModel.draftPayment.value.participants[aIndex].isIncluded)
        assertEquals(0.0, viewModel.draftPayment.value.participants[aIndex].shareAmount, 0.01)
        assertEquals(300.0, viewModel.draftPayment.value.participants[youIndex].shareAmount, 0.01)

        // Re-include A and test Shares mode (A=2, B=1, You=1 => 300, 150, 150)
        viewModel.toggleParticipantIncluded(aIndex)
        viewModel.setSplitMode(com.example.ui.viewmodel.SplitMode.SHARES)
        viewModel.updateShareCount(aIndex, +1)
        assertEquals(2, viewModel.draftPayment.value.participants[aIndex].shares)
        assertEquals(300.0, viewModel.draftPayment.value.participants[aIndex].shareAmount, 0.01)
        assertEquals(150.0, viewModel.draftPayment.value.participants[youIndex].shareAmount, 0.01)

        // Unselect B => only A (2 shares = 400) and You (1 share = 200) are saved to Room
        val bIndex = viewModel.draftPayment.value.participants.indexOfFirst { !it.isCurrentUser && it.contact.id != viewModel.draftPayment.value.participants[aIndex].contact.id }
        viewModel.toggleParticipantIncluded(bIndex)
        assertEquals(400.0, viewModel.draftPayment.value.participants[aIndex].shareAmount, 0.01)
        assertEquals(200.0, viewModel.draftPayment.value.participants[youIndex].shareAmount, 0.01)

        viewModel.confirmSplit()
        viewModel.saveCashTransaction(600.0, "Cafe", "Food & Drink", "", "Pune", System.currentTimeMillis())
        awaitUntil { viewModel.allSplitShares.value.size == 2 }
        assertEquals(2, viewModel.allSplitShares.value.size)

        jobs.forEach { it.cancel() }
    }
}
