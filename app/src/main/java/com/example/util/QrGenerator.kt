package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.core.content.FileProvider
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.io.File
import java.io.FileOutputStream
import java.util.EnumMap
import java.util.Locale

data class DetectedUpiApp(
    val appName: String,
    val appPackage: String?
)

/**
 * Offline branded UPI QR generator powered by ZXing core (ErrorCorrectionLevel.H).
 * Draws crisp rounded modules + finder eyes + centered real app launcher icon,
 * safely preserves signed bank QR payloads verbatim, and shares via FileProvider.
 */
object QrGenerator {

    private val SIGNED_PARAM_REGEX = Regex("(?:[?&])sign=[^&]+", RegexOption.IGNORE_CASE)
    private val AMOUNT_PARAM_REGEX = Regex("([?&])am=[^&]*", RegexOption.IGNORE_CASE)

    private val HANDLE_APP_MAP: Map<String, Pair<String, String>> = mapOf(
        // Google Pay
        "okaxis" to ("GPay" to "com.google.android.apps.nbu.paisa.user"),
        "okhdfcbank" to ("GPay" to "com.google.android.apps.nbu.paisa.user"),
        "okicici" to ("GPay" to "com.google.android.apps.nbu.paisa.user"),
        "oksbi" to ("GPay" to "com.google.android.apps.nbu.paisa.user"),
        "okbizaxis" to ("GPay" to "com.google.android.apps.nbu.paisa.user"),
        // PhonePe
        "ybl" to ("PhonePe" to "com.phonepe.app"),
        "ibl" to ("PhonePe" to "com.phonepe.app"),
        "axl" to ("PhonePe" to "com.phonepe.app"),
        // Paytm
        "paytm" to ("Paytm" to "net.one97.paytm"),
        "ptyes" to ("Paytm" to "net.one97.paytm"),
        "ptys" to ("Paytm" to "net.one97.paytm"),
        "ptsbi" to ("Paytm" to "net.one97.paytm"),
        "pthdfc" to ("Paytm" to "net.one97.paytm"),
        "ptaxis" to ("Paytm" to "net.one97.paytm"),
        // BHIM
        "upi" to ("BHIM" to "in.org.npci.upiapp"),
        // Slice
        "slice" to ("Slice" to "indwin.c3.shareapp"),
        "slicepay" to ("Slice" to "indwin.c3.shareapp"),
        // Amazon Pay
        "apl" to ("Amazon" to "in.amazon.mShop.android.shopping"),
        "yapl" to ("Amazon" to "in.amazon.mShop.android.shopping"),
        "rapl" to ("Amazon" to "in.amazon.mShop.android.shopping"),
        // WhatsApp
        "waicici" to ("WhatsApp" to "com.whatsapp"),
        "waaxis" to ("WhatsApp" to "com.whatsapp"),
        "wasbi" to ("WhatsApp" to "com.whatsapp"),
        "wahdfcbank" to ("WhatsApp" to "com.whatsapp"),
        // Others
        "kotak" to ("Kotak" to "com.kotak811mobilebankingapp.instantsavingsupiscanandpayrecharge"),
        "kbl" to ("Kotak" to "com.kotak811mobilebankingapp.instantsavingsupiscanandpayrecharge"),
        "fkaxis" to ("Flipkart" to "com.flipkart.android"),
        "jio" to ("MyJio" to "com.jio.myjio"),
        "jiopay" to ("MyJio" to "com.jio.myjio"),
        "cred" to ("CRED" to "com.dreamplug.androidapp"),
        "superyes" to ("super" to "money.super.payments"),
        "naviaxis" to ("Navi" to "com.naviapp"),
        "jupiteraxis" to ("Jupiter" to "money.jupiter"),
        "ikwik" to ("MobiKwik" to "com.mobikwik_new"),
        "freecharge" to ("Freecharge" to "com.freecharge.android"),
        "fam" to ("FamPay" to "com.fampay.in"),
        "airtel" to ("Airtel" to "com.myairtelapp"),
        "pop" to ("POP" to "com.popclub.android"),
        "groww" to ("Groww" to "com.nextbillion.groww")
    )

    fun isSignedUpiPayload(rawPayload: String): Boolean {
        return SIGNED_PARAM_REGEX.containsMatchIn(rawPayload)
    }

