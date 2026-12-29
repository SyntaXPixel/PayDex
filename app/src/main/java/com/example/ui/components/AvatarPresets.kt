package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.ErrorColor
import com.example.ui.theme.OnSurface
import com.example.ui.theme.OnSurfaceVariant
import com.example.ui.theme.OutlineVariant
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.SurfaceContainer
import com.example.ui.theme.SurfaceContainerHigh
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceWhite

data class AvatarPreset(
    val id: String,
    @param:DrawableRes val resId: Int
)

data class AvatarColorGroup(
    val key: String,
    val shades: List<Color> // [0]=most light, [1]=lighter, [2]=normal, [3]=hard
)

data class ParsedAvatarPreset(
    val preset: AvatarPreset,
    val colorKey: String,
    val toneIndex: Int,
    val bgColor: Color
)

object AvatarPresets {
    const val PREFIX = "preset:"
    const val DEFAULT_AVATAR_ID = "avatar_01"
    const val DEFAULT_COLOR_KEY = "purple"
    const val DEFAULT_TONE_INDEX = 1

    val all: List<AvatarPreset> = listOf(
        AvatarPreset("avatar_01", R.drawable.avatar_01),
        AvatarPreset("avatar_02", R.drawable.avatar_02),
        AvatarPreset("avatar_03", R.drawable.avatar_03),
        AvatarPreset("avatar_04", R.drawable.avatar_04),
        AvatarPreset("avatar_05", R.drawable.avatar_05),
        AvatarPreset("avatar_06", R.drawable.avatar_06),
        AvatarPreset("avatar_07", R.drawable.avatar_07),
        AvatarPreset("avatar_08", R.drawable.avatar_08),
        AvatarPreset("avatar_09", R.drawable.avatar_09),
        AvatarPreset("avatar_10", R.drawable.avatar_10),
        AvatarPreset("avatar_11", R.drawable.avatar_11),
        AvatarPreset("avatar_12", R.drawable.avatar_12),
        AvatarPreset("avatar_13", R.drawable.avatar_13),
        AvatarPreset("avatar_14", R.drawable.avatar_14),
        AvatarPreset("avatar_15", R.drawable.avatar_15),
        AvatarPreset("avatar_16", R.drawable.avatar_16),
        AvatarPreset("avatar_17", R.drawable.avatar_17),
        AvatarPreset("avatar_18", R.drawable.avatar_18),
        AvatarPreset("avatar_19", R.drawable.avatar_19),
        AvatarPreset("avatar_20", R.drawable.avatar_20),
        AvatarPreset("avatar_21", R.drawable.avatar_21),
        AvatarPreset("avatar_22", R.drawable.avatar_22),
        AvatarPreset("avatar_23", R.drawable.avatar_23),
        AvatarPreset("avatar_24", R.drawable.avatar_24),
        AvatarPreset("avatar_25", R.drawable.avatar_25),
        AvatarPreset("avatar_26", R.drawable.avatar_26)
    )

    // PayDex app colors, each with 4 tones: [most light, lighter, normal, hard]
    val colorGroups: List<AvatarColorGroup> = listOf(
        AvatarColorGroup(
            key = "purple",
            shades = listOf(
                Color(0xFFE6DEFF), // most light
                Color(0xFFCABEFF), // lighter
                Color(0xFF957CFF), // normal
                Color(0xFF4E2EB8)  // hard
            )
        ),
        AvatarColorGroup(
            key = "blue",
            shades = listOf(
                Color(0xFFD6ECFF),
                Color(0xFF96CCFF),
                Color(0xFF2B9BE8),
                Color(0xFF12518A)
            )
        ),
        AvatarColorGroup(
            key = "green",
            shades = listOf(
                Color(0xFFE2F9C8),
                Color(0xFFB6EC76),
                Color(0xFF6CD404),
                Color(0xFF326800)
            )
        ),
        AvatarColorGroup(
            key = "yellow",
            shades = listOf(
                Color(0xFFFFF0CC),
                Color(0xFFFFD47A),
                Color(0xFFF5A623),
                Color(0xFF9C5C00)
            )
        ),
        AvatarColorGroup(
            key = "orange",
            shades = listOf(
                Color(0xFFFFE0D4),
                Color(0xFFFFA685),
                Color(0xFFE8521A),
                Color(0xFF8E2705)
            )
        ),
        AvatarColorGroup(
            key = "neutral",
            shades = listOf(
                Color(0xFFF2F1F4),
                Color(0xFFC7C5CD),
                Color(0xFF6C6A75),
                Color(0xFF26252B)
            )
        )
    )

    val byId: Map<String, AvatarPreset> = all.associateBy { it.id }

    fun encode(avatarId: String, colorKey: String, toneIndex: Int): String {
        val safeId = if (avatarId in byId) avatarId else DEFAULT_AVATAR_ID
        val safeGroup = colorGroups.find { it.key == colorKey } ?: colorGroups.first()
        val safeTone = toneIndex.coerceIn(0, safeGroup.shades.lastIndex)
        return "$PREFIX$safeId:${safeGroup.key}:$safeTone"
    }

