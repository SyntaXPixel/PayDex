package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ui.theme.LocalOutlineMode
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TrueBlack

@Composable
fun ThemedProfileAvatar(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    themeColor: Color = PrimaryPurple,
    avatarUrl: String? = null,
    testTag: String = "themed_profile_avatar"
) {
    val outlineOnly = LocalOutlineMode.current
    val preset = remember(avatarUrl) { AvatarPresets.parse(avatarUrl) }
    val hasPhoto = !avatarUrl.isNullOrBlank() && preset == null
    var loadFailed by remember(avatarUrl) { mutableStateOf(false) }

    val resolvedBg = when {
        preset != null -> preset.bgColor
        outlineOnly -> TrueBlack
        else -> themeColor
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(resolvedBg)
            .border(
                width = if (outlineOnly) 1.dp else 1.5.dp,
                color = if (outlineOnly) (preset?.bgColor ?: themeColor).copy(alpha = 0.85f) else SurfaceWhite.copy(alpha = 0.28f),
                shape = CircleShape
            )
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        if (preset != null) {
            Image(
                painter = painterResource(id = preset.preset.resId),
                contentDescription = "Profile avatar",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = size * 0.06f)
            )
        } else if (hasPhoto && !loadFailed) {
            AsyncImage(
                model = avatarUrl,
                contentDescription = "Profile photo",
                contentScale = ContentScale.Crop,
                onError = { loadFailed = true },
                onSuccess = { loadFailed = false },
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
        } else {
            Icon(
                imageVector = Icons.Filled.Person,
                contentDescription = "Profile",
                tint = if (outlineOnly) themeColor else SurfaceWhite,
                modifier = Modifier.size(size * 0.56f)
            )
        }
    }
}
