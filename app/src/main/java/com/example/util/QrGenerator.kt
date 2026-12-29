package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.core.content.FileProvider
import com.example.data.model.QrColorMode
import com.example.data.model.QrModuleStyle
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.io.File
import java.io.FileOutputStream
import java.util.EnumMap
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

data class DetectedUpiApp(
    val appName: String,
    val appPackage: String?
)

data class QrRenderOptions(
    val style: QrModuleStyle = QrModuleStyle.CLASSIC,
    val colorMode: QrColorMode = QrColorMode.LINEAR,
    val primaryColor: Int? = null,      // null = auto extracted from app logo
    val secondaryColor: Int? = null,    // null = auto harmonious shade from primary
    val rotationDeg: Float = 45f,       // 0..360° (Linear gradient)
    val linePosition: Float = 0.5f,     // 0..1 (Linear gradient transition shift)
    val circleRadius: Float = 0.85f     // 0.25..1.4 (Radial gradient radius scale)
)

/**
 * Offline branded UPI QR generator powered by ZXing core (ErrorCorrectionLevel.H).
 * Supports Classic, Dot, Leaf, Ribbon, and Prism styles, Solid / Linear / Radial gradients
 * with Rotation, Line Position, and Circle Radius controls, auto app-logo accent extraction,
 * and borderless center app icons.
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

    /**
     * Extracts the dominant vibrant accent color from a UPI app launcher icon.
     */
    fun extractLogoAccentColor(appIcon: ImageBitmap?): Int {
        val fallback = Color.parseColor("#7B5CF5")
        if (appIcon == null) return fallback
        return try {
            val src = appIcon.asAndroidBitmap()
            if (src.isRecycled) return fallback
            val scaled = Bitmap.createScaledBitmap(src, 24, 24, true)
            val hsv = FloatArray(3)
            var bestScore = -1f
            var bestColor = fallback
            val buckets = HashMap<Int, Float>()
            val bucketRgb = HashMap<Int, IntArray>()

            for (y in 0 until scaled.height) {
                for (x in 0 until scaled.width) {
                    val px = scaled.getPixel(x, y)
                    if (Color.alpha(px) < 160) continue
                    Color.colorToHSV(px, hsv)
                    val sat = hsv[1]
                    val valB = hsv[2]
                    // Ignore pure white/near-white and deep black backgrounds
                    if (sat < 0.22f || valB < 0.16f || (sat < 0.15f && valB > 0.85f)) continue
                    val hueBucket = (hsv[0] / 24f).toInt().coerceIn(0, 14)
                    val weight = sat * (0.4f + valB * 0.6f)
                    val newSum = (buckets[hueBucket] ?: 0f) + weight
                    buckets[hueBucket] = newSum
                    val acc = bucketRgb.getOrPut(hueBucket) { intArrayOf(0, 0, 0, 0) }
                    acc[0] += Color.red(px)
                    acc[1] += Color.green(px)
                    acc[2] += Color.blue(px)
                    acc[3] += 1
                    if (newSum > bestScore) {
                        bestScore = newSum
                        val cnt = acc[3].coerceAtLeast(1)
                        bestColor = Color.rgb(acc[0] / cnt, acc[1] / cnt, acc[2] / cnt)
                    }
                }
            }
            if (scaled != src) scaled.recycle()
            if (bestScore <= 0f) fallback else ensureReadableAccent(bestColor)
        } catch (_: Exception) {
            fallback
        }
    }

    /**
     * Derives a harmonious companion shade for gradients so every QR pops nicely on white.
     */
    fun deriveSecondaryGradientColor(primary: Int): Int {
        val hsv = FloatArray(3)
        Color.colorToHSV(primary, hsv)
        hsv[0] = (hsv[0] + 34f) % 360f
        hsv[1] = (hsv[1] * 1.08f).coerceIn(0.32f, 0.96f)
        hsv[2] = (hsv[2] * 0.62f).coerceIn(0.14f, 0.56f)
        return Color.HSVToColor(hsv)
    }

    /**
     * Legacy helper delegating to [generateStyledQr] so existing callers stay compatible.
     */
    fun generateBrandedQr(
        context: Context,
        payload: String,
        appIcon: ImageBitmap? = null,
        accentColor: Int = Color.parseColor("#111114"),
        sizePx: Int = 900
    ): Bitmap = generateStyledQr(
        context = context,
        payload = payload,
        appIcon = appIcon,
        options = QrRenderOptions(
            style = QrModuleStyle.CLASSIC,
            colorMode = QrColorMode.LINEAR,
            primaryColor = accentColor.takeIf { it != Color.parseColor("#111114") }
        ),
        sizePx = sizePx
    )

    fun generateStyledQr(
        context: Context,
        payload: String,
        appIcon: ImageBitmap? = null,
        options: QrRenderOptions = QrRenderOptions(),
        sizePx: Int = 900
    ): Bitmap {
        val safeSize = sizePx.coerceAtLeast(360)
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

        // Clean crisp white quiet zone around the QR
        val quietModules = 2.6f
        val totalSpan = modules + quietModules * 2f
        val moduleSize = safeSize.toFloat() / totalSpan
        val origin = quietModules * moduleSize

        val primaryInk = ensureReadableAccent(options.primaryColor ?: extractLogoAccentColor(appIcon))
        val secondaryInk = ensureReadableAccent(options.secondaryColor ?: deriveSecondaryGradientColor(primaryInk))

        val inkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            shader = buildGradientShader(
                size = safeSize.toFloat(),
                mode = options.colorMode,
                primary = primaryInk,
                secondary = secondaryInk,
                rotationDeg = options.rotationDeg,
                linePosition = options.linePosition,
                circleRadius = options.circleRadius
            )
            if (options.colorMode == QrColorMode.SOLID) {
                color = primaryInk
            }
        }

        // Tight footprint behind the centered app logo (~18.5% width) — NO border or white halo box
        val centerIdx = modules / 2f
        val iconSpanModules = if (appIcon != null) (modules * 0.195f).coerceIn(4.8f, 9.5f) else 0f
        val clearHalf = iconSpanModules / 2f + 0.35f

        val rect = RectF()
        val diamondPath = Path()
        val leafPath = Path()

        for (y in 0 until modules) {
            for (x in 0 until modules) {
                if (!matrix.get(x, y)) continue
                if (isInFinderPattern(x, y, modules)) continue
                if (appIcon != null &&
                    abs((x + 0.5f) - centerIdx) < clearHalf &&
                    abs((y + 0.5f) - centerIdx) < clearHalf
                ) {
                    continue
                }

                val cx = origin + (x + 0.5f) * moduleSize
                val cy = origin + (y + 0.5f) * moduleSize
                val left = origin + x * moduleSize
                val top = origin + y * moduleSize
                val right = left + moduleSize
                val bottom = top + moduleSize

                when (options.style) {
                    QrModuleStyle.CLASSIC -> {
                        val gap = moduleSize * 0.04f
                        rect.set(left + gap, top + gap, right - gap, bottom - gap)
                        canvas.drawRect(rect, inkPaint)
                    }
                    QrModuleStyle.DOT -> {
                        canvas.drawCircle(cx, cy, moduleSize * 0.44f, inkPaint)
                    }
                    QrModuleStyle.LEAF -> {
                        val gap = moduleSize * 0.05f
                        val l = left + gap
                        val t = top + gap
                        val r = right - gap
                        val b = bottom - gap
                        val rr = moduleSize * 0.44f
                        leafPath.reset()
                        leafPath.addRoundRect(
                            RectF(l, t, r, b),
                            floatArrayOf(rr, rr, 0f, 0f, rr, rr, 0f, 0f),
                            Path.Direction.CW
                        )
                        canvas.drawPath(leafPath, inkPaint)
                    }
                    QrModuleStyle.RIBBON -> {
                        val gap = moduleSize * 0.09f
                        val connectLeft = x > 0 && matrix.get(x - 1, y) && !isExcluded(x - 1, y, modules, centerIdx, clearHalf, appIcon != null)
                        val connectRight = x + 1 < modules && matrix.get(x + 1, y) && !isExcluded(x + 1, y, modules, centerIdx, clearHalf, appIcon != null)
                        val connectUp = y > 0 && matrix.get(x, y - 1) && !isExcluded(x, y - 1, modules, centerIdx, clearHalf, appIcon != null)
                        val connectDown = y + 1 < modules && matrix.get(x, y + 1) && !isExcluded(x, y + 1, modules, centerIdx, clearHalf, appIcon != null)

                        val rad = moduleSize * 0.42f
                        rect.set(
                            if (connectLeft) left - 0.5f else left + gap,
                            top + gap,
                            if (connectRight) right + 0.5f else right - gap,
                            bottom - gap
                        )
                        canvas.drawRoundRect(
                            rect,
                            if (connectLeft || connectRight) rad * 0.45f else rad,
                            rad,
                            inkPaint
                        )
                        if (connectUp || connectDown) {
                            rect.set(
                                left + gap,
                                if (connectUp) top - 0.5f else top + gap,
                                right - gap,
                                if (connectDown) bottom + 0.5f else bottom - gap
                            )
                            canvas.drawRoundRect(
                                rect,
                                rad,
                                if (connectUp || connectDown) rad * 0.45f else rad,
                                inkPaint
                            )
                        }
                    }
                    QrModuleStyle.PRISM -> {
                        val half = moduleSize * 0.49f
                        diamondPath.reset()
                        diamondPath.moveTo(cx, cy - half)
                        diamondPath.lineTo(cx + half, cy)
                        diamondPath.lineTo(cx, cy + half)
                        diamondPath.lineTo(cx - half, cy)
                        diamondPath.close()
                        canvas.drawPath(diamondPath, inkPaint)
                    }
                }
            }
        }

        // Draw 3 cohesive finder eyes matching the chosen module style (and inheriting the gradient shader!)
        drawFinderEye(canvas, origin, origin, moduleSize, inkPaint, options.style)
        drawFinderEye(canvas, origin + (modules - 7) * moduleSize, origin, moduleSize, inkPaint, options.style)
        drawFinderEye(canvas, origin, origin + (modules - 7) * moduleSize, moduleSize, inkPaint, options.style)

        // Stamp real app launcher icon straight in the center with NO border, NO stroke, NO halo box
        if (appIcon != null) {
            val iconPx = iconSpanModules * moduleSize
            val cx = safeSize / 2f
            val cy = safeSize / 2f
            val iconRect = RectF(
                cx - iconPx / 2f,
                cy - iconPx / 2f,
                cx + iconPx / 2f,
                cy + iconPx / 2f
            )
            val clipCorner = iconPx * 0.24f
            val clipPath = Path().apply {
                addRoundRect(iconRect, clipCorner, clipCorner, Path.Direction.CW)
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
                // Keep clean QR if icon bitmap fails
            }
        }

        return bitmap
    }

    private fun buildGradientShader(
        size: Float,
        mode: QrColorMode,
        primary: Int,
        secondary: Int,
        rotationDeg: Float,
        linePosition: Float,
        circleRadius: Float
    ): Shader? {
        return when (mode) {
            QrColorMode.SOLID -> null
            QrColorMode.LINEAR -> {
                val rad = Math.toRadians(rotationDeg.toDouble())
                val dx = cos(rad).toFloat()
                val dy = sin(rad).toFloat()
                val half = size * 0.58f
                val cx = size / 2f
                val cy = size / 2f
                val mid = linePosition.coerceIn(0.08f, 0.92f)
                LinearGradient(
                    cx - dx * half,
                    cy - dy * half,
                    cx + dx * half,
                    cy + dy * half,
                    intArrayOf(primary, primary, secondary, secondary),
                    floatArrayOf(0f, (mid - 0.16f).coerceAtLeast(0.02f), (mid + 0.16f).coerceAtMost(0.98f), 1f),
                    Shader.TileMode.CLAMP
                )
            }
            QrColorMode.RADIAL -> {
                val r = (size * 0.5f * circleRadius.coerceIn(0.25f, 1.4f)).coerceAtLeast(32f)
                RadialGradient(
                    size / 2f,
                    size / 2f,
                    r,
                    intArrayOf(primary, secondary),
                    floatArrayOf(0.18f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
        }
    }

    private fun isExcluded(
        x: Int,
        y: Int,
        modules: Int,
        centerIdx: Float,
        clearHalf: Float,
        hasIcon: Boolean
    ): Boolean {
        if (isInFinderPattern(x, y, modules)) return true
        if (hasIcon && abs((x + 0.5f) - centerIdx) < clearHalf && abs((y + 0.5f) - centerIdx) < clearHalf) {
            return true
        }
        return false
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
        inkPaint: Paint,
        style: QrModuleStyle
    ) {
        val outerSize = 7f * moduleSize
        val outerRect = RectF(left, top, left + outerSize, top + outerSize)
        val cutRect = RectF(
            left + moduleSize,
            top + moduleSize,
            left + outerSize - moduleSize,
            top + outerSize - moduleSize
        )
        val dotRect = RectF(
            left + 2f * moduleSize,
            top + 2f * moduleSize,
            left + outerSize - 2f * moduleSize,
            top + outerSize - 2f * moduleSize
        )
        val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = Color.WHITE
            this.style = Paint.Style.FILL
        }

        when (style) {
            QrModuleStyle.CLASSIC -> {
                canvas.drawRect(outerRect, inkPaint)
                canvas.drawRect(cutRect, whitePaint)
                canvas.drawRect(dotRect, inkPaint)
            }
            QrModuleStyle.DOT -> {
                val c = outerSize / 2f
                canvas.drawCircle(left + c, top + c, c, inkPaint)
                canvas.drawCircle(left + c, top + c, c - moduleSize, whitePaint)
                canvas.drawCircle(left + c, top + c, 1.5f * moduleSize, inkPaint)
            }
            QrModuleStyle.LEAF -> {
                val rO = moduleSize * 2.2f
                val rC = moduleSize * 1.6f
                val rD = moduleSize * 1.15f
                canvas.drawPath(Path().apply { addRoundRect(outerRect, floatArrayOf(rO, rO, 0f, 0f, rO, rO, 0f, 0f), Path.Direction.CW) }, inkPaint)
                canvas.drawPath(Path().apply { addRoundRect(cutRect, floatArrayOf(rC, rC, 0f, 0f, rC, rC, 0f, 0f), Path.Direction.CW) }, whitePaint)
                canvas.drawPath(Path().apply { addRoundRect(dotRect, floatArrayOf(rD, rD, 0f, 0f, rD, rD, 0f, 0f), Path.Direction.CW) }, inkPaint)
            }
            QrModuleStyle.RIBBON -> {
                canvas.drawRoundRect(outerRect, moduleSize * 2.1f, moduleSize * 2.1f, inkPaint)
                canvas.drawRoundRect(cutRect, moduleSize * 1.45f, moduleSize * 1.45f, whitePaint)
                canvas.drawRoundRect(dotRect, moduleSize * 1.0f, moduleSize * 1.0f, inkPaint)
            }
            QrModuleStyle.PRISM -> {
                val c = outerSize / 2f
                val cx = left + c
                val cy = top + c
                fun diamond(half: Float, paint: Paint) {
                    val path = Path().apply {
                        val cut = half * 0.28f
                        moveTo(cx - half + cut, cy - half)
                        lineTo(cx + half - cut, cy - half)
                        lineTo(cx + half, cy - half + cut)
                        lineTo(cx + half, cy + half - cut)
                        lineTo(cx + half - cut, cy + half)
                        lineTo(cx - half + cut, cy + half)
                        lineTo(cx - half, cy + half - cut)
                        lineTo(cx - half, cy - half + cut)
                        close()
                    }
                    canvas.drawPath(path, paint)
                }
                diamond(3.5f * moduleSize, inkPaint)
                diamond(2.5f * moduleSize, whitePaint)
                diamond(1.5f * moduleSize, inkPaint)
            }
        }
    }

    /**
     * Keeps colors vibrant while ensuring dark enough contrast against pure white for instant UPI scanning.
     */
    private fun ensureReadableAccent(color: Int): Int {
        val hsv = FloatArray(3)
        Color.colorToHSV(color, hsv)
        if (hsv[2] > 0.68f) {
            hsv[2] = 0.66f
        }
        return Color.HSVToColor(hsv)
    }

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
