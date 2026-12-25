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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BrandYellow
import com.example.ui.theme.LocalOutlineMode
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

private val DarkNavCapsule = Color(0xFF16161A)

/**
 * Sleek dark floating navigation capsule with a crisp gliding white circular indicator.
 * Hoisted at the app root so the pill stays anchored while tab screens animate cleanly.
 */
@Composable
fun FloatingNavPill(
    currentDestination: NavDestination,
    onNavigate: (NavDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val outlineOnly = LocalOutlineMode.current

    val items = listOf(
        Triple(NavDestination.HOME, Icons.Filled.Home, "nav_home"),
        Triple(NavDestination.JOURNAL, Icons.AutoMirrored.Filled.MenuBook, "nav_journal"),
        Triple(NavDestination.PEOPLE, Icons.Filled.Group, "nav_people"),
        Triple(NavDestination.GROUPS, Icons.Filled.Groups, "nav_groups")
    )

    val pillBg by animateColorAsState(
        targetValue = if (outlineOnly) TrueBlack else DarkNavCapsule,
        animationSpec = tween(PayDexMotion.DURATION_QUICK),
        label = "nav_pill_bg"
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
                .then(
                    if (!outlineOnly) Modifier.shadow(
                        elevation = 20.dp,
                        shape = CircleShape,
                        spotColor = Color.Black.copy(alpha = 0.55f),
                        ambientColor = Color.Black.copy(alpha = 0.4f)
                    ) else Modifier
                )
                .clip(CircleShape)
                .background(pillBg)
                .border(
                    width = 1.dp,
                    color = if (outlineOnly) PrimaryPurple.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.08f),
                    shape = CircleShape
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

            // Crisp gliding white circle indicator behind the selected icon
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = indicatorOffset)
                    .size(indicatorSize)
                    .clip(CircleShape)
                    .background(if (outlineOnly) TrueBlack else SurfaceWhite)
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
 * Floating Scan QR button: vibrant purple circle with crisp white QR icon
 * (pure #000000 with minimal colored outline + white icon only in Outline Mode).
 */
@Composable
fun FloatingScanQrButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val outlineOnly = LocalOutlineMode.current

    val bgColor by animateColorAsState(
        targetValue = if (outlineOnly) TrueBlack else PrimaryPurple,
        animationSpec = tween(PayDexMotion.DURATION_QUICK),
        label = "scan_fab_bg"
    )

    Box(
        modifier = modifier
            .navigationBarsPadding()
            .padding(bottom = 90.dp, end = 22.dp),
        contentAlignment = Alignment.BottomEnd
    ) {
        val interactionSource = remember { MutableInteractionSource() }
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = bgColor,
            border = if (outlineOnly) BorderStroke(1.dp, BrandYellow.copy(alpha = 0.85f)) else null,
            shadowElevation = if (outlineOnly) 0.dp else 14.dp,
            interactionSource = interactionSource,
            modifier = Modifier
                .size(58.dp)
                .m3PressScale(interactionSource, scaleDown = 0.92f)
                .testTag("floating_scan_qr_fab")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.QrCodeScanner,
                    contentDescription = "Scan",
                    tint = SurfaceWhite,
                    modifier = Modifier.size(27.dp)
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
            else -> Color.White.copy(alpha = 0.62f)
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
