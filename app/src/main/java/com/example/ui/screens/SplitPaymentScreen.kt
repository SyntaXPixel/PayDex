package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.ui.components.topographicTexture
import com.example.ui.theme.AmberOwed
import com.example.ui.theme.ErrorColor
import com.example.ui.theme.GreenSettled
import com.example.ui.theme.HankenGrotesk
import com.example.ui.theme.OnSurface
import com.example.ui.theme.OnSurfaceVariant
import com.example.ui.theme.OutlineVariant
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PureBlack
import com.example.ui.theme.SecondaryBlue
import com.example.ui.theme.SurfaceContainerHigh
import com.example.ui.theme.SurfaceWhite
import com.example.ui.viewmodel.PayDexViewModel
import com.example.ui.viewmodel.SplitMode
import java.text.DecimalFormat

@Composable
fun SplitPaymentScreen(
    viewModel: PayDexViewModel,
    modifier: Modifier = Modifier
) {
    val draft by viewModel.draftPayment.collectAsStateWithLifecycle()
    val df = DecimalFormat("#0.00")
    val pctDf = DecimalFormat("#0.#")

    val isPreviewTotal = draft.amountText.toDoubleOrNull()?.let { it <= 0.0 } ?: true
    val totalAmount = draft.amountText.toDoubleOrNull()?.takeIf { it > 0.0 } ?: 500.0
    val assignedTotal = draft.participants.sumOf { it.shareAmount }
    val assignedPercent = draft.participants.sumOf { it.percent }
    val diff = assignedTotal - totalAmount
    val isExact = kotlin.math.abs(diff) <= 0.5
    val isOver = diff > 0.5
    val progress = if (totalAmount > 0) (assignedTotal / totalAmount).toFloat().coerceIn(0f, 1f) else 1f
    val animatedProgress by animateFloatAsState(targetValue = progress, label = "split_progress")

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PureBlack)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 140.dp)
        ) {
            // Top App Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { viewModel.navigateBack() },
                    modifier = Modifier.testTag("split_payment_back")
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
                    color = SurfaceWhite,
                    fontWeight = FontWeight.ExtraBold
                )

                IconButton(
                    onClick = { viewModel.resetSplitShares() },
                    modifier = Modifier.testTag("split_payment_reset")
                ) {
                    Icon(
                        imageVector = Icons.Filled.RestartAlt,
                        contentDescription = "Reset to Equal",
                        tint = OnSurface
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 3-Way Sliding Pill Toggle: Equal, Manual, %
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(CircleShape)
                    .background(PrimaryPurple)
                    .topographicTexture(Color.White.copy(alpha = 0.12f))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SplitTabItem(
                    label = "Equal",
                    isSelected = draft.splitMode == SplitMode.EQUAL,
                    onClick = { viewModel.setSplitMode(SplitMode.EQUAL) },
                    modifier = Modifier.weight(1f)
                )
                SplitTabItem(
                    label = "Manual",
                    isSelected = draft.splitMode == SplitMode.MANUAL,
                    onClick = { viewModel.setSplitMode(SplitMode.MANUAL) },
                    modifier = Modifier.weight(1f)
                )
                SplitTabItem(
                    label = "%",
                    isSelected = draft.splitMode == SplitMode.PERCENT,
                    onClick = { viewModel.setSplitMode(SplitMode.PERCENT) },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (isPreviewTotal) {
                Text(
                    text = "Preview: ₹500",
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberOwed,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
            }

            // People Rows
            Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                draft.participants.forEachIndexed { index, participant ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            if (participant.isCurrentUser) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(SecondaryBlue),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Y",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = SurfaceWhite,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(SurfaceContainerHigh),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Person,
                                        contentDescription = participant.contact.name,
                                        tint = PrimaryPurple,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }

                            Column {
                                Text(
                                    text = if (participant.isCurrentUser) "You" else participant.contact.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = OnSurface,
                                    fontWeight = FontWeight.Bold
                                )
                                if (draft.splitMode == SplitMode.PERCENT) {
                                    Text(
                                        text = "₹${df.format(participant.shareAmount)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GreenSettled,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        // Share Display or Editable Input
                        when (draft.splitMode) {
                            SplitMode.MANUAL -> {
                                var manualText by remember(participant.contact.id, draft.splitMode) {
                                    mutableStateOf(DecimalFormat("#.##").format(participant.shareAmount))
                                }
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(SurfaceContainerHigh)
                                        .border(1.dp, OutlineVariant.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "₹",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = OnSurface,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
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
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = OnSurface,
                                            textAlign = TextAlign.End
                                        ),
                                        singleLine = true,
                                        cursorBrush = SolidColor(PrimaryPurple),
                                        modifier = Modifier.width(72.dp)
                                    )
                                }
                            }
                            SplitMode.PERCENT -> {
                                var percentText by remember(participant.contact.id, draft.splitMode) {
                                    mutableStateOf(pctDf.format(participant.percent))
                                }
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(SurfaceContainerHigh)
                                        .border(1.dp, PrimaryPurple.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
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
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = OnSurface,
                                            textAlign = TextAlign.End
                                        ),
                                        singleLine = true,
                                        cursorBrush = SolidColor(PrimaryPurple),
                                        modifier = Modifier.width(52.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "%",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = PrimaryPurple,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            SplitMode.EQUAL -> {
                                Text(
                                    text = "₹${df.format(participant.shareAmount)}",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = OnSurface,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        if (!participant.isCurrentUser && draft.participants.size > 2) {
                            IconButton(
                                onClick = { viewModel.removeParticipantFromSplit(index) },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Exclude from split",
                                    tint = OnSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom Confirmation & Progress Area
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(PureBlack.copy(alpha = 0.96f))
                .padding(20.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Status & Progress Bar
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val statusText = if (draft.splitMode == SplitMode.PERCENT) {
                    val base = "${pctDf.format(assignedPercent)}% (₹${df.format(assignedTotal)} of ₹${df.format(totalAmount)})"
                    if (isOver) "$base • Over!" else base
                } else {
                    val base = "₹${df.format(assignedTotal)} of ₹${df.format(totalAmount)} assigned"
                    if (isOver) "$base • Over by ₹${df.format(diff)}" else base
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

                // Progress Bar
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

            // Confirm Button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(CircleShape)
                    .background(PrimaryPurple)
                    .topographicTexture(Color.White.copy(alpha = 0.12f))
                    .clickable { viewModel.confirmSplit() }
                    .testTag("confirm_split_button"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Confirm",
                    style = MaterialTheme.typography.titleLarge,
                    color = SurfaceWhite,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun SplitTabItem(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .clip(CircleShape)
            .background(if (isSelected) SurfaceWhite else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (isSelected) PureBlack else SurfaceWhite,
            fontWeight = FontWeight.Bold
        )
    }
}
