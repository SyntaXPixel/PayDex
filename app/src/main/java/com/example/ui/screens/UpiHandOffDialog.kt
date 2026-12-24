package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.bentoClickable
import com.example.ui.components.popEntrance
import com.example.ui.components.topographicTexture
import com.example.ui.theme.ErrorColor
import com.example.ui.theme.GreenSettled
import com.example.ui.theme.HankenGrotesk
import com.example.ui.theme.OnSurface
import com.example.ui.theme.OnSurfaceVariant
import com.example.ui.theme.PureBlack
import com.example.ui.theme.SurfaceContainerHigh
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceWhite
import com.example.ui.viewmodel.PayDexViewModel
import java.text.DecimalFormat

@Composable
fun PaymentSuccessDialog(
    viewModel: PayDexViewModel,
    modifier: Modifier = Modifier
) {
    val draft by viewModel.draftPayment.collectAsStateWithLifecycle()
    val selectedTx by viewModel.selectedTransaction.collectAsStateWithLifecycle()
    val snapshot by viewModel.lastIndexedSnapshot.collectAsStateWithLifecycle()
    val df = DecimalFormat("#.##")

    val amountDisplay = snapshot?.let { df.format(it.first) }
        ?: draft.amountText.ifBlank {
            selectedTx?.let { df.format(it.amount) } ?: "0"
        }
    val merchantName = snapshot?.second?.ifBlank { "Saved" }
        ?: draft.payeeName.ifBlank {
            selectedTx?.payeeName ?: "Saved"
        }

    Dialog(onDismissRequest = { viewModel.dismissPaymentSuccessToHome() }) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .popEntrance()
                .clip(RoundedCornerShape(32.dp))
                .background(SurfaceDark)
                .border(1.5.dp, GreenSettled.copy(alpha = 0.5f), RoundedCornerShape(32.dp))
                .topographicTexture(Color.White.copy(alpha = 0.05f))
                .padding(horizontal = 24.dp, vertical = 32.dp)
                .testTag("payment_success_dialog"),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .popEntrance(delayMs = 80L)
                        .clip(CircleShape)
                        .background(GreenSettled),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = "Saved",
                        tint = PureBlack,
                        modifier = Modifier.size(30.dp)
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "₹$amountDisplay",
                    fontFamily = HankenGrotesk,
                    fontWeight = FontWeight.Black,
                    fontSize = 52.sp,
                    color = SurfaceWhite,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = merchantName,
                    fontFamily = HankenGrotesk,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = OnSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(SurfaceContainerHigh)
                            .bentoClickable(scaleDown = 0.9f) { viewModel.dismissPaymentSuccessToHome() }
                            .testTag("success_home_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Home,
                            contentDescription = "Home",
                            tint = OnSurface,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(34.dp))

                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(ErrorColor.copy(alpha = 0.14f))
                            .border(1.dp, ErrorColor.copy(alpha = 0.4f), CircleShape)
                            .bentoClickable(scaleDown = 0.9f) { viewModel.deleteIndexedTransactionFromSuccess() }
                            .testTag("success_delete_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = "Delete",
                            tint = ErrorColor,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }
        }
    }
}
