package com.example.ui.billboard

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.BillboardRenderModel
import com.example.data.BillboardStatus
import com.example.data.FormattedJackpot
import com.example.data.LedSlot

/**
 * Shared high-fidelity Android [Canvas] renderer for the dual Massachusetts Lottery LED billboard.
 * Renders the bundled transparent Powerball and Mega Millions logo images directly (zero shape drawing
 * for the logos) over glossy acrylic blue gradient panels.
 */
object BillboardRenderer {

    const val ASPECT_RATIO = 1.58f

    @Volatile
    private var cachedTypeface: Typeface? = null

    @Volatile
    private var cachedPowerballLogo: Bitmap? = null

    @Volatile
    private var cachedMegaMillionsLogo: Bitmap? = null

    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    fun getCondensedTypeface(context: Context): Typeface {
        return cachedTypeface ?: run {
            val loaded = try {
                ResourcesCompat.getFont(context, R.font.barlow_condensed)
            } catch (_: Exception) {
                null
            }
            val bold = Typeface.create(loaded ?: Typeface.DEFAULT, Typeface.BOLD)
            cachedTypeface = bold
            bold
        }
    }

    fun getPowerballLogo(context: Context): Bitmap? {
        return cachedPowerballLogo ?: run {
            val decoded = BitmapFactory.decodeResource(
                context.applicationContext.resources,
                R.drawable.img_powerball_logo,
            )
            cachedPowerballLogo = decoded
            decoded
        }
    }

    fun getMegaMillionsLogo(context: Context): Bitmap? {
        return cachedMegaMillionsLogo ?: run {
            val decoded = BitmapFactory.decodeResource(
                context.applicationContext.resources,
                R.drawable.img_mega_millions_logo,
            )
            cachedMegaMillionsLogo = decoded
            decoded
        }
    }

