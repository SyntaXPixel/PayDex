package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.topographicTexture
import com.example.ui.theme.OnSurface
import com.example.ui.theme.OutlineVariant
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.SecondaryBlue
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceWhite
import com.example.ui.viewmodel.PayDexViewModel
import com.example.ui.viewmodel.ScreenState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SplitSelectModal(
    viewModel: PayDexViewModel,
    modifier: Modifier = Modifier
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = { viewModel.closeSplitSelectModal() },
        sheetState = sheetState,
        containerColor = SurfaceDark,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = null,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
                .navigationBarsPadding()
                .padding(bottom = 12.dp)
        ) {
            // Drag handle & Close button row
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .width(44.dp)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(OutlineVariant.copy(alpha = 0.6f))
                )

                IconButton(
                    onClick = { viewModel.closeSplitSelectModal() },
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close",
                        tint = OnSurface
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Bento Grid for Groups vs Individuals
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Groups Bento Card
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(24.dp))
                        .background(PrimaryPurple)
                        .topographicTexture(Color.White.copy(alpha = 0.15f))
                        .clickable {
                            viewModel.closeSplitSelectModal()
                            viewModel.navigateTo(ScreenState.SELECT_GROUP)
                        }
                        .padding(20.dp)
                        .testTag("split_mode_groups"),
                    contentAlignment = Alignment.TopStart
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Groups,
                            contentDescription = "Groups",
                            tint = SurfaceWhite,
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        Text(
                            text = "Groups",
                            style = MaterialTheme.typography.headlineMedium.copy(fontSize = 22.sp),
                            color = SurfaceWhite,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Individuals Bento Card
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(24.dp))
                        .background(SecondaryBlue)
                        .topographicTexture(Color.White.copy(alpha = 0.15f))
                        .clickable {
                            viewModel.closeSplitSelectModal()
                            viewModel.navigateTo(ScreenState.SELECT_INDIVIDUALS)
                        }
                        .padding(20.dp)
                        .testTag("split_mode_individuals"),
                    contentAlignment = Alignment.TopStart
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Person,
                            contentDescription = "Individuals",
                            tint = SurfaceWhite,
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        Text(
                            text = "Individuals",
                            style = MaterialTheme.typography.headlineMedium.copy(fontSize = 22.sp),
                            color = SurfaceWhite,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
