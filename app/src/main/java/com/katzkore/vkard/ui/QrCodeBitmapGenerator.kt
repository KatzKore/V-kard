package com.katzkore.vkard.ui

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.ColorUtils
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.google.zxing.qrcode.encoder.Encoder
import com.katzkore.vkard.domain.model.QrModuleStyle

/**
 * Generates crisp, customizable QR code [ImageBitmap] instances with optional
 * theme-matched gradients, rounded/dot modules, and a centered brand/avatar logo.
 */
object QrCodeBitmapGenerator {

    /**
     * Renders [content] into a square QR code bitmap of [sizePx] pixels.
     */
    fun generate(
        content: String,
        sizePx: Int = 512,
        moduleStyle: QrModuleStyle = QrModuleStyle.SQUARE,
        gradientEnabled: Boolean = false,
        gradientStartColor: Int = Color.parseColor("#0E132B"),
        gradientEndColor: Int = Color.parseColor("#1D4ED8"),
        lightColor: Int = Color.WHITE,
        centerLogo: Bitmap? = null
    ): ImageBitmap? {
        if (content.isBlank()) {
            return null
        }
        return runCatching {
            val correction = if (centerLogo != null) {
                ErrorCorrectionLevel.H
            } else {
                ErrorCorrectionLevel.M
            }
            val hints = mapOf(
                EncodeHintType.CHARACTER_SET to "UTF-8",
                EncodeHintType.ERROR_CORRECTION to correction,
                EncodeHintType.MARGIN to 1
            )
            val matrix = QRCodeWriter().encode(
                content,
                BarcodeFormat.QR_CODE,
                0,
                0,
                hints
            )

            // Determine quiet-zone offset and finder pattern size directly from ZXing encoder
            val qrCode = Encoder.encode(content, correction, hints)
            val qrDim = qrCode.matrix.width
            val quietZone = (matrix.width - qrDim) / 2

            val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.drawColor(lightColor)

            val safeStart = ensureDarkContrast(gradientStartColor)
            val safeEnd = ensureDarkContrast(gradientEndColor)

            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                if (gradientEnabled) {
                    shader = LinearGradient(
                        0f,
                        0f,
                        sizePx.toFloat(),
                        sizePx.toFloat(),
                        safeStart,
                        safeEnd,
                        Shader.TileMode.CLAMP
                    )
                } else {
                    color = safeStart
                }
            }

            val cellSize = sizePx.toFloat() / matrix.width.toFloat()
            val logoCutoutRect = if (centerLogo != null) {
                val badgeSize = sizePx * 0.21f
                val left = (sizePx - badgeSize) / 2f
                RectF(left, left, left + badgeSize, left + badgeSize)
            } else {
                null
            }

            // Draw data & finder modules
            for (y in 0 until matrix.height) {
                for (x in 0 until matrix.width) {
                    if (!matrix.get(x, y)) {
                        continue
                    }
                    val left = x * cellSize
                    val top = y * cellSize
                    val right = left + cellSize
                    val bottom = top + cellSize

                    if (logoCutoutRect != null &&
                        RectF.intersects(logoCutoutRect, RectF(left, top, right, bottom))
                    ) {
                        continue
                    }

                    val inFinder = isInFinderPattern(x - quietZone, y - quietZone, qrDim)
                    when {
                        inFinder || moduleStyle == QrModuleStyle.SQUARE -> {
                            canvas.drawRect(left, top, right, bottom, paint)
                        }
                        moduleStyle == QrModuleStyle.ROUNDED -> {
                            val inset = cellSize * 0.08f
                            val radius = cellSize * 0.30f
                            canvas.drawRoundRect(
                                left + inset,
                                top + inset,
                                right - inset,
                                bottom - inset,
                                radius,
                                radius,
                                paint
                            )
                        }
                        moduleStyle == QrModuleStyle.DOTS -> {
                            val cx = (left + right) / 2f
                            val cy = (top + bottom) / 2f
                            canvas.drawCircle(cx, cy, cellSize * 0.42f, paint)
                        }
                    }
                }
            }

            // Draw clean white badge and centered logo
            if (centerLogo != null && logoCutoutRect != null) {
                drawCenterLogoBadge(canvas, logoCutoutRect, centerLogo, safeEnd, lightColor)
            }

            bitmap.asImageBitmap()
        }.getOrNull()
    }

    private fun isInFinderPattern(qx: Int, qy: Int, qrDim: Int): Boolean {
        if (qx < 0 || qy < 0 || qx >= qrDim || qy >= qrDim) {
            return false
        }
        val inTopLeft = qx < 7 && qy < 7
        val inTopRight = qx >= qrDim - 7 && qy < 7
        val inBottomLeft = qx < 7 && qy >= qrDim - 7
        return inTopLeft || inTopRight || inBottomLeft
    }

    private fun drawCenterLogoBadge(
        canvas: Canvas,
        badgeRect: RectF,
        logo: Bitmap,
        borderColor: Int,
        backgroundColor: Int
    ) {
        val cornerRadius = badgeRect.width() * 0.24f

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = backgroundColor
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(badgeRect, cornerRadius, cornerRadius, bgPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ColorUtils.setAlphaComponent(borderColor, 70)
            style = Paint.Style.STROKE
            strokeWidth = badgeRect.width() * 0.03f
        }
        canvas.drawRoundRect(badgeRect, cornerRadius, cornerRadius, borderPaint)

        val pad = badgeRect.width() * 0.13f
        val logoRect = RectF(
            badgeRect.left + pad,
            badgeRect.top + pad,
            badgeRect.right - pad,
            badgeRect.bottom - pad
        )
        val logoSize = logoRect.width().toInt().coerceAtLeast(1)
        val scaledLogo = Bitmap.createScaledBitmap(logo, logoSize, logoSize, true)

        val logoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = BitmapShader(scaledLogo, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
                val matrix = android.graphics.Matrix()
                matrix.setTranslate(logoRect.left, logoRect.top)
                setLocalMatrix(matrix)
            }
        }
        val logoRadius = logoRect.width() * 0.22f
        canvas.drawRoundRect(logoRect, logoRadius, logoRadius, logoPaint)
    }

    /**
     * Ensures QR foreground colors remain dark enough against white for reliable camera scanning.
     */
    private fun ensureDarkContrast(color: Int): Int {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(color, hsl)
        if (hsl[2] > 0.42f) {
            hsl[2] = 0.36f
        }
        return ColorUtils.HSLToColor(hsl)
    }
}
