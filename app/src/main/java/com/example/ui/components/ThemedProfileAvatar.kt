package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalAmoledMinimal
import com.example.ui.theme.LocalAmoledMode
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TrueBlack

@Composable
fun ThemedProfileAvatar(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    themeColor: Color = PrimaryPurple,
    testTag: String = "themed_profile_avatar"
) {
    val amoled = LocalAmoledMode.current
    val minimal = LocalAmoledMinimal.current
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(if (amoled) TrueBlack else themeColor)
            .border(
                width = if (amoled && !minimal) 1.5.dp else if (amoled) 1.dp else 1.5.dp,
                color = if (amoled) themeColor.copy(alpha = if (minimal) 0.6f else 1f) else SurfaceWhite.copy(alpha = 0.28f),
                shape = CircleShape
            )
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Filled.Person,
            contentDescription = "Profile",
            tint = if (amoled) themeColor else SurfaceWhite,
            modifier = Modifier.size(size * 0.58f)
        )
    }
}
