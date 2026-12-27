package com.example.ui.billboard

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.example.data.LedSlot

/**
 * Pure Android [Canvas] painter for authentic beveled 7-segment digits (with decimal dots)
 * and 16-segment starburst alphanumeric characters. Uses layered halo strokes plus
 * multi-stop linear/radial gradients so LED glow looks vivid across all API levels (24+).
 */
object LedSegmentPainter {

    // 7-segment bit flags
    private const val SEG7_A = 1 shl 0 // top
    private const val SEG7_B = 1 shl 1 // top-right
    private const val SEG7_C = 1 shl 2 // bottom-right
    private const val SEG7_D = 1 shl 3 // bottom
    private const val SEG7_E = 1 shl 4 // bottom-left
    private const val SEG7_F = 1 shl 5 // top-left
    private const val SEG7_G = 1 shl 6 // middle
    private const val SEG7_ALL = (1 shl 7) - 1

    private fun sevenSegMask(ch: Char?): Int = when (ch) {
        '0' -> SEG7_A or SEG7_B or SEG7_C or SEG7_D or SEG7_E or SEG7_F
        '1' -> SEG7_B or SEG7_C
        '2' -> SEG7_A or SEG7_B or SEG7_G or SEG7_E or SEG7_D
        '3' -> SEG7_A or SEG7_B or SEG7_G or SEG7_C or SEG7_D
        '4' -> SEG7_F or SEG7_G or SEG7_B or SEG7_C
        '5' -> SEG7_A or SEG7_F or SEG7_G or SEG7_C or SEG7_D
        '6' -> SEG7_A or SEG7_F or SEG7_E or SEG7_D or SEG7_C or SEG7_G
        '7' -> SEG7_A or SEG7_B or SEG7_C
        '8' -> SEG7_ALL
        '9' -> SEG7_A or SEG7_B or SEG7_C or SEG7_D or SEG7_F or SEG7_G
        '-' -> SEG7_G
        else -> 0
    }

    // 16-segment bit flags
    private const val S16_A1 = 1 shl 0  // top-left horiz
    private const val S16_A2 = 1 shl 1  // top-right horiz
    private const val S16_B = 1 shl 2   // top-right vert
    private const val S16_C = 1 shl 3   // bottom-right vert
    private const val S16_D1 = 1 shl 4  // bottom-left horiz
    private const val S16_D2 = 1 shl 5  // bottom-right horiz
    private const val S16_E = 1 shl 6   // bottom-left vert
    private const val S16_F = 1 shl 7   // top-left vert
    private const val S16_G1 = 1 shl 8  // mid-left horiz
    private const val S16_G2 = 1 shl 9  // mid-right horiz
    private const val S16_H = 1 shl 10  // top-left diag
    private const val S16_I = 1 shl 11  // top-center vert
    private const val S16_J = 1 shl 12  // top-right diag
    private const val S16_K = 1 shl 13  // bottom-left diag
    private const val S16_L = 1 shl 14  // bottom-center vert
    private const val S16_M = 1 shl 15  // bottom-right diag
    private const val S16_ALL = (1 shl 16) - 1

