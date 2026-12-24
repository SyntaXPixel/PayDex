package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.PayDexMotion
import com.example.ui.theme.AmberOwed
import com.example.ui.theme.ErrorColor
import com.example.ui.theme.GreenSettled
import com.example.ui.theme.HankenGrotesk
import com.example.ui.theme.LocalOutlineMode
import com.example.ui.theme.OnSurface
import com.example.ui.theme.OnSurfaceVariant
import com.example.ui.theme.OutlineVariant
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PureBlack
import com.example.ui.theme.SecondaryBlue
import com.example.ui.theme.SurfaceContainer
import com.example.ui.theme.SurfaceContainerHigh
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TrueBlack
import com.example.ui.theme.amoledBorder
import com.example.ui.theme.amoledCanvas
import com.example.ui.theme.amoledSurface
import com.example.ui.theme.neutralSurface
import com.example.ui.viewmodel.PayDexViewModel
import com.example.ui.viewmodel.SplitMode
import java.text.DecimalFormat
import kotlin.math.abs

@Composable
fun SplitPaymentScreen(
    viewModel: PayDexViewModel,
    modifier: Modifier = Modifier
) {
    val draft by viewModel.draftPayment.collectAsStateWithLifecycle()
    val outlineOnly = LocalOutlineMode.current
    val df = remember { DecimalFormat("#0.00") }
    val pctDf = remember { DecimalFormat("#0.##") }

    val isPreviewTotal = draft.amountText.toDoubleOrNull()?.let { it <= 0.0 } ?: true
    val totalAmount = draft.amountText.toDoubleOrNull()?.takeIf { it > 0.0 } ?: 500.0
    val includedList = draft.participants.filter { it.isIncluded || it.isCurrentUser }
    val assignedTotal = includedList.sumOf { it.shareAmount }
    val assignedPercent = includedList.sumOf { it.percent }
    val diff = assignedTotal - totalAmount
    val isExact = abs(diff) <= 0.5
    val isOver = diff > 0.5
    val progress = if (totalAmount > 0) (assignedTotal / totalAmount).toFloat().coerceIn(0f, 1f) else 1f
    val animatedProgress by animateFloatAsState(targetValue = progress, label = "split_progress")

    val modeTitle = when (draft.splitMode) {
        SplitMode.EQUAL -> "Split evenly"
        SplitMode.MANUAL -> "Split by amounts"
        SplitMode.SHARES -> "Split by shares"
        SplitMode.PERCENT -> "Split by percentages"
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(amoledCanvas())
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(bottom = 148.dp)
        ) {
            // Top App Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { viewModel.navigateBack() },
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(neutralSurface(SurfaceContainerHigh))
                        .testTag("split_payment_back")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = OnSurface
                    )
                }

                Text(
                    text = "Split",
                    style = MaterialTheme.typography.headlineMedium,
                    color = OnSurface,
                    fontWeight = FontWeight.ExtraBold
                )

                IconButton(
                    onClick = { viewModel.resetSplitShares() },
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(neutralSurface(SurfaceContainerHigh))
                        .testTag("split_payment_reset")
                ) {
                    Icon(
                        imageVector = Icons.Filled.RestartAlt,
                        contentDescription = "Reset",
                        tint = OnSurface
                    )
                }
            }

            // Centered GPay-style Total Amount & Note Pill
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Enter amount to split",
                    style = MaterialTheme.typography.labelLarge,
                    color = OnSurfaceVariant
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "₹",
                        fontFamily = HankenGrotesk,
                        fontWeight = FontWeight.Black,
                        fontSize = 46.sp,
                        color = OnSurface.copy(alpha = 0.72f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    BasicTextField(
                        value = draft.amountText,
                        onValueChange = { viewModel.updateDraftAmount(it) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        textStyle = TextStyle(
                            fontFamily = HankenGrotesk,
                            fontWeight = FontWeight.Black,
                            fontSize = 46.sp,
                            color = OnSurface
                        ),
                        cursorBrush = SolidColor(PrimaryPurple),
                        singleLine = true,
                        modifier = Modifier
                            .width(IntrinsicSize.Min)
                            .defaultMinSize(minWidth = 44.dp)
                            .widthIn(max = 260.dp),
                        decorationBox = { inner ->
                            if (draft.amountText.isEmpty()) {
                                Text(
                                    text = "500",
                                    fontFamily = HankenGrotesk,
                                    fontSize = 46.sp,
                                    fontWeight = FontWeight.Black,
                                    color = OnSurface.copy(alpha = 0.3f)
                                )
                            }
                            inner()
                        }
                    )
                }

                // "What's this for?" note pill
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(neutralSurface(SurfaceContainerHigh))
                        .border(1.dp, OutlineVariant.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 16.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BasicTextField(
                        value = draft.note,
                        onValueChange = { viewModel.updateDraftNote(it) },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = OnSurface,
                            textAlign = TextAlign.Center,
                            fontWeight = FontWeight.SemiBold
                        ),
                        cursorBrush = SolidColor(PrimaryPurple),
                        singleLine = true,
                        modifier = Modifier.widthIn(min = 120.dp, max = 220.dp),
                        decorationBox = { inner ->
                            if (draft.note.isEmpty()) {
                                Text(
                                    text = "What's this for?",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = OnSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                            inner()
                        }
                    )
                }

                if (isPreviewTotal) {
                    Text(
                        text = "Using ₹500 preview",
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberOwed
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 4 GPay-Style Icon Mode Tabs: Evenly, 123, Shares (Pie), %
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                SplitIconTab(
                    selected = draft.splitMode == SplitMode.EQUAL,
                    onClick = { viewModel.setSplitMode(SplitMode.EQUAL) },
                    modifier = Modifier.weight(1f)
                ) { tint ->
                    Icon(Icons.Filled.Groups, contentDescription = "Equal", tint = tint, modifier = Modifier.size(22.dp))
                }
                SplitIconTab(
                    selected = draft.splitMode == SplitMode.MANUAL,
                    onClick = { viewModel.setSplitMode(SplitMode.MANUAL) },
                    modifier = Modifier.weight(1f)
                ) { tint ->
                    Text(
                        text = "123",
                        fontFamily = HankenGrotesk,
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp,
                        color = tint
                    )
                }
                SplitIconTab(
                    selected = draft.splitMode == SplitMode.SHARES,
                    onClick = { viewModel.setSplitMode(SplitMode.SHARES) },
                    modifier = Modifier.weight(1f)
                ) { tint ->
                    Icon(Icons.Filled.PieChart, contentDescription = "Shares", tint = tint, modifier = Modifier.size(22.dp))
                }
                SplitIconTab(
                    selected = draft.splitMode == SplitMode.PERCENT,
                    onClick = { viewModel.setSplitMode(SplitMode.PERCENT) },
                    modifier = Modifier.weight(1f)
                ) { tint ->
                    Icon(Icons.Filled.Percent, contentDescription = "Percent", tint = tint, modifier = Modifier.size(22.dp))
                }
            }

            HorizontalDivider(color = OutlineVariant.copy(alpha = 0.25f))

            // Mode title + included count
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = modeTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = OnSurface,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${includedList.size} selected",
                    style = MaterialTheme.typography.labelSmall,
                    color = SecondaryBlue,
                    fontWeight = FontWeight.Bold
                )
            }

            // Participant Rows (You is locked ON — NO unselect!)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                draft.participants.forEachIndexed { index, participant ->
                    val included = participant.isIncluded || participant.isCurrentUser
                    val rowAlpha = if (included) 1f else 0.45f

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(rowAlpha)
                            .clickable(enabled = !participant.isCurrentUser) {
                                viewModel.toggleParticipantIncluded(index)
                            }
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left: Checkbox (or locked badge for You) + Avatar + Name
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            if (participant.isCurrentUser) {
                                // "You" is locked included — NO unselect checkbox
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(SecondaryBlue.copy(alpha = 0.22f))
                                        .border(1.5.dp, SecondaryBlue, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = "Always included",
                                        tint = SecondaryBlue,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(if (included) PrimaryPurple else Color.Transparent)
                                        .border(
                                            width = 2.dp,
                                            color = if (included) PrimaryPurple else OutlineVariant,
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (included) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = "Included",
                                            tint = PureBlack,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(if (participant.isCurrentUser) SecondaryBlue else SurfaceContainerHigh),
                                contentAlignment = Alignment.Center
                            ) {
                                if (participant.isCurrentUser) {
                                    Text(
                                        text = "Y",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = SurfaceWhite,
                                        fontWeight = FontWeight.Black
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.Person,
                                        contentDescription = participant.contact.name,
                                        tint = PrimaryPurple,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }

                            Column(modifier = Modifier.padding(end = 8.dp)) {
                                Text(
                                    text = if (participant.isCurrentUser) "You" else participant.contact.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = OnSurface,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (draft.splitMode == SplitMode.SHARES || draft.splitMode == SplitMode.PERCENT) {
                                    Text(
                                        text = "₹${df.format(participant.shareAmount)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (included) GreenSettled else OnSurfaceVariant,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        // Right: Mode-specific control
                        when (draft.splitMode) {
                            SplitMode.EQUAL -> {
                                Text(
                                    text = "₹${df.format(if (included) participant.shareAmount else 0.0)}",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = OnSurface,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            SplitMode.MANUAL -> {
                                if (!included) {
                                    Text(
                                        text = "₹0.00",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = OnSurfaceVariant,
                                        fontWeight = FontWeight.Bold
                                    )
                                } else {
                                    var manualText by remember(participant.contact.id, draft.splitMode, includedList.size) {
                                        mutableStateOf(DecimalFormat("#.##").format(participant.shareAmount))
                                    }
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(neutralSurface(SurfaceContainerHigh))
                                            .border(1.dp, OutlineVariant.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                            .padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("₹", style = MaterialTheme.typography.titleSmall, color = OnSurfaceVariant, fontWeight = FontWeight.Bold)
                                        Spacer(modifier = Modifier.width(3.dp))
                                        BasicTextField(
                                            value = manualText,
                                            onValueChange = { raw ->
                                                val clean = raw.filter { it.isDigit() || it == '.' }
                                                manualText = clean
                                                viewModel.updateManualShare(index, clean)
                                            },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            textStyle = TextStyle(
                                                fontFamily = HankenGrotesk,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = OnSurface,
                                                textAlign = TextAlign.End
                                            ),
                                            singleLine = true,
                                            cursorBrush = SolidColor(PrimaryPurple),
                                            modifier = Modifier.width(66.dp)
                                        )
                                    }
                                }
                            }
                            SplitMode.SHARES -> {
                                if (!included) {
                                    Text(
                                        text = "0",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = OnSurfaceVariant,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(end = 12.dp)
                                    )
                                } else {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Surface(
                                            onClick = { viewModel.updateShareCount(index, -1) },
                                            shape = CircleShape,
                                            color = neutralSurface(SurfaceContainerHigh),
                                            border = BorderStroke(1.dp, OutlineVariant.copy(alpha = 0.4f)),
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(Icons.Filled.Remove, contentDescription = "Less", tint = OnSurface, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                        Text(
                                            text = "${participant.shares.coerceAtLeast(1)}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = OnSurface,
                                            fontWeight = FontWeight.Black,
                                            modifier = Modifier.widthIn(min = 18.dp),
                                            textAlign = TextAlign.Center
                                        )
                                        Surface(
                                            onClick = { viewModel.updateShareCount(index, +1) },
                                            shape = CircleShape,
                                            color = if (outlineOnly) TrueBlack else PrimaryPurple.copy(alpha = 0.2f),
                                            border = BorderStroke(1.dp, PrimaryPurple),
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(Icons.Filled.Add, contentDescription = "More", tint = PrimaryPurple, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                }
                            }
                            SplitMode.PERCENT -> {
                                if (!included) {
                                    Text(
                                        text = "0.00%",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = OnSurfaceVariant,
                                        fontWeight = FontWeight.Bold
                                    )
                                } else {
                                    var percentText by remember(participant.contact.id, draft.splitMode, includedList.size) {
                                        mutableStateOf(pctDf.format(participant.percent))
                                    }
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(neutralSurface(SurfaceContainerHigh))
                                            .border(1.dp, PrimaryPurple.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                                            .padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        BasicTextField(
                                            value = percentText,
                                            onValueChange = { raw ->
                                                val clean = raw.filter { it.isDigit() || it == '.' }
                                                percentText = clean
                                                viewModel.updatePercentShare(index, clean)
                                            },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            textStyle = TextStyle(
                                                fontFamily = HankenGrotesk,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = OnSurface,
                                                textAlign = TextAlign.End
                                            ),
                                            singleLine = true,
                                            cursorBrush = SolidColor(PrimaryPurple),
                                            modifier = Modifier.width(50.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text("%", style = MaterialTheme.typography.titleSmall, color = PrimaryPurple, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom Confirmation & Progress Bar
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(amoledCanvas())
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val statusText = if (draft.splitMode == SplitMode.PERCENT) {
                    val base = "${pctDf.format(assignedPercent)}% (₹${df.format(assignedTotal)} / ₹${df.format(totalAmount)})"
                    if (isOver) "$base • Over" else base
                } else {
                    val base = "₹${df.format(assignedTotal)} / ₹${df.format(totalAmount)}"
                    if (isOver) "$base • Over ₹${df.format(diff)}" else base
                }

                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelMedium,
                    color = when {
                        isOver -> ErrorColor
                        isExact -> GreenSettled
                        else -> AmberOwed
                    },
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.End)
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(SurfaceContainerHigh)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedProgress)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(if (isOver) ErrorColor else if (isExact) GreenSettled else PrimaryPurple)
                    )
                }
            }

            val confirmInk = if (outlineOnly) GreenSettled else PureBlack
            Button(
                onClick = { viewModel.confirmSplit() },
                shape = RoundedCornerShape(24.dp),
                border = amoledBorder(GreenSettled),
                colors = ButtonDefaults.buttonColors(
                    containerColor = amoledSurface(GreenSettled),
                    contentColor = confirmInk
                ),
                contentPadding = PaddingValues(horizontal = 24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("confirm_split_button")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Confirm",
                        style = MaterialTheme.typography.titleLarge,
                        color = confirmInk,
                        fontWeight = FontWeight.Black
                    )
                    Icon(Icons.Filled.Check, contentDescription = "Confirm", tint = confirmInk, modifier = Modifier.size(24.dp))
                }
            }
        }
    }
}

@Composable
private fun SplitIconTab(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (Color) -> Unit
) {
    val tint by animateColorAsState(
        targetValue = if (selected) SecondaryBlue else OnSurfaceVariant,
        animationSpec = tween(PayDexMotion.DURATION_QUICK),
        label = "split_tab_tint"
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(top = 10.dp)
    ) {
        Box(
            modifier = Modifier.height(28.dp),
            contentAlignment = Alignment.Center
        ) {
            content(tint)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .width(44.dp)
                .height(3.dp)
                .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                .background(if (selected) SecondaryBlue else Color.Transparent)
        )
    }
}
