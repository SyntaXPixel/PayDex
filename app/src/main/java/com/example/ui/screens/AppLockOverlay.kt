package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.example.ui.components.PayDexMotion
import com.example.ui.components.bentoClickable
import com.example.ui.theme.ErrorColor
import com.example.ui.theme.LocalOutlineMode
import com.example.ui.theme.OnSurface
import com.example.ui.theme.OnSurfaceVariant
import com.example.ui.theme.OutlineVariant
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.SurfaceContainer
import com.example.ui.theme.SurfaceContainerHigh
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.amoledCanvas
import com.example.util.BiometricLockHelper

@Composable
fun AppLockOverlay(
    biometricEnabled: Boolean,
    hasPin: Boolean,
    onUnlockWithPin: (String) -> Boolean,
    onBiometricUnlocked: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findFragmentActivity() }
    val canBiometric = remember(context, biometricEnabled) {
        biometricEnabled && BiometricLockHelper.canUseBiometric(context)
    }
    val outlineOnly = LocalOutlineMode.current

    var enteredPin by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    fun triggerBiometric() {
        if (!canBiometric || activity == null) return
        errorText = null
        BiometricLockHelper.showBiometricPrompt(
            activity = activity,
            title = "Unlock PayDex",
            subtitle = "Confirm your fingerprint to continue",
            onSuccess = { onBiometricUnlocked() },
            onError = { msg ->
                if (msg.isNotBlank() && !msg.contains("cancel", ignoreCase = true)) {
                    errorText = msg
                }
            }
        )
    }

    LaunchedEffect(canBiometric) {
        if (canBiometric) {
            triggerBiometric()
        }
    }

    fun appendDigit(digit: String) {
        if (!hasPin || enteredPin.length >= 4) return
        errorText = null
        val next = enteredPin + digit
        enteredPin = next
        if (next.length == 4) {
            val ok = onUnlockWithPin(next)
            if (!ok) {
                errorText = "Wrong PIN"
                enteredPin = ""
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(amoledCanvas())
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 28.dp, vertical = 24.dp)
            .testTag("app_lock_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 340.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // Compact PayDex lock mark
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(if (outlineOnly) Color.Black else PrimaryPurple.copy(alpha = 0.2f))
                    .then(
                        if (outlineOnly) Modifier.border(1.dp, PrimaryPurple, CircleShape)
                        else Modifier
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = "Locked",
                    tint = PrimaryPurple,
                    modifier = Modifier.size(30.dp)
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "PayDex locked",
                    style = MaterialTheme.typography.headlineSmall,
                    color = OnSurface,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = when {
                        hasPin && canBiometric -> "Enter PIN or use fingerprint"
                        hasPin -> "Enter your 4-digit PIN"
                        canBiometric -> "Use fingerprint to unlock"
                        else -> "Locked"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = OnSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            if (hasPin) {
                // 4 PIN dot indicators
                Row(
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(4) { idx ->
                        val filled = idx < enteredPin.length
                        val dotColor by animateColorAsState(
                            targetValue = when {
                                errorText != null -> ErrorColor
                                filled -> PrimaryPurple
                                else -> OutlineVariant.copy(alpha = 0.55f)
                            },
                            animationSpec = tween(PayDexMotion.DURATION_QUICK),
                            label = "lock_dot_$idx"
                        )
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(if (filled || errorText != null) dotColor else Color.Transparent)
                                .border(1.5.dp, dotColor, CircleShape)
                        )
                    }
                }
            }

            Text(
                text = errorText.orEmpty(),
                style = MaterialTheme.typography.labelMedium,
                color = ErrorColor,
                textAlign = TextAlign.Center,
                modifier = Modifier.height(18.dp)
            )

            if (hasPin) {
                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("BIO", "0", "DEL")
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    rows.forEach { row ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(22.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            row.forEach { key ->
                                when (key) {
                                    "BIO" -> {
                                        if (canBiometric) {
                                            KeypadIconButton(
                                                onClick = { triggerBiometric() },
                                                tint = PrimaryPurple,
                                                contentDescription = "Unlock with fingerprint",
                                                icon = Icons.Filled.Fingerprint
                                            )
                                        } else {
                                            Spacer(modifier = Modifier.size(68.dp))
                                        }
                                    }

                                    "DEL" -> {
                                        KeypadIconButton(
                                            onClick = {
                                                errorText = null
                                                if (enteredPin.isNotEmpty()) {
                                                    enteredPin = enteredPin.dropLast(1)
                                                }
                                            },
                                            tint = OnSurfaceVariant,
                                            contentDescription = "Backspace",
                                            icon = Icons.AutoMirrored.Filled.Backspace
                                        )
                                    }

                                    else -> {
                                        Box(
                                            modifier = Modifier
                                                .size(68.dp)
                                                .clip(CircleShape)
                                                .background(if (outlineOnly) Color.Black else SurfaceContainer)
                                                .then(
                                                    if (outlineOnly) Modifier.border(1.dp, OutlineVariant.copy(alpha = 0.5f), CircleShape)
                                                    else Modifier
                                                )
                                                .bentoClickable(scaleDown = 0.9f) { appendDigit(key) }
                                                .testTag("lock_key_$key"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = key,
                                                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 26.sp),
                                                color = OnSurface,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (canBiometric) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(PrimaryPurple)
                        .bentoClickable(scaleDown = 0.92f) { triggerBiometric() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Fingerprint,
                        contentDescription = "Unlock with fingerprint",
                        tint = SurfaceWhite,
                        modifier = Modifier.size(40.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun KeypadIconButton(
    onClick: () -> Unit,
    tint: Color,
    contentDescription: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Box(
        modifier = Modifier
            .size(68.dp)
            .clip(CircleShape)
            .background(SurfaceContainerHigh.copy(alpha = 0.5f))
            .bentoClickable(scaleDown = 0.9f, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(26.dp)
        )
    }
}

private tailrec fun android.content.Context.findFragmentActivity(): FragmentActivity? = when (this) {
    is FragmentActivity -> this
    is android.content.ContextWrapper -> baseContext.findFragmentActivity()
    else -> null
}
