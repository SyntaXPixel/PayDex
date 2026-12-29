package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BrandYellow
import com.example.ui.theme.LocalGlassStrength
import com.example.ui.theme.LocalOutlineMode
import com.example.ui.theme.OutlineVariant
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PureBlack
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TrueBlack
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

enum class NavDestination(val index: Int) {
    HOME(0),
    JOURNAL(1),
    PEOPLE(2),
    GROUPS(3)
}

/**
 * Pure borderless frosted glass backdrop blur (controlled live by [LocalGlassStrength]).
 */
private fun Modifier.nothingFrostedGlass(
    hazeState: HazeState?,
    glassStrength: Float,
    outlineOnly: Boolean,
    outlineColor: Color,
    tintBase: Color = Color(0xFF18181E),
    minAlpha: Float = 0.10f,
    maxAlpha: Float = 0.60f
): Modifier {
    if (outlineOnly) {
        return this
            .background(TrueBlack.copy(alpha = 0.88f))
            .border(1.dp, outlineColor.copy(alpha = 0.85f), CircleShape)
    }
    val s = glassStrength.coerceIn(0f, 1f)
    val blurDp = (6f + s * 30f).dp
    val tintAlpha = minAlpha + s * (maxAlpha - minAlpha)
    val glassTint = tintBase.copy(alpha = tintAlpha)

    return if (hazeState != null) {
        this.hazeEffect(state = hazeState) {
            blurRadius = blurDp
            tints = listOf(HazeTint(glassTint))
            noiseFactor = 0.05f
        }
    } else {
        this.background(glassTint)
    }
}

/**
 * Pure translucent button fill (NO backdrop blur — light floating feel above changing UI).
 */
private fun Modifier.translucentButtonSurface(
    outlineOnly: Boolean,
    outlineColor: Color
): Modifier {
    return if (outlineOnly) {
        this
            .background(TrueBlack.copy(alpha = 0.86f))
            .border(1.dp, outlineColor.copy(alpha = 0.85f), CircleShape)
    } else {
        this.background(Color(0xFF282832).copy(alpha = 0.56f))
    }
}

/**
 * Borderless frosted-glass Nothing-style floating navigation capsule.
 */
@Composable
fun FloatingNavPill(
    currentDestination: NavDestination,
    onNavigate: (NavDestination) -> Unit,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null
) {
    val outlineOnly = LocalOutlineMode.current
    val glassStrength = LocalGlassStrength.current

    val items = listOf(
        Triple(NavDestination.HOME, Icons.Filled.Home, "nav_home"),
        Triple(NavDestination.JOURNAL, Icons.AutoMirrored.Filled.MenuBook, "nav_journal"),
        Triple(NavDestination.PEOPLE, Icons.Filled.Group, "nav_people"),
        Triple(NavDestination.GROUPS, Icons.Filled.Groups, "nav_groups")
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 26.dp, vertical = 12.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .height(64.dp)
                .clip(CircleShape)
                .nothingFrostedGlass(
                    hazeState = hazeState,
                    glassStrength = glassStrength,
                    outlineOnly = outlineOnly,
                    outlineColor = PrimaryPurple
                )
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            val slotWidth = maxWidth / items.size
            val indicatorSize = minOf(slotWidth, maxHeight)
            val indicatorOffset by animateDpAsState(
                targetValue = (slotWidth * currentDestination.index) + (slotWidth - indicatorSize) / 2f,
                animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
                label = "nav_indicator_offset"
            )

            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = indicatorOffset)
                    .size(indicatorSize)
                    .clip(CircleShape)
                    .background(if (outlineOnly) TrueBlack else SurfaceWhite.copy(alpha = 0.94f))
                    .then(
                        if (outlineOnly) Modifier.border(1.dp, PrimaryPurple, CircleShape)
                        else Modifier
                    )
            )

            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { (dest, icon, tag) ->
                    NavPillIconItem(
                        icon = icon,
                        contentDescription = dest.name.lowercase().replaceFirstChar { it.uppercase() },
                        isSelected = currentDestination == dest,
                        outlineOnly = outlineOnly,
                        onClick = { onNavigate(dest) },
                        testTag = tag,
                        modifier = Modifier
                            .width(slotWidth)
                            .fillMaxHeight()
                    )
                }
            }
        }
    }
}

