package com.example.util

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.util.concurrent.ConcurrentHashMap

enum class UpiAppStatus {
    UPI_READY,
    UPI_DISABLED,
    WALLET_ONLY
}

data class InstalledUpiApp(
    val packageName: String,
    val label: String,
    val shortName: String,
    val icon: ImageBitmap?,
    val status: UpiAppStatus = UpiAppStatus.UPI_READY
) {
    val upiReady: Boolean get() = status == UpiAppStatus.UPI_READY
}

/**
 * Discovers real UPI & payment apps installed on the device using Android's upi://pay
 * intent resolution (active + disabled handlers) plus known payment packages declared
 * in <queries> — zero QUERY_ALL_PACKAGES needed.
 */
object UpiAppsHelper {

    private val iconCache = ConcurrentHashMap<String, ImageBitmap>()

    private val preferredOrder = listOf(
        "com.google.android.apps.nbu.paisa.user", // Google Pay
        "com.phonepe.app",                        // PhonePe
        "net.one97.paytm",                        // Paytm
        "in.org.npci.upiapp",                     // BHIM
        "indwin.c3.shareapp",                     // Slice
        "com.kotak811mobilebankingapp.instantsavingsupiscanandpayrecharge", // Kotak 811
        "com.whatsapp",                           // WhatsApp
        "com.flipkart.android",                   // Flipkart UPI
        "in.amazon.mShop.android.shopping",       // Amazon Pay
        "com.popclub.android",                    // POP UPI
        "com.nextbillion.groww",                  // Groww
        "com.jio.myjio",                          // MyJio / JioPay
        "com.dreamplug.androidapp",               // CRED
        "money.super.payments",                   // super.money
        "com.naviapp",                            // Navi
        "com.mobikwik_new",                       // MobiKwik
        "com.bharatpe.app",                       // BharatPe
        "com.freecharge.android",                 // Freecharge
        "com.tatadigital.tcp",                    // Tata Neu
        "com.fampay.in",                          // FamPay
        "money.jupiter",                          // Jupiter
        "com.epifi.paisa",                        // Fi
        "in.indwealth",                           // INDmoney
        "com.myairtelapp",                        // Airtel Thanks
        "com.enstage.wibmo.hdfc",                 // PayZapp
        "com.icicibank.pockets",                  // Pockets
        "com.sbi.lotusintouch",                   // YONO SBI
        "com.axis.mobile",                        // Axis Mobile
        "com.csam.icici.bank.imobile",            // iMobile
        "com.snapwork.hdfc",                      // HDFC Bank
        "com.google.android.apps.walletnfcrel"    // Google Wallet (NFC/Cards)
    )

    private val walletOnlyPackages = setOf(
        "com.google.android.apps.walletnfcrel"
    )

    private val knownPaymentPackages = listOf(
        "com.google.android.apps.nbu.paisa.user",
        "com.phonepe.app",
        "net.one97.paytm",
        "in.amazon.mShop.android.shopping",
        "in.org.npci.upiapp",
        "com.dreamplug.androidapp",
        "com.whatsapp",
        "com.kotak811mobilebankingapp.instantsavingsupiscanandpayrecharge",
        "indwin.c3.shareapp",
        "com.flipkart.android",
        "com.popclub.android",
        "com.nextbillion.groww",
        "com.jio.myjio",
        "com.google.android.apps.walletnfcrel",
        "money.super.payments",
        "com.naviapp",
        "com.mobikwik_new",
        "com.bharatpe.app",
        "com.freecharge.android",
        "com.tatadigital.tcp",
        "com.fampay.in",
        "money.jupiter",
        "com.epifi.paisa",
        "in.indwealth",
        "com.myairtelapp",
        "com.enstage.wibmo.hdfc",
        "com.icicibank.pockets",
        "com.sbi.lotusintouch",
        "com.axis.mobile",
        "com.csam.icici.bank.imobile",
        "com.snapwork.hdfc"
    )