    fun parse(raw: String?): ParsedAvatarPreset? {
        if (raw.isNullOrBlank() || !raw.startsWith(PREFIX)) return null
        val parts = raw.removePrefix(PREFIX).split(":")
        val id = parts.getOrNull(0) ?: return null
        val preset = byId[id] ?: return null
        val key = parts.getOrNull(1) ?: DEFAULT_COLOR_KEY
        val group = colorGroups.find { it.key == key } ?: colorGroups.first()
        val tone = (parts.getOrNull(2)?.toIntOrNull() ?: DEFAULT_TONE_INDEX).coerceIn(0, group.shades.lastIndex)
        return ParsedAvatarPreset(
            preset = preset,
            colorKey = group.key,
            toneIndex = tone,
            bgColor = group.shades[tone]
        )
    }

    fun colorFor(colorKey: String, toneIndex: Int): Color {
        val group = colorGroups.find { it.key == colorKey } ?: colorGroups.first()
        return group.shades[toneIndex.coerceIn(0, group.shades.lastIndex)]
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AvatarPickerSheet(
    currentAvatarUrl: String?,
    onSelectPreset: (String) -> Unit,
    onPickCamera: () -> Unit,
    onPickGallery: () -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit
) {
    val parsed = remember(currentAvatarUrl) { AvatarPresets.parse(currentAvatarUrl) }
    var selectedAvatarId by remember(currentAvatarUrl) {
        mutableStateOf(parsed?.preset?.id ?: AvatarPresets.DEFAULT_AVATAR_ID)
    }
    var selectedColorKey by remember(currentAvatarUrl) {
        mutableStateOf(parsed?.colorKey ?: AvatarPresets.DEFAULT_COLOR_KEY)
    }
    var selectedToneIndex by remember(currentAvatarUrl) {
        mutableIntStateOf(parsed?.toneIndex ?: AvatarPresets.DEFAULT_TONE_INDEX)
    }

    val activeGroup = remember(selectedColorKey) {
        AvatarPresets.colorGroups.find { it.key == selectedColorKey } ?: AvatarPresets.colorGroups.first()
    }
    val previewBg = activeGroup.shades[selectedToneIndex.coerceIn(0, 3)]
    val previewPreset = AvatarPresets.byId[selectedAvatarId] ?: AvatarPresets.all.first()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = SurfaceDark,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp)
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top bar: live preview + Camera / Gallery / Remove + Done
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .background(previewBg)
                        .border(2.dp, SurfaceWhite.copy(alpha = 0.35f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = previewPreset.resId),
                        contentDescription = "Avatar preview",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = 4.dp)
                    )
                }

                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(SurfaceContainerHigh)
                            .clickable {
                                onDismiss()
                                onPickCamera()
                            }
                            .testTag("avatar_picker_camera"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.PhotoCamera, contentDescription = "Camera", tint = OnSurface, modifier = Modifier.size(18.dp))
                    }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(SurfaceContainerHigh)
                            .clickable {
                                onDismiss()
                                onPickGallery()
                            }
                            .testTag("avatar_picker_gallery"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.PhotoLibrary, contentDescription = "Gallery", tint = OnSurface, modifier = Modifier.size(18.dp))
                    }
                    if (!currentAvatarUrl.isNullOrBlank()) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(ErrorColor.copy(alpha = 0.14f))
                                .clickable {
                                    onRemove()
                                    onDismiss()
                                }
                                .testTag("avatar_picker_remove"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.Delete, contentDescription = "Remove", tint = ErrorColor, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                Surface(
                    onClick = {
                        onSelectPreset(AvatarPresets.encode(selectedAvatarId, selectedColorKey, selectedToneIndex))
                        onDismiss()
                    },
                    shape = CircleShape,
                    color = PrimaryPurple,
                    modifier = Modifier.testTag("avatar_picker_save")
                ) {
                    Text(
                        text = "Save",
                        style = MaterialTheme.typography.labelLarge,
                        color = SurfaceWhite,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                    )
                }
            }

            // Minimal color row (6 app colors) + 4 tone shades (most light, lighter, normal, hard)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(SurfaceContainer)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AvatarPresets.colorGroups.forEach { group ->
                        val isSelected = group.key == selectedColorKey
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(group.shades[2])
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) SurfaceWhite else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { selectedColorKey = group.key },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    tint = if (group.key == "green" || group.key == "yellow") Color(0xFF0A0A0A) else SurfaceWhite,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                // 4 tone pills: most light, lighter, normal, hard
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    activeGroup.shades.forEachIndexed { idx, shade ->
                        val isSel = idx == selectedToneIndex
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(30.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(shade)
                                .border(
                                    width = if (isSel) 2.dp else 1.dp,
                                    color = if (isSel) SurfaceWhite else OutlineVariant.copy(alpha = 0.25f),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { selectedToneIndex = idx }
                        )
                    }
                }
            }

            // Clean 4-column pixel art grid previewed live on selected color + tone
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(310.dp)
            ) {
                items(AvatarPresets.all, key = { it.id }) { preset ->
                    val isSel = preset.id == selectedAvatarId
                    Box(
                        modifier = Modifier
                            .aspectRatio(1f)
                            .clip(CircleShape)
                            .background(previewBg)
                            .border(
                                width = if (isSel) 3.dp else 1.dp,
                                color = if (isSel) SurfaceWhite else SurfaceWhite.copy(alpha = 0.14f),
                                shape = CircleShape
                            )
                            .clickable {
                                selectedAvatarId = preset.id
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = preset.resId),
                            contentDescription = preset.id,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(top = 6.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))
        }
    }
}