    /**
     * Appends or replaces `am=` ONLY on unsigned `upi://pay` URIs.
     * Signed bank QRs and bare VPAs are returned verbatim so signatures stay valid.
     */
    fun appendAmountIfSafe(rawPayload: String, amountStr: String): String {
        val raw = rawPayload.trim()
        if (!raw.startsWith("upi://pay", ignoreCase = true)) return raw
        if (isSignedUpiPayload(raw)) return raw

        val cleaned = amountStr.trim().filter { it.isDigit() || it == '.' }
        val amount = cleaned.toDoubleOrNull() ?: return raw
        if (amount <= 0.0) return raw

        val formatted = if (amount % 1.0 == 0.0) {
            amount.toLong().toString()
        } else {
            String.format(Locale.US, "%.2f", amount).trimEnd('0').trimEnd('.')
        }

        return if (AMOUNT_PARAM_REGEX.containsMatchIn(raw)) {
            raw.replace(AMOUNT_PARAM_REGEX) { match ->
                "${match.groupValues[1]}am=$formatted"
            }
        } else {
            val sep = if (raw.contains('?')) {
                if (raw.endsWith('?') || raw.endsWith('&')) "" else "&"
            } else {
                "?"
            }
            "$raw${sep}am=$formatted"
        }
    }

    fun detectAppFromUpiHandle(
        upiId: String,
        installedApps: List<InstalledUpiApp>
    ): DetectedUpiApp {
        val handle = upiId.substringAfter('@', "").trim().lowercase(Locale.US)
        val mapped = HANDLE_APP_MAP[handle]
        if (mapped != null) {
            val (canonicalName, pkg) = mapped
            val installed = installedApps.firstOrNull {
                it.packageName == pkg || it.shortName.equals(canonicalName, ignoreCase = true)
            }
            return if (installed != null) {
                DetectedUpiApp(installed.shortName, installed.packageName)
            } else {
                DetectedUpiApp(canonicalName, pkg)
            }
        }
        val firstInstalled = installedApps.firstOrNull()
        return if (firstInstalled != null) {
            DetectedUpiApp(firstInstalled.shortName, firstInstalled.packageName)
        } else {
            DetectedUpiApp("UPI", null)
        }
    }

    fun generateBrandedQr(
        context: Context,
        payload: String,
        appIcon: ImageBitmap? = null,
        accentColor: Int = Color.parseColor("#111114"),
        sizePx: Int = 900
    ): Bitmap {
        val safeSize = sizePx.coerceAtLeast(320)
        val bitmap = Bitmap.createBitmap(safeSize, safeSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)

        val safePayload = payload.trim().ifEmpty { "upi://pay" }
        val hints = EnumMap<EncodeHintType, Any>(EncodeHintType::class.java).apply {
            put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.H)
            put(EncodeHintType.CHARACTER_SET, "UTF-8")
            put(EncodeHintType.MARGIN, 0)
        }

        val matrix = QRCodeWriter().encode(safePayload, BarcodeFormat.QR_CODE, 0, 0, hints)
        val modules = matrix.width
        if (modules <= 0) return bitmap

        // Proper white quiet zone (at least 3 modules on each side)
        val quietModules = 3.2f
        val totalSpan = modules + quietModules * 2f
        val moduleSize = safeSize.toFloat() / totalSpan
        val origin = quietModules * moduleSize