    private fun sixteenSegMask(rawCh: Char): Int = when (rawCh.uppercaseChar()) {
        'A' -> S16_A1 or S16_A2 or S16_F or S16_E or S16_B or S16_C or S16_G1 or S16_G2
        'B' -> S16_A1 or S16_A2 or S16_B or S16_C or S16_D1 or S16_D2 or S16_I or S16_L or S16_G2
        'C' -> S16_A1 or S16_A2 or S16_F or S16_E or S16_D1 or S16_D2
        'D' -> S16_A1 or S16_A2 or S16_B or S16_C or S16_D1 or S16_D2 or S16_I or S16_L
        'E' -> S16_A1 or S16_A2 or S16_F or S16_E or S16_G1 or S16_D1 or S16_D2
        'F' -> S16_A1 or S16_A2 or S16_F or S16_E or S16_G1
        'G' -> S16_A1 or S16_A2 or S16_F or S16_E or S16_D1 or S16_D2 or S16_C or S16_G2
        'H' -> S16_F or S16_E or S16_B or S16_C or S16_G1 or S16_G2
        'I' -> S16_A1 or S16_A2 or S16_I or S16_L or S16_D1 or S16_D2
        'J' -> S16_B or S16_C or S16_D1 or S16_D2 or S16_E
        'K' -> S16_F or S16_E or S16_G1 or S16_J or S16_M
        'L' -> S16_F or S16_E or S16_D1 or S16_D2
        'M' -> S16_F or S16_E or S16_B or S16_C or S16_H or S16_J
        'N' -> S16_F or S16_E or S16_B or S16_C or S16_H or S16_M
        'O' -> S16_A1 or S16_A2 or S16_B or S16_C or S16_D1 or S16_D2 or S16_E or S16_F
        'P' -> S16_A1 or S16_A2 or S16_F or S16_E or S16_B or S16_G1 or S16_G2
        'Q' -> S16_A1 or S16_A2 or S16_B or S16_C or S16_D1 or S16_D2 or S16_E or S16_F or S16_M
        'R' -> S16_A1 or S16_A2 or S16_F or S16_E or S16_B or S16_G1 or S16_G2 or S16_M
        'S' -> S16_A1 or S16_A2 or S16_F or S16_G1 or S16_G2 or S16_C or S16_D1 or S16_D2
        'T' -> S16_A1 or S16_A2 or S16_I or S16_L
        'U' -> S16_F or S16_E or S16_D1 or S16_D2 or S16_C or S16_B
        'V' -> S16_F or S16_E or S16_K or S16_J
        'W' -> S16_F or S16_E or S16_B or S16_C or S16_K or S16_M
        'X' -> S16_H or S16_J or S16_K or S16_M
        'Y' -> S16_H or S16_J or S16_L
        'Z' -> S16_A1 or S16_A2 or S16_J or S16_K or S16_D1 or S16_D2
        '-' -> S16_G1 or S16_G2
        '.' -> 0
        else -> 0
    }

    private const val COLOR_GHOST_FILL = 0xFF2B070A.toInt()
    private const val COLOR_LED_CORE_TOP = 0xFFFF7A6A.toInt()
    private const val COLOR_LED_CORE_MID = 0xFFFF1E1A.toInt()
    private const val COLOR_LED_CORE_BOT = 0xFFD00909.toInt()
    private const val COLOR_HALO_OUTER = 0x24FF1616
    private const val COLOR_HALO_INNER = 0x58FF2018

