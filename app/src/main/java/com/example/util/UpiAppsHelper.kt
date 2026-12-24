package com.example.util

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.util.concurrent.ConcurrentHashMap

data class InstalledUpiApp(
    val packageName: String,
    val label: String,
    val shortName: String,
    val icon: ImageBitmap?
)

/**
 * Discovers real UPI apps installed on the device via Android's upi://pay intent resolution
 * (covered by <queries> in AndroidManifest.xml — zero QUERY_ALL_PACKAGES needed).
 */
object UpiAppsHelper {

    private val iconCache = ConcurrentHashMap<String, ImageBitmap>()

    private val preferredOrder = listOf(
        "com.google.android.apps.nbu.paisa.user", // Google Pay
        "com.phonepe.app",                        // PhonePe
        "net.one97.paytm",                        // Paytm
        "in.org.npci.upiapp",                     // BHIM
        "in.amazon.mShop.android.shopping",       // Amazon Pay
        "com.dreamplug.androidapp",               // CRED
        "com.whatsapp",                           // WhatsApp
        "indwin.c3.shareapp",                     // Slice
        "com.kotak811mobilebankingapp.instantsavingsupiscanandpayrecharge", // Kotak 811
        "com.flipkart.android",                   // Flipkart UPI
        "money.super.payments",                   // super.money
        "com.naviapp"                             // Navi
    )

    fun getInstalledUpiApps(context: Context): List<InstalledUpiApp> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("upi://pay?pa=test@upi&pn=PayDex&cu=INR"))

        val resolved = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(
                    intent,
                    PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
            }
        } catch (_: Exception) {
            emptyList()
        }

        val myPkg = context.packageName
        val seen = HashSet<String>()
        val result = mutableListOf<InstalledUpiApp>()

        for (info in resolved) {
            val pkg = info.activityInfo?.packageName ?: continue
            if (pkg == myPkg || !seen.add(pkg)) continue

            val rawLabel = try {
                info.loadLabel(pm).toString().trim()
            } catch (_: Exception) {
                pkg.substringAfterLast('.')
            }.ifBlank { pkg.substringAfterLast('.') }

            val shortLabel = when {
                pkg == "com.google.android.apps.nbu.paisa.user" -> "GPay"
                pkg == "in.amazon.mShop.android.shopping" -> "Amazon"
                pkg == "in.org.npci.upiapp" -> "BHIM"
                pkg == "com.dreamplug.androidapp" -> "CRED"
                pkg == "com.whatsapp" -> "WhatsApp"
                pkg == "com.flipkart.android" -> "Flipkart"
                pkg == "indwin.c3.shareapp" -> "Slice"
                pkg.startsWith("com.kotak811") -> "Kotak"
                rawLabel.equals("Google Pay", ignoreCase = true) -> "GPay"
                rawLabel.equals("Amazon Pay", ignoreCase = true) -> "Amazon"
                rawLabel.endsWith(" UPI", ignoreCase = true) -> rawLabel.dropLast(4).trim()
                else -> rawLabel
            }

            val icon = iconCache[pkg] ?: try {
                val drawable = info.loadIcon(pm)
                drawableToImageBitmap(drawable, 144)?.also { iconCache[pkg] = it }
            } catch (_: Exception) {
                null
            }

            result.add(
                InstalledUpiApp(
                    packageName = pkg,
                    label = rawLabel,
                    shortName = shortLabel,
                    icon = icon
                )
            )
        }

        return result.sortedWith(
            compareBy<InstalledUpiApp>(
                { pkg ->
                    val idx = preferredOrder.indexOf(pkg.packageName)
                    if (idx >= 0) idx else Int.MAX_VALUE
                },
                { it.label.lowercase() }
            )
        )
    }

    private fun drawableToImageBitmap(drawable: Drawable, sizePx: Int): ImageBitmap? {
        return try {
            if (drawable is BitmapDrawable && drawable.bitmap != null && !drawable.bitmap.isRecycled) {
                val scaled = Bitmap.createScaledBitmap(drawable.bitmap, sizePx, sizePx, true)
                scaled.asImageBitmap()
            } else {
                val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bitmap)
                drawable.setBounds(0, 0, sizePx, sizePx)
                drawable.draw(canvas)
                bitmap.asImageBitmap()
            }
        } catch (_: Exception) {
            null
        }
    }
}
