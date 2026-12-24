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
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BrandYellow
import com.example.ui.theme.LocalAmoledMinimal
import com.example.ui.theme.LocalAmoledMode
import com.example.ui.theme.NavPillWhite
import com.example.ui.theme.OutlineVariant
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PureBlack
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TrueBlack

enum class NavDestination(val index: Int) {
    HOME(0),
    JOURNAL(1),
    PEOPLE(2),
    GROUPS(3)
}

/**
 * Icon-first floating navigation capsule with spring sliding active indicator & AMOLED outline mode.
 */
@Composable
fun FloatingNavPill(
    currentDestination: NavDestination,
    onNavigate: (NavDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val amoled = LocalAmoledMode.current
    val minimal = LocalAmoledMinimal.current

    val items = listOf(
        Triple(NavDestination.HOME, Icons.Filled.Home, "nav_home"),
        Triple(NavDestination.JOURNAL, Icons.AutoMirrored.Filled.MenuBook, "nav_journal"),
        Triple(NavDestination.PEOPLE, Icons.Filled.Group, "nav_people"),
        Triple(NavDestination.GROUPS, Icons.Filled.Groups, "nav_groups")
    )

    val pillBg by animateColorAsState(
        targetValue = if (amoled) TrueBlack else NavPillWhite,
        animationSpec = tween(PayDexMotion.DURATION_QUICK),
        label = "nav_pill_bg"
    )
    val pillBorder = if (amoled) {
        Modifier.border(
            width = if (minimal) 1.dp else 1.25.dp,
            color = PrimaryPurple.copy(alpha = if (minimal) 0.45f else 0.72f),
            shape = CircleShape
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 28.dp, vertical = 12.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .height(60.dp)
                .then(
                    if (!amoled) Modifier.shadow(
                        elevation = 18.dp,
                        shape = CircleShape,
                        spotColor = Color.Black.copy(alpha = 0.45f),
                        ambientColor = Color.Black.copy(alpha = 0.35f)
                    ) else Modifier
                )
                .clip(CircleShape)
                .background(pillBg)
                .then(pillBorder)
                .padding(6.dp)
        ) {
            val slotWidth = maxWidth / items.size
            val indicatorOffset by animateDpAsState(
                targetValue = slotWidth * currentDestination.index,
                animationSpec = spring(dampingRatio = 0.68f, stiffness = 380f),
                label = "nav_indicator_offset"
            )

            // Sliding active capsule behind the selected icon (solid purple normally; black + purple outline in AMOLED)
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(slotWidth)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(if (amoled) TrueBlack else PrimaryPurple)
                    .then(
                        if (amoled) Modifier.border(
                            width = if (minimal) 1.dp else 1.5.dp,
                            color = PrimaryPurple.copy(alpha = if (minimal) 0.65f else 1f),
                            shape = CircleShape
                        ) else Modifier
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
                        amoled = amoled,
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
 * Floating Scan QR button: vibrant color fill with crisp WHITE QR icon
 * (switches to pure #000000 fill + bold colored outline + white icon in AMOLED mode).
 */
@Composable
fun FloatingScanQrButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val amoled = LocalAmoledMode.current
    val minimal = LocalAmoledMinimal.current

    val bgColor by animateColorAsState(
        targetValue = if (amoled) TrueBlack else PrimaryPurple,
        animationSpec = tween(PayDexMotion.DURATION_QUICK),
        label = "scan_fab_bg"
    )

    Box(
        modifier = modifier
            .navigationBarsPadding()
            .padding(bottom = 86.dp, end = 22.dp),
        contentAlignment = Alignment.BottomEnd
    ) {
        val interactionSource = remember { MutableInteractionSource() }
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = bgColor,
            border = if (amoled) {
                BorderStroke(
                    width = if (minimal) 1.dp else 1.75.dp,
                    color = BrandYellow.copy(alpha = if (minimal) 0.65f else 1f)
                )
            } else null,
            shadowElevation = if (amoled) 0.dp else 12.dp,
            interactionSource = interactionSource,
            modifier = Modifier
                .size(58.dp)
                .m3PressScale(interactionSource, scaleDown = 0.9f)
                .testTag("floating_scan_qr_fab")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.QrCodeScanner,
                    contentDescription = "Scan",
                    tint = SurfaceWhite,
                    modifier = Modifier.size(28.dp)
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
    amoled: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.16f else 0.94f,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = 420f),
        label = "pill_icon_scale"
    )
    val liftY by animateFloatAsState(
        targetValue = if (isSelected) -1.5f else 0f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 400f),
        label = "pill_icon_lift"
    )
    val iconTint by animateColorAsState(
        targetValue = when {
            isSelected && amoled -> PrimaryPurple
            isSelected -> SurfaceWhite
            amoled -> OutlineVariant.copy(alpha = 0.9f)
            else -> PureBlack.copy(alpha = 0.68f)
        },
        animationSpec = tween(PayDexMotion.DURATION_QUICK, easing = PayDexMotion.StandardEasing),
        label = "pill_icon_tint"
    )

    Box(
        modifier = modifier
            .clip(CircleShape)
            .bentoClickable(scaleDown = 0.88f, onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier
                .size(24.dp)
                .scale(scale)
                .graphicsLayer { translationY = liftY }
        )
    }
}