        // Keep dark high-contrast ink so every camera scanner decodes instantly
        val moduleInk = ensureDarkContrast(accentColor)
        val modulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = moduleInk
            style = Paint.Style.FILL
        }

        // Reserve center rounded badge (~19% width) safely within Level H recovery
        val centerIdx = modules / 2f
        val badgeRadiusModules = if (appIcon != null) (modules * 0.115f).coerceIn(2.6f, 6.2f) else 0f
        val badgeHalf = badgeRadiusModules + 0.55f

        val dotGap = moduleSize * 0.08f
        val dotRadius = moduleSize * 0.34f
        val rect = RectF()

        for (y in 0 until modules) {
            for (x in 0 until modules) {
                if (!matrix.get(x, y)) continue
                // Draw the 3 finder eyes cleanly as crisp rounded frames below
                if (isInFinderPattern(x, y, modules)) continue
                // Skip modules strictly underneath center app logo badge
                if (appIcon != null &&
                    kotlin.math.abs((x + 0.5f) - centerIdx) < badgeHalf &&
                    kotlin.math.abs((y + 0.5f) - centerIdx) < badgeHalf
                ) {
                    continue
                }
                val left = origin + x * moduleSize + dotGap
                val top = origin + y * moduleSize + dotGap
                val right = origin + (x + 1) * moduleSize - dotGap
                val bottom = origin + (y + 1) * moduleSize - dotGap
                rect.set(left, top, right, bottom)
                canvas.drawRoundRect(rect, dotRadius, dotRadius, modulePaint)
            }
        }

        // Draw 3 crisp rounded finder eyes
        drawFinderEye(canvas, origin, origin, moduleSize, moduleInk, moduleInk)
        drawFinderEye(canvas, origin + (modules - 7) * moduleSize, origin, moduleSize, moduleInk, moduleInk)
        drawFinderEye(canvas, origin, origin + (modules - 7) * moduleSize, moduleSize, moduleInk, moduleInk)

        // Stamp centered real app launcher icon inside white rounded badge
        if (appIcon != null) {
            val badgePx = badgeRadiusModules * 2f * moduleSize
            val cx = safeSize / 2f
            val cy = safeSize / 2f
            val badgeRect = RectF(
                cx - badgePx / 2f,
                cy - badgePx / 2f,
                cx + badgePx / 2f,
                cy + badgePx / 2f
            )
            val corner = badgePx * 0.28f

            val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                style = Paint.Style.FILL
            }
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#E6E6EB")
                style = Paint.Style.STROKE
                strokeWidth = (moduleSize * 0.45f).coerceAtLeast(3f)
            }
            canvas.drawRoundRect(badgeRect, corner, corner, whitePaint)
            canvas.drawRoundRect(badgeRect, corner, corner, borderPaint)

            val pad = badgePx * 0.14f
            val iconRect = RectF(
                badgeRect.left + pad,
                badgeRect.top + pad,
                badgeRect.right - pad,
                badgeRect.bottom - pad
            )
            val clipPath = Path().apply {
                addRoundRect(iconRect, corner * 0.72f, corner * 0.72f, Path.Direction.CW)
            }
            try {
                val srcBitmap = appIcon.asAndroidBitmap()
                if (!srcBitmap.isRecycled) {
                    canvas.save()
                    canvas.clipPath(clipPath)
                    val srcRect = Rect(0, 0, srcBitmap.width, srcBitmap.height)
                    val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                    canvas.drawBitmap(srcBitmap, srcRect, iconRect, bmpPaint)
                    canvas.restore()
                }
            } catch (_: Exception) {
                // Keep clean QR if bitmap cannot be copied
            }
        }

        // Subtle outer mark for clean card rendering (no clutter)
        return bitmap
    }

    private fun isInFinderPattern(x: Int, y: Int, size: Int): Boolean {
        val inTopLeft = x < 7 && y < 7
        val inTopRight = x >= size - 7 && y < 7
        val inBottomLeft = x < 7 && y >= size - 7
        return inTopLeft || inTopRight || inBottomLeft
    }

    private fun drawFinderEye(
        canvas: Canvas,
        left: Float,
        top: Float,
        moduleSize: Float,
        outerColor: Int,
        innerColor: Int
    ) {
        val outerSize = 7f * moduleSize
        val outerRect = RectF(left, top, left + outerSize, top + outerSize)
        val outerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = outerColor
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(outerRect, moduleSize * 1.9f, moduleSize * 1.9f, outerPaint)

        val cutRect = RectF(
            left + moduleSize,
            top + moduleSize,
            left + outerSize - moduleSize,
            top + outerSize - moduleSize
        )
        val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(cutRect, moduleSize * 1.25f, moduleSize * 1.25f, whitePaint)

        val dotRect = RectF(
            left + 2f * moduleSize,
            top + 2f * moduleSize,
            left + outerSize - 2f * moduleSize,
            top + outerSize - 2f * moduleSize
        )
        val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = innerColor
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(dotRect, moduleSize * 0.95f, moduleSize * 0.95f, innerPaint)
    }

    private fun ensureDarkContrast(color: Int): Int {
        val r = Color.red(color)
        val g = Color.green(color)
        val b = Color.blue(color)
        val luminance = (0.299 * r + 0.587 * g + 0.114 * b) / 255.0
        return if (luminance > 0.36) Color.parseColor("#111114") else color
    }

    /**
     * Writes a QR PNG safely under `cacheDir/receipts/` (matching `file_paths.xml`)
     * and returns a shareable chooser [Intent] without blocking the main thread.
     */
    fun buildShareQrIntent(context: Context, bitmap: Bitmap, label: String): Intent? {
        return try {
            val dir = File(context.cacheDir, "receipts").apply { mkdirs() }
            dir.listFiles { f -> f.name.startsWith("shared_qr_") }?.forEach { old ->
                if (System.currentTimeMillis() - old.lastModified() > 10 * 60_000L) {
                    old.delete()
                }
            }
            val safeName = label.lowercase(Locale.US)
                .replace(Regex("[^a-z0-9]+"), "_")
                .trim('_')
                .ifBlank { "upi" }
            val outFile = File(dir, "shared_qr_${safeName}_${System.currentTimeMillis()}.png")
            FileOutputStream(outFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
            }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, label.ifBlank { "My UPI QR" })
                putExtra(Intent.EXTRA_TEXT, label.ifBlank { "Scan to pay via UPI" })
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            Intent.createChooser(sendIntent, "Share QR").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Shares a QR PNG safely using the app's configured FileProvider (`cacheDir/receipts/`).
     */
    fun shareQrBitmap(context: Context, bitmap: Bitmap, label: String): Boolean {
        val chooser = buildShareQrIntent(context, bitmap, label) ?: return false
        return try {
            context.startActivity(chooser)
            true
        } catch (_: Exception) {
            false
        }
    }
}
