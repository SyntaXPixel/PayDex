package com.example.ui.screens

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.model.ContactItem
import com.example.ui.components.topographicTexture
import com.example.ui.theme.OnSurface
import com.example.ui.theme.OnSurfaceVariant
import com.example.ui.theme.OutlineColor
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PureBlack
import com.example.ui.theme.SurfaceContainerHigh
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.amoledCanvas
import com.example.ui.viewmodel.PayDexViewModel

@Composable
fun SelectIndividualsScreen(
    viewModel: PayDexViewModel,
    modifier: Modifier = Modifier
) {
    val selectedIds by viewModel.selectedIndividualIds.collectAsStateWithLifecycle()
    val allContacts by viewModel.customContacts.collectAsStateWithLifecycle()
    var searchQuery by remember { mutableStateOf("") }

    val filteredContacts = remember(searchQuery, allContacts) {
        if (searchQuery.isBlank()) {
            allContacts
        } else {
            allContacts.filter {
                it.name.contains(searchQuery, ignoreCase = true) ||
                    it.upiId.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(amoledCanvas())
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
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
                    modifier = Modifier.testTag("select_indiv_close")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close",
                        tint = PrimaryPurple
                    )
                }

                Text(
                    text = "People",
                    style = MaterialTheme.typography.headlineMedium,
                    color = OnSurface,
                    fontWeight = FontWeight.ExtraBold
                )

                IconButton(
                    onClick = { viewModel.confirmIndividualsForSplit() },
                    modifier = Modifier.testTag("select_indiv_confirm")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = "Confirm",
                        tint = if (selectedIds.isNotEmpty()) PrimaryPurple else OnSurfaceVariant.copy(alpha = 0.4f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Search Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(CircleShape)
                    .background(SurfaceContainerHigh)
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = "Search",
                    tint = OutlineColor
                )
                BasicTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = OnSurface),
                    cursorBrush = SolidColor(PrimaryPurple),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("search_friends_input"),
                    decorationBox = { innerTextField ->
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Search",
                                style = MaterialTheme.typography.bodyLarge,
                                color = OutlineColor
                            )
                        }
                        innerTextField()
                    }
                )
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { searchQuery = "" },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Clear", tint = OnSurfaceVariant, modifier = Modifier.size(16.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Pill List of Individuals
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (filteredContacts.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (searchQuery.isNotBlank()) "No matches" else "No contacts yet",
                                style = MaterialTheme.typography.titleMedium,
                                color = OnSurfaceVariant
                            )
                        }
                    }
                } else {
                    items(filteredContacts, key = { it.id }) { contact ->
                        val isChecked = selectedIds.contains(contact.id)
                        IndividualPillItem(
                            contact = contact,
                            isChecked = isChecked,
                            onToggle = { viewModel.toggleIndividualSelection(contact.id) }
                        )
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(80.dp))
                }
            }
        }
    }
}

@Composable
private fun IndividualPillItem(
    contact: ContactItem,
    isChecked: Boolean,
    onToggle: () -> Unit
) {
    val pillBgColor = try {
        Color(android.graphics.Color.parseColor(contact.colorHex))
    } catch (_: Exception) {
        Color(0xFF7B5CF5)
    }

    val isBrightBg = contact.colorHex.equals("#FFB4AB", ignoreCase = true) ||
        contact.colorHex.equals("#F5A623", ignoreCase = true) ||
        contact.colorHex.equals("#6DD400", ignoreCase = true)
    val textAndCheckColor = if (isBrightBg) PureBlack else SurfaceWhite

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(80.dp)
            .clip(CircleShape)
            .background(pillBgColor)
            .topographicTexture(textAndCheckColor.copy(alpha = 0.08f))
            .clickable(onClick = onToggle)
            .padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Avatar
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .border(2.dp, PureBlack.copy(alpha = 0.2f), CircleShape)
                    .background(SurfaceWhite.copy(alpha = 0.25f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Person,
                    contentDescription = contact.name,
                    tint = textAndCheckColor,
                    modifier = Modifier.size(30.dp)
                )
            }

            Text(
                text = contact.name,
                style = MaterialTheme.typography.titleLarge,
                color = textAndCheckColor,
                fontWeight = FontWeight.Bold
            )
        }

        // Circular Checkbox
        Box(
            modifier = Modifier
                .padding(end = 6.dp)
                .size(34.dp)
                .clip(CircleShape)
                .background(if (isChecked) textAndCheckColor else Color.Transparent)
                .border(2.5.dp, textAndCheckColor.copy(alpha = if (isChecked) 1f else 0.5f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (isChecked) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = "Selected",
                    tint = pillBgColor,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