/**
 * Translucent floating Wallet button shown on Home (replaces Add on Home).
 * Uses clean translucency (no heavy blur) so it feels light right above the UI.
 */
@Composable
fun FloatingWalletButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val outlineOnly = LocalOutlineMode.current
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .navigationBarsPadding()
            .padding(bottom = 90.dp, start = 22.dp),
        contentAlignment = Alignment.BottomStart
    ) {
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = Color.Transparent,
            border = null,
            shadowElevation = 0.dp,
            interactionSource = interactionSource,
            modifier = Modifier
                .size(58.dp)
                .m3PressScale(interactionSource, scaleDown = 0.92f)
                .clip(CircleShape)
                .translucentButtonSurface(
                    outlineOnly = outlineOnly,
                    outlineColor = PrimaryPurple
                )
                .testTag("floating_wallet_fab")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.AccountBalanceWallet,
                    contentDescription = "Wallet",
                    tint = SurfaceWhite,
                    modifier = Modifier.size(25.dp)
                )
            }
        }
    }
}

/**
 * Clean translucent floating Add button — shared identically across Journal, People, and Groups.
 * Uses pure translucency (no heavy blur) so it floats smoothly above changing UI.
 */
@Composable
fun FloatingAddButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Add",
    testTag: String = "floating_add_fab"
) {
    val outlineOnly = LocalOutlineMode.current
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .navigationBarsPadding()
            .padding(bottom = 90.dp, start = 22.dp),
        contentAlignment = Alignment.BottomStart
    ) {
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = Color.Transparent,
            border = null,
            shadowElevation = 0.dp,
            interactionSource = interactionSource,
            modifier = Modifier
                .height(58.dp)
                .m3PressScale(interactionSource, scaleDown = 0.92f)
                .clip(CircleShape)
                .translucentButtonSurface(
                    outlineOnly = outlineOnly,
                    outlineColor = PrimaryPurple
                )
                .testTag(testTag)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = label,
                    tint = SurfaceWhite,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    color = SurfaceWhite,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

/**
 * Purple-tinted borderless glass-blur floating Scan UPI button.
 */
@Composable
fun FloatingScanQrButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null
) {
    val outlineOnly = LocalOutlineMode.current
    val glassStrength = LocalGlassStrength.current
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .navigationBarsPadding()
            .padding(bottom = 90.dp, end = 22.dp),
        contentAlignment = Alignment.BottomEnd
    ) {
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = Color.Transparent,
            border = if (outlineOnly) BorderStroke(1.dp, BrandYellow.copy(alpha = 0.85f)) else null,
            shadowElevation = 0.dp,
            interactionSource = interactionSource,
            modifier = Modifier
                .size(58.dp)
                .m3PressScale(interactionSource, scaleDown = 0.92f)
                .clip(CircleShape)
                .nothingFrostedGlass(
                    hazeState = hazeState,
                    glassStrength = glassStrength,
                    outlineOnly = outlineOnly,
                    outlineColor = BrandYellow,
                    tintBase = PrimaryPurple,
                    minAlpha = 0.28f,
                    maxAlpha = 0.66f
                )
                .testTag("floating_scan_qr_fab")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.QrCodeScanner,
                    contentDescription = "Scan",
                    tint = SurfaceWhite,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

@Composable
private fun NavPillIconItem(
    icon: ImageVector,
    contentDescription: String,
    isSelected: Boolean,
    outlineOnly: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.06f else 0.96f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
        label = "pill_icon_scale"
    )
    val iconTint by animateColorAsState(
        targetValue = when {
            isSelected && outlineOnly -> PrimaryPurple
            isSelected -> PureBlack
            outlineOnly -> OutlineVariant.copy(alpha = 0.9f)
            else -> Color.White.copy(alpha = 0.78f)
        },
        animationSpec = tween(PayDexMotion.DURATION_QUICK, easing = PayDexMotion.StandardEasing),
        label = "pill_icon_tint"
    )

    Box(
        modifier = modifier
            .clip(CircleShape)
            .bentoClickable(scaleDown = 0.9f, onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier
                .size(23.dp)
                .scale(scale)
        )
    }
}