    private val ghostPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = COLOR_GHOST_FILL
        style = Paint.Style.FILL
    }

    private val activeCorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val haloPaintOuter = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = COLOR_HALO_OUTER
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val haloPaintInner = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = COLOR_HALO_INNER
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val strokeGhost16 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF290609.toInt()
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val strokeActive16 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val tempPath = Path()

    /**
     * Draws one beveled 7-segment digit inside [bounds], plus an optional decimal LED dot
     * positioned cleanly in the lower-right gap when [showGhostDot] or [slot.hasDecimalAfter].
     */
    fun drawSevenSegmentSlot(
        canvas: Canvas,
        bounds: RectF,
        slot: LedSlot,
        illuminationAlpha: Float,
        showDecimalDotPosition: Boolean,
        dotCenterX: Float,
        dotCenterY: Float,
        dotRadius: Float,
    ) {
        val w = bounds.width()
        val h = bounds.height()
        val thickness = (w * 0.21f).coerceAtLeast(2f)
        val halfT = thickness * 0.5f
        val gap = (w * 0.045f).coerceAtLeast(0.8f)
        val midY = h * 0.5f

        val activeMask = sevenSegMask(slot.digit)

        canvas.save()
        canvas.translate(bounds.left, bounds.top)
        // Subtle authentic LED slant matching physical billboards
        canvas.skew(-0.085f, 0f)
        canvas.translate(h * 0.042f, 0f)

        val coreShader = LinearGradient(
            0f, 0f, 0f, h,
            intArrayOf(COLOR_LED_CORE_TOP, COLOR_LED_CORE_MID, COLOR_LED_CORE_BOT),
            floatArrayOf(0f, 0.45f, 1f),
            Shader.TileMode.CLAMP,
        )
        activeCorePaint.shader = coreShader
        haloPaintOuter.strokeWidth = thickness * 1.45f
        haloPaintInner.strokeWidth = thickness * 0.85f

        // Build all 7 beveled polygon paths
        val segPaths = arrayOf(
            // A (top)
            horizontalSegmentPath(gap, halfT, w - gap, thickness, halfT),
            // B (top-right)
            verticalSegmentPath(w - halfT, gap, midY - gap, thickness, halfT),
            // C (bottom-right)
            verticalSegmentPath(w - halfT, midY + gap, h - gap, thickness, halfT),
            // D (bottom)
            horizontalSegmentPath(gap, h - halfT, w - gap, thickness, halfT),
            // E (bottom-left)
            verticalSegmentPath(halfT, midY + gap, h - gap, thickness, halfT),
            // F (top-left)
            verticalSegmentPath(halfT, gap, midY - gap, thickness, halfT),
            // G (middle)
            horizontalSegmentPath(gap, midY, w - gap, thickness, halfT),
        )

        // Pass 1: Ghost unlit segments
        for (i in 0 until 7) {
            if ((activeMask and (1 shl i)) == 0) {
                canvas.drawPath(segPaths[i], ghostPaint)
            }
        }

        // Pass 2: Soft glowing red outer & inner halos for active segments
        if (activeMask != 0 && illuminationAlpha > 0.01f) {
            // Draw ghost underneath so fade-in looks smooth
            for (i in 0 until 7) {
                if ((activeMask and (1 shl i)) != 0) {
                    canvas.drawPath(segPaths[i], ghostPaint)
                }
            }

            haloPaintOuter.alpha = (0x2E * illuminationAlpha).toInt().coerceIn(0, 255)
            haloPaintInner.alpha = (0x62 * illuminationAlpha).toInt().coerceIn(0, 255)
            for (i in 0 until 7) {
                if ((activeMask and (1 shl i)) != 0) {
                    canvas.drawPath(segPaths[i], haloPaintOuter)
                    canvas.drawPath(segPaths[i], haloPaintInner)
                }
            }

            // Pass 3: Crisp hot-core gradient LED fill
            activeCorePaint.alpha = (255 * illuminationAlpha).toInt().coerceIn(0, 255)
            for (i in 0 until 7) {
                if ((activeMask and (1 shl i)) != 0) {
                    canvas.drawPath(segPaths[i], activeCorePaint)
                }
            }
            activeCorePaint.alpha = 255
        }

        canvas.restore()

        // Decimal dot (drawn in screen coords to anchor cleanly between digit columns)
        if (showDecimalDotPosition) {
            drawDecimalDot(
                canvas = canvas,
                cx = dotCenterX,
                cy = dotCenterY,
                radius = dotRadius,
                isActive = slot.hasDecimalAfter && illuminationAlpha > 0.01f,
                illuminationAlpha = illuminationAlpha,
            )
        }
    }

    private fun drawDecimalDot(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radius: Float,
        isActive: Boolean,
        illuminationAlpha: Float,
    ) {
        ghostPaint.shader = null
        canvas.drawCircle(cx, cy, radius, ghostPaint)
        if (isActive) {
            val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    cx, cy, radius * 3.1f,
                    intArrayOf(
                        ((0xD0 * illuminationAlpha).toInt() shl 24) or 0xFF3326,
                        ((0x48 * illuminationAlpha).toInt() shl 24) or 0xFF1A1A,
                        0x00FF1A1A,
                    ),
                    floatArrayOf(0f, 0.42f, 1f),
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawCircle(cx, cy, radius * 3.1f, haloPaint)

            val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    cx - radius * 0.25f, cy - radius * 0.25f, radius * 1.1f,
                    intArrayOf(0xFFFFA599.toInt(), COLOR_LED_CORE_MID, COLOR_LED_CORE_BOT),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP,
                )
                alpha = (255 * illuminationAlpha).toInt().coerceIn(0, 255)
            }
            canvas.drawCircle(cx, cy, radius, corePaint)
        }
    }

    private fun horizontalSegmentPath(
        x1: Float,
        cy: Float,
        x2: Float,
        thickness: Float,
        halfT: Float,
    ): Path {
        val bevel = halfT * 0.92f
        return Path().apply {
            moveTo(x1, cy)
            lineTo(x1 + bevel, cy - halfT)
            lineTo(x2 - bevel, cy - halfT)
            lineTo(x2, cy)
            lineTo(x2 - bevel, cy + halfT)
            lineTo(x1 + bevel, cy + halfT)
            close()
        }
    }

    private fun verticalSegmentPath(
        cx: Float,
        y1: Float,
        y2: Float,
        thickness: Float,
        halfT: Float,
    ): Path {
        val bevel = halfT * 0.92f
        return Path().apply {
            moveTo(cx, y1)
            lineTo(cx + halfT, y1 + bevel)
            lineTo(cx + halfT, y2 - bevel)
            lineTo(cx, y2)
            lineTo(cx - halfT, y2 - bevel)
            lineTo(cx - halfT, y1 + bevel)
            close()
        }
    }

    /**
     * Draws one 16-segment starburst LED character inside [bounds].
     */
    fun drawSixteenSegmentChar(
        canvas: Canvas,
        bounds: RectF,
        ch: Char,
        illuminationAlpha: Float,
        skewFactor: Float = -0.095f,
    ) {
        val w = bounds.width()
        val h = bounds.height()
        val strokeW = (w * 0.14f).coerceAtLeast(1.6f)
        val pad = strokeW * 0.55f
        val left = pad
        val right = w - pad
        val top = pad
        val bottom = h - pad
        val midX = w * 0.5f
        val midY = h * 0.5f
        val g = strokeW * 0.34f // segment gap around joints

        val segments = arrayOf(
            floatArrayOf(left + g, top, midX - g, top),                  // A1
            floatArrayOf(midX + g, top, right - g, top),                 // A2
            floatArrayOf(right, top + g, right, midY - g),               // B
            floatArrayOf(right, midY + g, right, bottom - g),            // C
            floatArrayOf(left + g, bottom, midX - g, bottom),            // D1
            floatArrayOf(midX + g, bottom, right - g, bottom),           // D2
            floatArrayOf(left, midY + g, left, bottom - g),              // E
            floatArrayOf(left, top + g, left, midY - g),                 // F
            floatArrayOf(left + g, midY, midX - g, midY),                // G1
            floatArrayOf(midX + g, midY, right - g, midY),               // G2
            floatArrayOf(left + g * 1.4f, top + g * 1.7f, midX - g * 1.1f, midY - g * 1.5f),   // H
            floatArrayOf(midX, top + g, midX, midY - g),                 // I
            floatArrayOf(right - g * 1.4f, top + g * 1.7f, midX + g * 1.1f, midY - g * 1.5f),  // J
            floatArrayOf(left + g * 1.4f, bottom - g * 1.7f, midX - g * 1.1f, midY + g * 1.5f),// K
            floatArrayOf(midX, midY + g, midX, bottom - g),              // L
            floatArrayOf(right - g * 1.4f, bottom - g * 1.7f, midX + g * 1.1f, midY + g * 1.5f)// M
        )

        val mask = sixteenSegMask(ch)

        canvas.save()
        canvas.translate(bounds.left, bounds.top)
        canvas.skew(skewFactor, 0f)
        canvas.translate(h * (-skewFactor * 0.5f), 0f)

        strokeGhost16.strokeWidth = strokeW
        for (i in 0 until 16) {
            if ((mask and (1 shl i)) == 0) {
                val s = segments[i]
                canvas.drawLine(s[0], s[1], s[2], s[3], strokeGhost16)
            }
        }

        if (mask != 0 && illuminationAlpha > 0.01f) {
            for (i in 0 until 16) {
                if ((mask and (1 shl i)) != 0) {
                    val s = segments[i]
                    canvas.drawLine(s[0], s[1], s[2], s[3], strokeGhost16)
                }
            }

            haloPaintOuter.strokeWidth = strokeW * 2.4f
            haloPaintInner.strokeWidth = strokeW * 1.5f
            haloPaintOuter.alpha = (0x2A * illuminationAlpha).toInt().coerceIn(0, 255)
            haloPaintInner.alpha = (0x5A * illuminationAlpha).toInt().coerceIn(0, 255)

            for (i in 0 until 16) {
                if ((mask and (1 shl i)) != 0) {
                    val s = segments[i]
                    canvas.drawLine(s[0], s[1], s[2], s[3], haloPaintOuter)
                    canvas.drawLine(s[0], s[1], s[2], s[3], haloPaintInner)
                }
            }

            strokeActive16.strokeWidth = strokeW
            strokeActive16.shader = LinearGradient(
                0f, 0f, 0f, h,
                intArrayOf(COLOR_LED_CORE_TOP, COLOR_LED_CORE_MID, COLOR_LED_CORE_BOT),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP,
            )
            strokeActive16.alpha = (255 * illuminationAlpha).toInt().coerceIn(0, 255)
            for (i in 0 until 16) {
                if ((mask and (1 shl i)) != 0) {
                    val s = segments[i]
                    canvas.drawLine(s[0], s[1], s[2], s[3], strokeActive16)
                }
            }
            strokeActive16.alpha = 255
        }

        // Touch tempPath reference cleanly to avoid lint unused warning
        tempPath.reset()
        canvas.restore()
    }
}
