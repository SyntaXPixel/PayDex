package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ButtonDefaults
import com.example.util.ContactsHelper
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.ThemedProfileAvatar
import coil.compose.AsyncImage
import com.example.ui.theme.AmberOwed
import com.example.ui.theme.ErrorColor
import com.example.ui.theme.GreenSettled
import com.example.ui.theme.OnSurface
import com.example.ui.theme.OnSurfaceVariant
import com.example.ui.theme.OutlineVariant
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PureBlack
import com.example.ui.theme.SecondaryBlue
import com.example.ui.theme.SurfaceContainer
import com.example.ui.theme.SurfaceContainerHigh
import com.example.ui.theme.SurfaceContainerHighest
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceWhite
import com.example.ui.viewmodel.PayDexViewModel
import com.example.util.UpiAppsHelper
import java.text.DecimalFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSettingsSheet(
    viewModel: PayDexViewModel,
    modifier: Modifier = Modifier
) {
    val profile by viewModel.userProfile.collectAsStateWithLifecycle()
    val activeAccount by viewModel.activeAccount.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val installedApps = remember(context) { UpiAppsHelper.getInstalledUpiApps(context) }
    var name by remember(profile) { mutableStateOf(profile.name) }
    var upiId by remember(profile) { mutableStateOf(profile.upiId) }
    var defaultApp by remember(profile) { mutableStateOf(profile.defaultApp) }

    ModalBottomSheet(
        onDismissRequest = { viewModel.closeProfileSheet() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = SurfaceDark,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp)
                .navigationBarsPadding()
                .imePadding()
                .padding(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ThemedProfileAvatar(
                        onClick = {},
                        size = 48.dp,
                        testTag = "profile_modal_avatar"
                    )
                    Column {
                        Text(
                            text = activeAccount?.displayName ?: "Profile",
                            style = MaterialTheme.typography.headlineMedium,
                            color = OnSurface,
                            fontWeight = FontWeight.ExtraBold
                        )
                        if (activeAccount != null) {
                            Text(
                                text = "${activeAccount!!.identifier} • Saved offline",
                                style = MaterialTheme.typography.labelSmall,
                                color = GreenSettled
                            )
                        }
                    }
                }

                IconButton(onClick = { viewModel.closeProfileSheet() }) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = OnSurfaceVariant)
                }
            }

            // Your Name
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("YOUR NAME", style = MaterialTheme.typography.labelSmall, color = OnSurfaceVariant, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(SurfaceContainerHighest)
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Filled.Person, contentDescription = null, tint = PrimaryPurple, modifier = Modifier.size(20.dp))
                    BasicTextField(
                        value = name,
                        onValueChange = { name = it },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = OnSurface, fontWeight = FontWeight.Bold),
                        cursorBrush = SolidColor(PrimaryPurple),
                        modifier = Modifier.weight(1f),
                        decorationBox = { inner ->
                            if (name.isEmpty()) Text("Enter your name", color = OnSurfaceVariant.copy(alpha = 0.5f))
                            inner()
                        }
                    )
                }
            }

            // Personal UPI ID (included in Nudge payment links)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("YOUR PERSONAL UPI ID (FOR NUDGE LINKS)", style = MaterialTheme.typography.labelSmall, color = OnSurfaceVariant, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(SurfaceContainerHighest)
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, tint = GreenSettled, modifier = Modifier.size(20.dp))
                    BasicTextField(
                        value = upiId,
                        onValueChange = { upiId = it },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = OnSurface, fontWeight = FontWeight.Bold),
                        cursorBrush = SolidColor(PrimaryPurple),
                        modifier = Modifier.weight(1f),
                        decorationBox = { inner ->
                            if (upiId.isEmpty()) Text("e.g. name@okaxis", color = OnSurfaceVariant.copy(alpha = 0.5f))
                            inner()
                        }
                    )
                }
            }

            // Default Payment App
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("DEFAULT HAND-OFF APP (${installedApps.size})", style = MaterialTheme.typography.labelSmall, color = OnSurfaceVariant, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val appOptions = buildList {
                        installedApps.forEach { add(it.shortName to it.icon) }
                        add("Cash" to null)
                    }
                    appOptions.forEach { (app, iconBmp) ->
                        val isSel = defaultApp == app
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (isSel) PrimaryPurple else SurfaceContainer)
                                .border(1.dp, if (isSel) PrimaryPurple else OutlineVariant, CircleShape)
                                .clickable { defaultApp = app }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (iconBmp != null) {
                                Image(
                                    bitmap = iconBmp,
                                    contentDescription = app,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                )
                            }
                            Text(
                                text = app,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isSel) SurfaceWhite else OnSurface,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(CircleShape)
                    .background(PrimaryPurple)
                    .clickable { viewModel.updateUserProfile(name, upiId, defaultApp) }
                    .testTag("save_profile_button"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Save",
                    style = MaterialTheme.typography.titleMedium,
                    color = SurfaceWhite,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsCenterSheet(
    viewModel: PayDexViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val allShares by viewModel.allSplitShares.collectAsStateWithLifecycle()
    val allTransactions by viewModel.allTransactions.collectAsStateWithLifecycle()
    val df = DecimalFormat("#,##0")

    val pendingRecoveries = allShares.filter { !it.isCurrentUser && !it.isSettled }
    val pendingPayables = allTransactions.filter { !it.isOwedToUser && !it.isSettled && it.transactionType != "SPLIT" }
    val directReceivables = allTransactions.filter { it.isOwedToUser && !it.isSettled && it.transactionType != "SPLIT" }

    ModalBottomSheet(
        onDismissRequest = { viewModel.closeNotificationsSheet() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = SurfaceDark,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .navigationBarsPadding()
                .padding(bottom = 12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = PrimaryPurple, modifier = Modifier.size(26.dp))
                    Text(
                        text = "Alerts",
                        style = MaterialTheme.typography.headlineMedium,
                        color = OnSurface,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                IconButton(onClick = { viewModel.closeNotificationsSheet() }) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = OnSurfaceVariant)
                }
            }

            if (pendingPayables.isEmpty() && pendingRecoveries.isEmpty() && directReceivables.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(SurfaceContainer)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "All clear",
                        style = MaterialTheme.typography.bodyMedium,
                        color = OnSurfaceVariant
                    )
                }
            }

            // Payables You Owe
            pendingPayables.forEach { tx ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(SurfaceContainer)
                        .border(1.dp, AmberOwed.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                        .clickable {
                            viewModel.closeNotificationsSheet()
                            viewModel.selectTransactionForDetails(tx.id)
                        }
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("You Owe ${tx.payeeName}", style = MaterialTheme.typography.titleMedium, color = AmberOwed, fontWeight = FontWeight.Bold)
                        Text("${tx.title} • ₹${df.format(tx.amount)}", style = MaterialTheme.typography.bodySmall, color = OnSurface)
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(AmberOwed)
                            .clickable {
                                viewModel.payAndSettleTransaction(context, tx)
                                viewModel.closeNotificationsSheet()
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Filled.Payment, contentDescription = null, tint = PureBlack, modifier = Modifier.size(14.dp))
                            Text("Pay Now", style = MaterialTheme.typography.labelSmall, color = PureBlack, fontWeight = FontWeight.Black)
                        }
                    }
                }
            }

            // Pending Split Recoveries
            pendingRecoveries.forEach { share ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(SurfaceContainer)
                        .border(1.dp, PrimaryPurple.copy(alpha = 0.3f), RoundedCornerShape(18.dp))
                        .clickable {
                            viewModel.closeNotificationsSheet()
                            viewModel.openSplitBreakdown(share.transactionId)
                        }
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${share.participantName} owes you ₹${df.format(share.shareAmount)}", style = MaterialTheme.typography.titleMedium, color = OnSurface, fontWeight = FontWeight.Bold)
                        Text("Pending split share", style = MaterialTheme.typography.labelSmall, color = PrimaryPurple)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(AmberOwed.copy(alpha = 0.2f))
                                .clickable { viewModel.nudgeParticipant(context, share) }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Nudge", tint = AmberOwed, modifier = Modifier.size(14.dp))
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(GreenSettled)
                                .clickable { viewModel.toggleSplitSettlement(share) }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("Settle", style = MaterialTheme.typography.labelSmall, color = PureBlack, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Direct Receivables
            directReceivables.forEach { tx ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(SurfaceContainer)
                        .border(1.dp, SecondaryBlue.copy(alpha = 0.3f), RoundedCornerShape(18.dp))
                        .clickable {
                            viewModel.closeNotificationsSheet()
                            viewModel.selectTransactionForDetails(tx.id)
                        }
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${tx.payeeName} owes ₹${df.format(tx.amount)}", style = MaterialTheme.typography.titleMedium, color = OnSurface, fontWeight = FontWeight.Bold)
                        Text(tx.note.ifBlank { tx.category }, style = MaterialTheme.typography.labelSmall, color = OnSurfaceVariant)
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(GreenSettled)
                            .clickable { viewModel.toggleTransactionSettled(tx) }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Filled.Check, contentDescription = null, tint = PureBlack, modifier = Modifier.size(12.dp))
                            Text("Mark Settled", style = MaterialTheme.typography.labelSmall, color = PureBlack, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwitchPayeeSheet(
    viewModel: PayDexViewModel,
    modifier: Modifier = Modifier
) {
    val draft by viewModel.draftPayment.collectAsStateWithLifecycle()
    val contacts by viewModel.customContacts.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var customName by remember(draft) { mutableStateOf(draft.payeeName) }
    var customUpi by remember(draft) { mutableStateOf(draft.payeeUpiId) }

    val contactPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri = result.data?.data
            if (uri != null) {
                val match = ContactsHelper.readPickedContact(context, uri)
                if (match != null) {
                    customName = match.name
                    if (customUpi.isBlank() && match.phone.isNotBlank()) {
                        val digits = match.phone.filter { it.isDigit() }.takeLast(10)
                        if (digits.length == 10) customUpi = "$digits@upi"
                    }
                }
            }
        }
    }

    fun launchPhoneContacts() {
        try {
            val intent = Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)
            contactPickerLauncher.launch(intent)
        } catch (_: Exception) {
            viewModel.showToastMessage("Could not open contacts")
        }
    }

    val contactPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchPhoneContacts()
        else viewModel.showToastMessage("Contacts permission required")
    }

    ModalBottomSheet(
        onDismissRequest = { viewModel.closeSwitchPayeeSheet() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = SurfaceDark,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .navigationBarsPadding()
                .imePadding()
                .padding(bottom = 12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Payee",
                    style = MaterialTheme.typography.headlineMedium,
                    color = OnSurface,
                    fontWeight = FontWeight.ExtraBold
                )
                IconButton(onClick = { viewModel.closeSwitchPayeeSheet() }) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = OnSurfaceVariant)
                }
            }

            // Custom Payee & UPI ID Input
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("CUSTOM MERCHANT / UPI ID", style = MaterialTheme.typography.labelSmall, color = OnSurfaceVariant, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Phone Contacts",
                        style = MaterialTheme.typography.labelSmall,
                        color = PrimaryPurple,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                if (ContactsHelper.hasPermission(context)) launchPhoneContacts()
                                else contactPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                BasicTextField(
                    value = customName,
                    onValueChange = { customName = it },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = OnSurface, fontWeight = FontWeight.Bold),
                    cursorBrush = SolidColor(PrimaryPurple),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(SurfaceContainerHighest)
                        .padding(14.dp),
                    decorationBox = { inner ->
                        if (customName.isEmpty()) Text("Merchant or person name", color = OnSurfaceVariant.copy(alpha = 0.5f))
                        inner()
                    }
                )
                BasicTextField(
                    value = customUpi,
                    onValueChange = { customUpi = it },
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = PrimaryPurple, fontWeight = FontWeight.Bold),
                    cursorBrush = SolidColor(PrimaryPurple),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(SurfaceContainerHighest)
                        .padding(14.dp),
                    decorationBox = { inner ->
                        if (customUpi.isEmpty()) Text("UPI ID (e.g. merchant@upi)", color = OnSurfaceVariant.copy(alpha = 0.5f))
                        inner()
                    }
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(CircleShape)
                        .background(AmberOwed)
                        .clickable {
                            if (customName.isBlank()) {
                                viewModel.showToastMessage("Please enter a payee name")
                            } else {
                                viewModel.setDraftPayee(customName, customUpi)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text("Use Custom Payee", style = MaterialTheme.typography.titleSmall, color = PureBlack, fontWeight = FontWeight.Black)
                }
            }

            // Quick Pick from Contacts
            if (contacts.isNotEmpty()) {
                Text("CONTACTS", style = MaterialTheme.typography.labelSmall, color = OnSurfaceVariant, fontWeight = FontWeight.Bold)
                contacts.forEach { contact ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(SurfaceContainer)
                            .clickable {
                                viewModel.setDraftPayee(contact.name, contact.upiId)
                            }
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(contact.name, style = MaterialTheme.typography.bodyLarge, color = OnSurface, fontWeight = FontWeight.Bold)
                            Text(contact.upiId, style = MaterialTheme.typography.labelSmall, color = OnSurfaceVariant)
                        }
                        Text("Pick", style = MaterialTheme.typography.labelMedium, color = PrimaryPurple, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun ReceiptViewerModal(
    viewModel: PayDexViewModel,
    modifier: Modifier = Modifier
) {
    val tx by viewModel.selectedTransaction.collectAsStateWithLifecycle()
    val receiptUri = tx?.receiptUri

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            viewModel.attachReceiptToSelectedTransaction(uri.toString())
        }
    }

    Dialog(onDismissRequest = { viewModel.closeReceiptViewerModal() }) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(SurfaceDark)
                .border(1.dp, OutlineVariant.copy(alpha = 0.4f), RoundedCornerShape(28.dp))
                .padding(24.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Receipt",
                        style = MaterialTheme.typography.titleLarge,
                        color = OnSurface,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = { viewModel.closeReceiptViewerModal() }) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = OnSurfaceVariant)
                    }
                }

                // Receipt Preview Area
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 220.dp, max = 460.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(SurfaceContainerHigh)
                        .border(1.dp, OutlineVariant.copy(alpha = 0.3f), RoundedCornerShape(18.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (receiptUri != null && (receiptUri.startsWith("content://") || receiptUri.startsWith("http") || receiptUri.startsWith("file://"))) {
                        AsyncImage(
                            model = receiptUri,
                            contentDescription = "Receipt Image",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 220.dp, max = 460.dp)
                        )
                    } else if (receiptUri != null) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, tint = GreenSettled, modifier = Modifier.size(56.dp))
                            Text("Digital Receipt Indexed", style = MaterialTheme.typography.titleMedium, color = OnSurface, fontWeight = FontWeight.Bold)
                            Text("Payee: ${tx?.payeeName ?: ""} • ₹${tx?.amount?.toInt() ?: 0}", style = MaterialTheme.typography.labelSmall, color = OnSurfaceVariant)
                        }
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = PrimaryPurple, modifier = Modifier.size(48.dp))
                            Text("No receipt photo attached yet", style = MaterialTheme.typography.bodyMedium, color = OnSurfaceVariant)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(CircleShape)
                            .background(PrimaryPurple)
                            .clickable { photoPickerLauncher.launch("image/*") },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (receiptUri != null) "Change Photo" else "Pick Receipt Photo",
                            style = MaterialTheme.typography.labelLarge,
                            color = SurfaceWhite,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (receiptUri != null) {
                        IconButton(
                            onClick = {
                                viewModel.attachReceiptToSelectedTransaction(null)
                                viewModel.closeReceiptViewerModal()
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(SurfaceContainerHigh)
                        ) {
                            Icon(Icons.Filled.Delete, contentDescription = "Remove Receipt", tint = ErrorColor)
                        }
                    }
                }
            }
        }
    }
}