    fun getInstalledUpiApps(context: Context): List<InstalledUpiApp> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("upi://pay?pa=test@upi&pn=PayDex&cu=INR"))

        val activeResolved = queryActivitiesSafe(pm, intent, PackageManager.MATCH_ALL)
        val allResolved = queryActivitiesSafe(
            pm,
            intent,
            PackageManager.MATCH_ALL or PackageManager.MATCH_DISABLED_COMPONENTS
        )

        val myPkg = context.packageName
        val activePackages = HashSet<String>()
        val resultMap = LinkedHashMap<String, InstalledUpiApp>()

        for (info in activeResolved) {
            val pkg = info.activityInfo?.packageName ?: continue
            if (pkg == myPkg) continue
            activePackages.add(pkg)
            if (!resultMap.containsKey(pkg)) {
                resultMap[pkg] = buildFromResolveInfo(pm, info, pkg, UpiAppStatus.UPI_READY)
            }
        }

        for (info in allResolved) {
            val pkg = info.activityInfo?.packageName ?: continue
            if (pkg == myPkg || resultMap.containsKey(pkg)) continue
            resultMap[pkg] = buildFromResolveInfo(pm, info, pkg, UpiAppStatus.UPI_DISABLED)
        }

        // Fallback: check known payment packages (handles apps whose UPI handler is masked
        // or NFC wallets such as Google Wallet).
        for (pkg in knownPaymentPackages) {
            if (pkg == myPkg || resultMap.containsKey(pkg)) continue
            try {
                val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getApplicationInfo(pkg, PackageManager.ApplicationInfoFlags.of(0L))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getApplicationInfo(pkg, 0)
                }
                val rawLabel = try {
                    pm.getApplicationLabel(appInfo).toString().trim()
                } catch (_: Exception) {
                    pkg.substringAfterLast('.')
                }.ifBlank { pkg.substringAfterLast('.') }

                val icon = iconCache[pkg] ?: try {
                    val drawable = pm.getApplicationIcon(appInfo)
                    drawableToImageBitmap(drawable, 144)?.also { iconCache[pkg] = it }
                } catch (_: Exception) {
                    null
                }

                val status = when {
                    pkg in walletOnlyPackages -> UpiAppStatus.WALLET_ONLY
                    pkg in activePackages -> UpiAppStatus.UPI_READY
                    else -> UpiAppStatus.UPI_DISABLED
                }

                resultMap[pkg] = InstalledUpiApp(
                    packageName = pkg,
                    label = rawLabel,
                    shortName = shortLabelFor(pkg, rawLabel),
                    icon = icon,
                    status = status
                )
            } catch (_: PackageManager.NameNotFoundException) {
                // Not installed on device
            } catch (_: Exception) {
                // Skip unreadable package metadata
            }
        }

        return resultMap.values.sortedWith(
            compareBy<InstalledUpiApp>(
                { it.status.ordinal },
                {
                    val idx = preferredOrder.indexOf(it.packageName)
                    if (idx >= 0) idx else Int.MAX_VALUE
                },
                { it.label.lowercase() }
            )
        )
    }

    private fun queryActivitiesSafe(
        pm: PackageManager,
        intent: Intent,
        flags: Int
    ): List<ResolveInfo> {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(flags.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(intent, flags)
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun buildFromResolveInfo(
        pm: PackageManager,
        info: ResolveInfo,
        pkg: String,
        status: UpiAppStatus
    ): InstalledUpiApp {
        val rawLabel = try {
            val appLabel = info.activityInfo?.applicationInfo?.let { pm.getApplicationLabel(it).toString().trim() }
            appLabel?.takeIf { it.isNotBlank() } ?: info.loadLabel(pm).toString().trim()
        } catch (_: Exception) {
            pkg.substringAfterLast('.')
        }.ifBlank { pkg.substringAfterLast('.') }

        val icon = iconCache[pkg] ?: try {
            val appDrawable = info.activityInfo?.applicationInfo?.let { pm.getApplicationIcon(it) }
            val drawable = appDrawable ?: info.loadIcon(pm)
            drawableToImageBitmap(drawable, 144)?.also { iconCache[pkg] = it }
        } catch (_: Exception) {
            null
        }

        return InstalledUpiApp(
            packageName = pkg,
            label = rawLabel,
            shortName = shortLabelFor(pkg, rawLabel),
            icon = icon,
            status = status
        )
    }

    private fun shortLabelFor(pkg: String, rawLabel: String): String = when {
        pkg == "com.google.android.apps.nbu.paisa.user" -> "GPay"
        pkg == "com.phonepe.app" -> "PhonePe"
        pkg == "in.amazon.mShop.android.shopping" -> "Amazon"
        pkg == "in.org.npci.upiapp" -> "BHIM"
        pkg == "com.dreamplug.androidapp" -> "CRED"
        pkg == "com.whatsapp" -> "WhatsApp"
        pkg == "com.flipkart.android" -> "Flipkart"
        pkg == "indwin.c3.shareapp" -> "Slice"
        pkg.startsWith("com.kotak811") -> "Kotak"
        pkg == "com.popclub.android" -> "POP"
        pkg == "com.nextbillion.groww" -> "Groww"
        pkg == "com.jio.myjio" -> "MyJio"
        pkg == "com.google.android.apps.walletnfcrel" -> "Wallet"
        pkg == "money.super.payments" -> "super"
        pkg == "com.tatadigital.tcp" -> "Tata Neu"
        pkg == "com.myairtelapp" -> "Airtel"
        pkg == "com.enstage.wibmo.hdfc" -> "PayZapp"
        rawLabel.equals("Google Pay", ignoreCase = true) -> "GPay"
        rawLabel.equals("Amazon Pay", ignoreCase = true) -> "Amazon"
        rawLabel.equals("Google Wallet", ignoreCase = true) -> "Wallet"
        rawLabel.endsWith(" UPI", ignoreCase = true) -> rawLabel.dropLast(4).trim()
        rawLabel.endsWith(" Pay", ignoreCase = true) && rawLabel.length > 8 -> rawLabel.dropLast(4).trim()
        else -> rawLabel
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