    /**
     * Renders a crisp memory-safe ARGB_8888 [Bitmap] for the 4x2 home screen widget.
     */
    fun renderWidgetBitmap(
        context: Context,
        model: BillboardRenderModel,
        targetWidthPx: Int = 1024,
    ): Bitmap {
        val safeWidth = targetWidthPx.coerceIn(520, 1280)
        val safeHeight = (safeWidth / ASPECT_RATIO).toInt().coerceAtLeast(320)
        val bitmap = Bitmap.createBitmap(safeWidth, safeHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawBillboard(
            canvas = canvas,
            width = safeWidth.toFloat(),
            height = safeHeight.toFloat(),
            model = model,
            typeface = getCondensedTypeface(context),
            powerballLogo = getPowerballLogo(context),
            megaMillionsLogo = getMegaMillionsLogo(context),
            illuminationAlpha = 1f,
            refreshPulse = 0f,
        )
        return bitmap
    }

    /**
     * Draws the entire dual LED billboard into [canvas] filling `[0..width, 0..height]`.
     */
    fun drawBillboard(
        canvas: Canvas,
        width: Float,
        height: Float,
        model: BillboardRenderModel,
        typeface: Typeface,
        powerballLogo: Bitmap?,
        megaMillionsLogo: Bitmap?,
        illuminationAlpha: Float = 1f,
        refreshPulse: Float = 0f,
    ) {
        val clipRect = RectF(0f, 0f, width, height)
        val cornerRadius = width * 0.018f
        val clipPath = Path().apply {
            addRoundRect(clipRect, cornerRadius, cornerRadius, Path.Direction.CW)
        }

        canvas.save()
        canvas.clipPath(clipPath)

        val headerHeight = height * 0.118f
        val panelTop = headerHeight
        val halfWidth = width * 0.5f
        val seamWidth = (width * 0.004f).coerceAtLeast(2f)

        // 1. Top Metallic Black Banner ("MASSLOTTERY.COM")
        drawHeaderBanner(
            canvas = canvas,
            width = width,
            headerHeight = headerHeight,
            typeface = typeface,
            status = model.status,
            refreshPulse = refreshPulse,
        )

        // 2. Left Panel: Powerball (bundled PNG logo image)
        val leftPanel = RectF(0f, panelTop, halfWidth - seamWidth * 0.5f, height)
        drawAcrylicBluePanel(canvas, leftPanel, isLeftPanel = true)
        drawLogoImage(
            canvas = canvas,
            logo = powerballLogo,
            targetBox = RectF(
                leftPanel.left + leftPanel.width() * 0.045f,
                leftPanel.top + leftPanel.height() * 0.115f,
                leftPanel.right - leftPanel.width() * 0.045f,
                leftPanel.top + leftPanel.height() * 0.420f,
            ),
        )
        drawLedDisplays(
            canvas = canvas,
            panel = leftPanel,
            jackpot = model.powerball,
            typeface = typeface,
            illuminationAlpha = illuminationAlpha,
        )
        drawPanelScrews(canvas, leftPanel)

        // 3. Right Panel: Mega Millions (bundled PNG logo image)
        val rightPanel = RectF(halfWidth + seamWidth * 0.5f, panelTop, width, height)
        drawAcrylicBluePanel(canvas, rightPanel, isLeftPanel = false)
        drawLogoImage(
            canvas = canvas,
            logo = megaMillionsLogo,
            targetBox = RectF(
                rightPanel.left + rightPanel.width() * 0.055f,
                rightPanel.top + rightPanel.height() * 0.055f,
                rightPanel.right - rightPanel.width() * 0.055f,
                rightPanel.top + rightPanel.height() * 0.448f,
            ),
        )
        drawLedDisplays(
            canvas = canvas,
            panel = rightPanel,
            jackpot = model.megaMillions,
            typeface = typeface,
            illuminationAlpha = illuminationAlpha,
        )
        drawPanelScrews(canvas, rightPanel)

        // 4. Center Vertical Metallic Seam
        val seamPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                halfWidth - seamWidth * 0.6f, 0f, halfWidth + seamWidth * 0.6f, 0f,
                intArrayOf(0xFF042246.toInt(), 0xFF7CBDF2.toInt(), 0xFF082E5C.toInt()),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(
            halfWidth - seamWidth * 0.6f,
            panelTop,
            halfWidth + seamWidth * 0.6f,
            height,
            seamPaint,
        )

        // 5. Outer Subtle Glossy Bezel Rim
        val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (width * 0.0045f).coerceAtLeast(1.8f)
            shader = LinearGradient(
                0f, 0f, width, height,
                intArrayOf(0x909AC7F2.toInt(), 0x402B4B6B, 0x705BA6E8.toInt()),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRoundRect(clipRect, cornerRadius, cornerRadius, rimPaint)

        canvas.restore()
    }

    private fun drawLogoImage(
        canvas: Canvas,
        logo: Bitmap?,
        targetBox: RectF,
    ) {
        if (logo == null || logo.isRecycled || logo.width <= 0 || logo.height <= 0) return

        val boxW = targetBox.width()
        val boxH = targetBox.height()
        val scale = minOf(boxW / logo.width.toFloat(), boxH / logo.height.toFloat())
        val drawW = logo.width * scale
        val drawH = logo.height * scale
        val left = targetBox.centerX() - drawW * 0.5f
        val top = targetBox.centerY() - drawH * 0.5f
        val destRect = RectF(left, top, left + drawW, top + drawH)

        canvas.drawBitmap(logo, null, destRect, bitmapPaint)
    }

    private fun drawHeaderBanner(
        canvas: Canvas,
        width: Float,
        headerHeight: Float,
        typeface: Typeface,
        status: BillboardStatus,
        refreshPulse: Float,
    ) {
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, headerHeight,
                intArrayOf(0xFF282D36.toInt(), 0xFF15181F.toInt(), 0xFF07080B.toInt()),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, width, headerHeight, bgPaint)

        val dividerH = (headerHeight * 0.045f).coerceAtLeast(1.5f)
        val divPaint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, width, 0f,
                intArrayOf(0xFF1E5D9B.toInt(), 0xFF6BBBF7.toInt(), 0xFF1E5D9B.toInt()),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, headerHeight - dividerH, width, headerHeight, divPaint)

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = headerHeight * 0.67f
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.07f
            shader = LinearGradient(
                0f, headerHeight * 0.14f, 0f, headerHeight * 0.88f,
                intArrayOf(0xFFF2F6FA.toInt(), 0xFFCFD8E3.toInt(), 0xFF8C97A6.toInt()),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        val fontMetrics = textPaint.fontMetrics
        val baselineY = (headerHeight - dividerH) * 0.5f - (fontMetrics.ascent + fontMetrics.descent) * 0.5f
        canvas.drawText("MASSLOTTERY.COM", width * 0.5f, baselineY, textPaint)

        // Small gradient DEMO pill tucked cleanly on the far left of the header when spoofing
        if (status == BillboardStatus.Demo) {
            val pillH = headerHeight * 0.44f
            val pillW = pillH * 2.55f
            val pillLeft = headerHeight * 0.24f
            val pillTop = (headerHeight - dividerH - pillH) * 0.5f
            val pillRect = RectF(pillLeft, pillTop, pillLeft + pillW, pillTop + pillH)
            val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    pillLeft, pillTop, pillLeft + pillW, pillTop + pillH,
                    intArrayOf(0xFFFFB02E.toInt(), 0xFFE65C00.toInt()),
                    null,
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawRoundRect(pillRect, pillH * 0.45f, pillH * 0.45f, pillPaint)

            val demoTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.typeface = typeface
                textSize = pillH * 0.72f
                textAlign = Paint.Align.CENTER
                letterSpacing = 0.08f
                color = 0xFF140B00.toInt()
            }
            val dfm = demoTextPaint.fontMetrics
            val demoBase = pillRect.centerY() - (dfm.ascent + dfm.descent) * 0.5f
            canvas.drawText("DEMO", pillRect.centerX(), demoBase, demoTextPaint)
        }

        // Discreet tiny status LED indicator dot in far-right corner of black banner
        val dotColor = when (status) {
            BillboardStatus.Live -> 0xFF42F58D.toInt()
            BillboardStatus.Demo -> 0xFFFFB02E.toInt()
            BillboardStatus.Refreshing, BillboardStatus.Loading -> 0xFFFF4545.toInt()
            BillboardStatus.Stale -> 0xFFFFB02E.toInt()
            BillboardStatus.Offline -> 0xFFCC1A1A.toInt()
        }
        val pulseScale = if (status == BillboardStatus.Refreshing || status == BillboardStatus.Loading) {
            0.75f + 0.55f * refreshPulse
        } else {
            1f
        }
        val dotR = (headerHeight * 0.075f).coerceAtLeast(3f)
        val dotX = width - headerHeight * 0.42f
        val dotY = (headerHeight - dividerH) * 0.5f

        val dotGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                dotX, dotY, dotR * 2.8f * pulseScale,
                intArrayOf((dotColor and 0x00FFFFFF) or 0xAA000000.toInt(), (dotColor and 0x00FFFFFF)),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawCircle(dotX, dotY, dotR * 2.8f * pulseScale, dotGlow)

        val dotCore = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = dotColor
        }
        canvas.drawCircle(dotX, dotY, dotR, dotCore)
    }

    private fun drawAcrylicBluePanel(
        canvas: Canvas,
        panel: RectF,
        isLeftPanel: Boolean,
    ) {
        canvas.save()
        canvas.clipRect(panel)

        val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                panel.left, panel.top,
                panel.right, panel.bottom,
                if (isLeftPanel) {
                    intArrayOf(
                        0xFF1A8FE3.toInt(),
                        0xFF0E74C9.toInt(),
                        0xFF0857A8.toInt(),
                        0xFF054185.toInt(),
                    )
                } else {
                    intArrayOf(
                        0xFF2196EA.toInt(),
                        0xFF0F79CF.toInt(),
                        0xFF0A5BAE.toInt(),
                        0xFF06458C.toInt(),
                    )
                },
                floatArrayOf(0f, 0.34f, 0.72f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(panel, basePaint)

        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                panel.centerX(), panel.top + panel.height() * 0.28f,
                panel.width() * 0.85f,
                intArrayOf(0x4679CCF7, 0x181B8FE3, 0x0008509B),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(panel, glowPaint)

        val sheenPath = Path().apply {
            if (isLeftPanel) {
                moveTo(panel.left, panel.top + panel.height() * 0.30f)
                quadTo(
                    panel.centerX(), panel.top + panel.height() * 0.20f,
                    panel.right, panel.top + panel.height() * 0.42f,
                )
                lineTo(panel.right, panel.top + panel.height() * 0.58f)
                quadTo(
                    panel.centerX(), panel.top + panel.height() * 0.36f,
                    panel.left, panel.top + panel.height() * 0.46f,
                )
                close()
            } else {
                moveTo(panel.left, panel.top + panel.height() * 0.14f)
                quadTo(
                    panel.centerX() + panel.width() * 0.12f, panel.top + panel.height() * 0.05f,
                    panel.right, panel.top + panel.height() * 0.22f,
                )
                lineTo(panel.right, panel.top + panel.height() * 0.38f)
                quadTo(
                    panel.centerX(), panel.top + panel.height() * 0.22f,
                    panel.left, panel.top + panel.height() * 0.32f,
                )
                close()
            }
        }
        val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                panel.left, panel.top, panel.right, panel.bottom * 0.7f,
                intArrayOf(0x28FFFFFF, 0x12CBE8FF, 0x00FFFFFF),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawPath(sheenPath, sheenPaint)

        val edgeGlowWidth = panel.width() * 0.045f
        val leftEdgePaint = Paint().apply {
            shader = LinearGradient(
                panel.left, 0f, panel.left + edgeGlowWidth, 0f,
                intArrayOf(0x458ED0FF, 0x008ED0FF),
                null,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(panel.left, panel.top, panel.left + edgeGlowWidth, panel.bottom, leftEdgePaint)

        val rightEdgePaint = Paint().apply {
            shader = LinearGradient(
                panel.right, 0f, panel.right - edgeGlowWidth, 0f,
                intArrayOf(0x388ED0FF, 0x008ED0FF),
                null,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(panel.right - edgeGlowWidth, panel.top, panel.right, panel.bottom, rightEdgePaint)

        canvas.restore()
    }

    private fun drawLedDisplays(
        canvas: Canvas,
        panel: RectF,
        jackpot: FormattedJackpot,
        typeface: Typeface,
        illuminationAlpha: Float,
    ) {
        val pw = panel.width()
        val ph = panel.height()

        val mainWell = RectF(
            panel.left + pw * 0.065f,
            panel.top + ph * 0.468f,
            panel.right - pw * 0.055f,
            panel.top + ph * 0.798f,
        )
        drawLedBezelWell(canvas, mainWell)

        val padH = mainWell.height() * 0.075f
        val padW = mainWell.width() * 0.032f
        val dayColWidth = mainWell.width() * 0.13f
        val dayBoxH = (mainWell.height() - padH * 2f) / 3f
        val dayGapY = dayBoxH * 0.13f
        val dayLetters = jackpot.dayOfWeek.padEnd(3, '-').take(3)

        for (i in 0 until 3) {
            val charW = dayColWidth * 0.72f
            val charH = dayBoxH - dayGapY
            val charLeft = mainWell.left + padW + (dayColWidth - charW) * 0.5f
            val charTop = mainWell.top + padH + i * dayBoxH + dayGapY * 0.5f
            val charRect = RectF(charLeft, charTop, charLeft + charW, charTop + charH)
            LedSegmentPainter.drawSixteenSegmentChar(
                canvas = canvas,
                bounds = charRect,
                ch = dayLetters[i],
                illuminationAlpha = illuminationAlpha,
                skewFactor = -0.05f,
            )
        }

        val digitsAreaLeft = mainWell.left + padW + dayColWidth + mainWell.width() * 0.03f
        val digitsAreaRight = mainWell.right - padW * 1.1f
        val digitsAreaTop = mainWell.top + mainWell.height() * 0.09f
        val digitsAreaBottom = mainWell.bottom - mainWell.height() * 0.09f
        val digitsTotalW = digitsAreaRight - digitsAreaLeft
        val digitGap = digitsTotalW * 0.095f
        val digitW = (digitsTotalW - digitGap * 2f) / 3f
        val dotRadius = (digitW * 0.105f).coerceAtLeast(2.2f)

        val slots = jackpot.slots
        for (i in 0 until 3) {
            val slot = slots.getOrNull(i) ?: LedSlot(null)
            val dLeft = digitsAreaLeft + i * (digitW + digitGap)
            val dRect = RectF(dLeft, digitsAreaTop, dLeft + digitW, digitsAreaBottom)
            val dotX = dRect.right + digitGap * 0.42f
            val dotY = dRect.bottom - dotRadius * 0.72f
            LedSegmentPainter.drawSevenSegmentSlot(
                canvas = canvas,
                bounds = dRect,
                slot = slot,
                illuminationAlpha = illuminationAlpha,
                showDecimalDotPosition = i < 2,
                dotCenterX = dotX,
                dotCenterY = dotY,
                dotRadius = dotRadius,
            )
        }

        drawWellGlassSheen(canvas, mainWell)

        val unitWellTop = panel.top + ph * 0.835f
        val unitWellBottom = panel.top + ph * 0.955f
        val unitWellLeft = panel.left + pw * 0.21f
        val unitWellRight = panel.right - pw * 0.145f
        val unitWell = RectF(unitWellLeft, unitWellTop, unitWellRight, unitWellBottom)

        val estPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = unitWell.height() * 0.44f
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.09f
            shader = LinearGradient(
                0f, -unitWell.height(), 0f, unitWell.height(),
                intArrayOf(0xFFF0F5FA.toInt(), 0xFFB8CADB.toInt()),
                null,
                Shader.TileMode.CLAMP,
            )
        }
        val estX = unitWellLeft - pw * 0.036f
        val estY = unitWell.centerY()
        canvas.save()
        canvas.translate(estX, estY)
        canvas.rotate(-90f)
        val efm = estPaint.fontMetrics
        canvas.drawText("EST.", 0f, -(efm.ascent + efm.descent) * 0.5f, estPaint)
        canvas.restore()

        drawLedBezelWell(canvas, unitWell)

        val unitText = jackpot.unitText.padEnd(7, ' ').take(7)
        val uPadX = unitWell.width() * 0.035f
        val uPadY = unitWell.height() * 0.16f
        val uGap = unitWell.width() * 0.024f
        val uCharW = (unitWell.width() - uPadX * 2f - uGap * 6f) / 7f
        val uCharH = unitWell.height() - uPadY * 2f

        for (i in 0 until 7) {
            val cLeft = unitWell.left + uPadX + i * (uCharW + uGap)
            val cRect = RectF(cLeft, unitWell.top + uPadY, cLeft + uCharW, unitWell.top + uPadY + uCharH)
            LedSegmentPainter.drawSixteenSegmentChar(
                canvas = canvas,
                bounds = cRect,
                ch = unitText[i],
                illuminationAlpha = illuminationAlpha,
                skewFactor = -0.105f,
            )
        }

        drawWellGlassSheen(canvas, unitWell)
    }

    private fun drawLedBezelWell(canvas: Canvas, well: RectF) {
        val radius = well.height() * 0.045f

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                well.left, well.top, well.left, well.bottom,
                intArrayOf(0xFF200709.toInt(), 0xFF120305.toInt(), 0xFF0A0102.toInt()),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRoundRect(well, radius, radius, fillPaint)

        val centerBloom = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                well.centerX(), well.centerY(), well.width() * 0.58f,
                intArrayOf(0x28FF1616, 0x001A0000),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRoundRect(well, radius, radius, centerBloom)

        val bezelStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (well.height() * 0.025f).coerceAtLeast(1.4f)
            shader = LinearGradient(
                well.left, well.top, well.right, well.bottom,
                intArrayOf(0xAA02152E.toInt(), 0x99358FD6.toInt(), 0xAA031B38.toInt()),
                floatArrayOf(0f, 0.65f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRoundRect(well, radius, radius, bezelStroke)
    }

    private fun drawWellGlassSheen(canvas: Canvas, well: RectF) {
        val radius = well.height() * 0.045f
        val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                well.left, well.top, well.left + well.width() * 0.4f, well.bottom * 0.65f,
                intArrayOf(0x16FFFFFF, 0x06FFFFFF, 0x00FFFFFF),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRoundRect(well, radius, radius, sheenPaint)
    }

    private fun drawPanelScrews(canvas: Canvas, panel: RectF) {
        val inset = panel.width() * 0.032f
        val r = (panel.width() * 0.011f).coerceAtLeast(2.2f)
        val positions = listOf(
            panel.left + inset to panel.bottom - inset * 0.72f,
            panel.right - inset to panel.bottom - inset * 0.72f,
        )
        positions.forEach { (sx, sy) ->
            val screwPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    sx - r * 0.25f, sy - r * 0.25f, r * 1.15f,
                    intArrayOf(0xFF9FB8D4.toInt(), 0xFF1A2D42.toInt()),
                    null,
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawCircle(sx, sy, r, screwPaint)
        }
    }
}
