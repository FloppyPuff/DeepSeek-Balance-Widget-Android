package com.example.deepseekwidget.ui.render

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.createBitmap
import com.example.deepseekwidget.R
import kotlin.math.ceil
import kotlin.math.max

/**
 * Glance 艺术字体渲染引擎（Adaptive Bitmap Font Engine）
 *
 * 受限于 Android RemoteViews 无法直接从 assets/fonts 加载自定义字体，
 * 在内存中使用原生 Canvas + TextPaint 离屏光栅化，将余额文本渲染为高清晰度抗锯齿位图。
 *
 * 核心特性：
 * 1. 货币符号、超大整数与小数共享同一基线（Baseline Alignment）。
 * 2. 脱敏圆点（••••）与货币符号自动执行几何中心垂直对齐，避免视觉高低错位。
 * 3. 紧凑字间距（letterSpacing = -0.03f）彰显先锋几何感。
 * 4. 严格的多尺寸自适应降级循环（Auto-Downscale Loop）：依据 maxWidthPx 与 maxHeightPx 自动微调字号，绝不截断。
 * 5. 严格限制 Bitmap 尺寸（仅裁剪文本区域），彻底规避 Binder 1.5MB TransactionTooLargeException。
 */
/**
 * 桌面小组件字号缩放上限：系统 fontScale 超过该值时不再继续放大位图金额，
 * 避免 1.15× / 1.3× 大字体把 2×2 等窄尺寸撑破。
 *
 * 这是为保证小组件不崩版做的**有意取舍**，会削弱低视力用户在大字体下的缩放收益。
 */
internal const val MAX_WIDGET_FONT_SCALE = 1.1f

object BalanceTypographyRenderer {

    private const val MAX_BITMAP_WIDTH_PX = 960
    private const val MAX_BITMAP_HEIGHT_PX = 320

    @Volatile
    private var cachedMediumTypeface: Typeface? = null

    @Volatile
    private var cachedSemiBoldTypeface: Typeface? = null

    private data class PreviewBitmapCacheKey(
        val currencySymbol: String,
        val balanceStr: String,
        val primaryColor: Int,
        val secondaryColor: Int,
        val baseSizeSp: Float,
        val density: Float,
        val scaledDensity: Float,
    )

    @Volatile
    private var cachedPreviewEntry: Pair<PreviewBitmapCacheKey, Bitmap>? = null

    private fun createVariableTypeface(
        context: Context,
        weight: Int,
        fallbackResId: Int,
        fallbackStyle: Int,
    ): Typeface {
        return runCatching {
            Typeface.Builder(context.assets, "fonts/SpaceGrotesk-Bold.ttf")
                .setFontVariationSettings("'wght' $weight")
                .build()
        }.getOrNull() ?: runCatching {
            ResourcesCompat.getFont(context, fallbackResId)
        }.getOrNull() ?: Typeface.create(Typeface.SANS_SERIF, fallbackStyle)
    }

    private fun getMediumTypeface(context: Context): Typeface {
        return cachedMediumTypeface ?: synchronized(this) {
            cachedMediumTypeface ?: createVariableTypeface(
                context = context,
                weight = 500,
                fallbackResId = R.font.space_grotesk,
                fallbackStyle = Typeface.NORMAL,
            ).also { cachedMediumTypeface = it }
        }
    }

    private fun getSemiBoldTypeface(context: Context): Typeface {
        return cachedSemiBoldTypeface ?: synchronized(this) {
            cachedSemiBoldTypeface ?: createVariableTypeface(
                context = context,
                weight = 600,
                fallbackResId = R.font.space_grotesk_bold,
                fallbackStyle = Typeface.BOLD,
            ).also { cachedSemiBoldTypeface = it }
        }
    }

    /**
     * 将余额字符串渲染为高动态自适应遮罩 Bitmap
     * 整数主体采用纯白不透明 (255)，货币符号与小数采用约 67% 透明度 (170)
     * 配合 Glance 的 ColorFilter.tint(ColorProvider(R.color.primary_ink))，
     * 可在日间/暗夜模式下由系统 RemoteViews 自动完成对比度染色并实时无缝切换。
     */
    fun renderAdaptiveBalanceBitmap(
        context: Context,
        currencySymbol: String,
        balanceStr: String,
        baseSizeSp: Float = 44f,
        maxWidthPx: Int = Int.MAX_VALUE,
        maxHeightPx: Int = Int.MAX_VALUE,
    ): Bitmap {
        return renderBalanceBitmap(
            context = context,
            currencySymbol = currencySymbol,
            balanceStr = balanceStr,
            primaryColor = Color.argb(255, 255, 255, 255),
            secondaryColor = Color.argb(170, 255, 255, 255),
            baseSizeSp = baseSizeSp,
            maxWidthPx = maxWidthPx,
            maxHeightPx = maxHeightPx,
        )
    }

    fun renderBalanceBitmap(
        context: Context,
        currencySymbol: String,
        balanceStr: String,
        primaryColor: Int,
        secondaryColor: Int,
        baseSizeSp: Float = 44f,
        maxWidthPx: Int = Int.MAX_VALUE,
        maxHeightPx: Int = Int.MAX_VALUE,
    ): Bitmap {
        val cacheKey = if (maxWidthPx == Int.MAX_VALUE && maxHeightPx == Int.MAX_VALUE) {
            val metrics = context.resources.displayMetrics
            PreviewBitmapCacheKey(
                currencySymbol = currencySymbol,
                balanceStr = balanceStr,
                primaryColor = primaryColor,
                secondaryColor = secondaryColor,
                baseSizeSp = baseSizeSp,
                density = metrics.density,
                scaledDensity = metrics.scaledDensity,
            )
        } else {
            null
        }
        if (cacheKey != null) {
            val cached = cachedPreviewEntry
            if (cached != null && cached.first == cacheKey && !cached.second.isRecycled) {
                return cached.second
            }
        }
        val bitmap = renderBalanceBitmapInternal(
            context = context,
            currencySymbol = currencySymbol,
            balanceStr = balanceStr,
            primaryColor = primaryColor,
            secondaryColor = secondaryColor,
            baseSizeSp = baseSizeSp,
            maxWidthPx = maxWidthPx,
            maxHeightPx = maxHeightPx,
        )
        if (cacheKey != null) {
            cachedPreviewEntry = cacheKey to bitmap
        }
        return bitmap
    }

    private fun renderBalanceBitmapInternal(
        context: Context,
        currencySymbol: String,
        balanceStr: String,
        primaryColor: Int,
        secondaryColor: Int,
        baseSizeSp: Float,
        maxWidthPx: Int,
        maxHeightPx: Int,
    ): Bitmap {
        val isMasked = balanceStr.contains("•") || balanceStr.contains("*")
        val parts = balanceStr.split(".")
        val intPart = parts.getOrNull(0)?.ifEmpty { if (isMasked) balanceStr else "0" } ?: if (isMasked) balanceStr else "0"
        val decPart = if (parts.size > 1) {
            ".${parts[1]}"
        } else if (isMasked || balanceStr == "—" || balanceStr == "--" || balanceStr == "--.--") {
            ""
        } else {
            ".00"
        }

        val mediumTypeface = getMediumTypeface(context)
        val semiBoldTypeface = getSemiBoldTypeface(context)
        val density = context.resources.displayMetrics.density
        val scaledDensity = context.resources.displayMetrics.scaledDensity
            .coerceAtLeast(1.0f)
            .coerceAtMost(density * MAX_WIDGET_FONT_SCALE)

        val maxWidth = maxWidthPx.coerceIn(1, MAX_BITMAP_WIDTH_PX)
        val maxHeight = maxHeightPx.coerceIn(1, MAX_BITMAP_HEIGHT_PX)

        var currentSp = baseSizeSp.coerceAtLeast(11f)

        val symbolPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            typeface = mediumTypeface
            color = secondaryColor
            isDither = true
        }

        val intPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            typeface = semiBoldTypeface
            color = primaryColor
            letterSpacing = if (isMasked) 0.08f else -0.03f
            isDither = true
        }

        val decPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            typeface = mediumTypeface
            color = secondaryColor
            isDither = true
        }

        val horizontalPaddingPx = max(2f, 2f * density)
        val symbolGap = if (isMasked) max(3f, 5f * density) else max(2f, 2.0f * density)

        var totalWidth = 0
        var totalHeight = 0
        var baselineY = 0f
        var symbolWidth = 0f
        var intWidth = 0f
        var startX = horizontalPaddingPx

        val symbolBounds = Rect()
        val intBounds = Rect()
        val decBounds = Rect()
        val refBounds = Rect()
        var maskedDotRadius = 0f
        var maskedDotGap = 0f
        val isMaskedDotsMode = isMasked && decPart.isEmpty()

        while (true) {
            val basePx = currentSp * scaledDensity
            // 先按标准数字字号测量规范高度与数字视觉中线，确保隐藏/显示切换零位移
            intPaint.textSize = basePx
            val refMetrics = intPaint.fontMetrics
            intPaint.getTextBounds("8", 0, 1, refBounds)
            val canonicalTop = max(-refMetrics.ascent, -refBounds.top.toFloat())
            val canonicalBottom = max(0, refBounds.bottom)
            val canonicalBaselineY = 1.5f * density + canonicalTop
            val canonicalHeight = ceil(canonicalBaselineY + canonicalBottom + 1.5f * density).toInt().coerceAtLeast(1)

            symbolPaint.textSize = max(basePx * 0.42f, 10f * scaledDensity)
            decPaint.textSize = max(basePx * 0.50f, 11f * scaledDensity)
            if (isMaskedDotsMode) {
                intPaint.textSize = max(basePx * 0.86f, 15f * scaledDensity)
                maskedDotRadius = max(basePx * 0.095f, 2.8f * density)
                maskedDotGap = maskedDotRadius * 1.25f
            }

            symbolWidth = symbolPaint.measureText(currencySymbol)
            symbolPaint.getTextBounds(currencySymbol, 0, currencySymbol.length, symbolBounds)
            startX = 0.5f * density - symbolBounds.left.toFloat()

            intWidth = if (isMaskedDotsMode) {
                4f * (maskedDotRadius * 2f) + 3f * maskedDotGap
            } else {
                intPaint.measureText(intPart)
            }
            val decWidth = decPaint.measureText(decPart)

            val contentWidth = symbolWidth + symbolGap + intWidth + decWidth
            totalWidth = ceil(startX + contentWidth + horizontalPaddingPx).toInt().coerceAtLeast(1)

            if (isMaskedDotsMode) {
                baselineY = canonicalBaselineY
                totalHeight = max(
                    canonicalHeight,
                    ceil(max(symbolBounds.height().toFloat(), maskedDotRadius * 2f) + 4f * density).toInt(),
                )
            } else {
                intPaint.getTextBounds(intPart, 0, intPart.length, intBounds)
                if (decPart.isNotEmpty()) {
                    decPaint.getTextBounds(decPart, 0, decPart.length, decBounds)
                } else {
                    decBounds.setEmpty()
                }
                val maxBottom = maxOf(canonicalBottom, symbolBounds.bottom, intBounds.bottom, decBounds.bottom)
                val topHeight = max(canonicalTop, maxOf(-symbolBounds.top, -intBounds.top, -decBounds.top).toFloat())
                baselineY = 1.5f * density + topHeight
                totalHeight = ceil(baselineY + maxBottom + 1.5f * density).toInt().coerceAtLeast(canonicalHeight)
            }

            val overflows = totalWidth > maxWidth || totalHeight > maxHeight
            if (!overflows || currentSp <= 11f) {
                break
            }
            currentSp = (currentSp - 1f).coerceAtLeast(11f)
        }

        val bitmap = createBitmap(totalWidth, totalHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        var drawX = startX
        if (isMaskedDotsMode) {
            val visualCenterY = (baselineY + refBounds.exactCenterY())
                .coerceIn(maskedDotRadius + 1f, totalHeight - maskedDotRadius - 1f)
            val symbolY = visualCenterY - symbolBounds.exactCenterY()
            canvas.drawText(currencySymbol, drawX, symbolY, symbolPaint)
            drawX += symbolWidth + symbolGap
            var dotCenterX = drawX + maskedDotRadius
            val step = maskedDotRadius * 2f + maskedDotGap
            repeat(4) {
                canvas.drawCircle(dotCenterX, visualCenterY, maskedDotRadius, intPaint)
                dotCenterX += step
            }
        } else {
            canvas.drawText(currencySymbol, drawX, baselineY, symbolPaint)
            drawX += symbolWidth + symbolGap
            canvas.drawText(intPart, drawX, baselineY, intPaint)
            drawX += intWidth
            canvas.drawText(decPart, drawX, baselineY, decPaint)
        }

        return bitmap
    }

    /**
     * 将底部明细金额（赠送 / 充值）渲染为与主余额同源 SpaceGrotesk 字体的高清晰位图，
     * 解决 Glance RemoteViews Text 无法加载自定义 TTF 而回退到系统粗体的问题。
     */
    fun renderAdaptiveSmallAmountBitmap(
        context: Context,
        currencySymbol: String,
        amountStr: String,
        sizeSp: Float = 15f,
        maxWidthPx: Int = Int.MAX_VALUE,
    ): Bitmap {
        return renderSmallAmountBitmap(
            context = context,
            currencySymbol = currencySymbol,
            amountStr = amountStr,
            color = Color.argb(255, 255, 255, 255),
            symbolColor = Color.argb(165, 255, 255, 255),
            sizeSp = sizeSp,
            maxWidthPx = maxWidthPx,
        )
    }

    fun renderSmallAmountBitmap(
        context: Context,
        currencySymbol: String,
        amountStr: String,
        color: Int,
        symbolColor: Int = color,
        sizeSp: Float = 15f,
        maxWidthPx: Int = Int.MAX_VALUE,
    ): Bitmap {
        val isMasked = amountStr.contains("•") || amountStr.contains("*")
        val isPlaceholder = amountStr == "--" || amountStr == "—"
        val mediumTypeface = getMediumTypeface(context)
        val density = context.resources.displayMetrics.density
        val scaledDensity = context.resources.displayMetrics.scaledDensity
            .coerceAtLeast(1.0f)
            .coerceAtMost(density * MAX_WIDGET_FONT_SCALE)

        val maxWidth = maxWidthPx.coerceIn(1, MAX_BITMAP_WIDTH_PX)
        var currentSp = sizeSp.coerceAtLeast(10f)

        val symbolPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            typeface = mediumTypeface
            this.color = symbolColor
            isDither = true
        }

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            typeface = mediumTypeface
            this.color = color
            fontFeatureSettings = "tnum"
            letterSpacing = if (isMasked) 0.06f else -0.02f
            isDither = true
        }

        val horizontalPaddingPx = max(1f, ceil(1f * density))
        val symbolGap = if (isMasked) max(2f, 3f * density) else max(1f, 1.0f * density)
        val amountText = amountStr.trim()

        var totalWidth = 0
        var totalHeight = 0
        var baselineY = 0f
        var symbolWidth = 0f
        var startX = horizontalPaddingPx

        val symbolBounds = Rect()
        val refBounds = Rect()
        var smallDotRadius = 0f
        var smallDotGap = 0f

        while (true) {
            val basePx = currentSp * scaledDensity
            symbolPaint.textSize = basePx * 0.80f
            paint.textSize = basePx

            if (isPlaceholder) {
                startX = horizontalPaddingPx
                val placeholderWidth = paint.measureText(amountText)
                totalWidth = ceil(placeholderWidth + horizontalPaddingPx * 2f).toInt().coerceAtLeast(1)
            } else if (isMasked) {
                symbolWidth = symbolPaint.measureText(currencySymbol)
                symbolPaint.getTextBounds(currencySymbol, 0, currencySymbol.length, symbolBounds)
                startX = 0.5f * density - symbolBounds.left.toFloat()
                smallDotRadius = max(paint.textSize * 0.145f, 2.0f * density)
                smallDotGap = smallDotRadius * 1.25f
                val dotsWidth = 4f * (smallDotRadius * 2f) + 3f * smallDotGap
                totalWidth = ceil(startX + symbolWidth + symbolGap + dotsWidth + horizontalPaddingPx)
                    .toInt()
                    .coerceAtLeast(1)
            } else {
                symbolWidth = symbolPaint.measureText(currencySymbol)
                symbolPaint.getTextBounds(currencySymbol, 0, currencySymbol.length, symbolBounds)
                startX = 0.5f * density - symbolBounds.left.toFloat()
                val amountWidth = paint.measureText(amountText)
                totalWidth = ceil(startX + symbolWidth + symbolGap + amountWidth + horizontalPaddingPx)
                    .toInt()
                    .coerceAtLeast(1)
            }

            val fontMetrics = paint.fontMetrics
            val contentHeight = fontMetrics.descent - fontMetrics.ascent
            val canonicalHeight = ceil(contentHeight + 2f * density).toInt().coerceAtLeast(1)
            baselineY = 1f * density - fontMetrics.ascent

            if (isMasked && !isPlaceholder) {
                paint.getTextBounds("8", 0, 1, refBounds)
                totalHeight = max(
                    canonicalHeight,
                    ceil(max(symbolBounds.height().toFloat(), smallDotRadius * 2f) + 2f * density).toInt(),
                )
            } else {
                totalHeight = canonicalHeight
            }

            if (totalWidth <= maxWidth || currentSp <= 10f) {
                break
            }
            currentSp = (currentSp - 0.5f).coerceAtLeast(10f)
        }

        val bitmap = createBitmap(totalWidth, totalHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        var drawX = startX
        if (isPlaceholder) {
            canvas.drawText(amountText, drawX, baselineY, paint)
        } else if (isMasked) {
            val visualCenterY = (baselineY + refBounds.exactCenterY())
                .coerceIn(smallDotRadius + 1f, totalHeight - smallDotRadius - 1f)
            val symbolY = visualCenterY - symbolBounds.exactCenterY()
            canvas.drawText(currencySymbol, drawX, symbolY, symbolPaint)
            drawX += symbolWidth + symbolGap
            var dotCenterX = drawX + smallDotRadius
            val step = smallDotRadius * 2f + smallDotGap
            repeat(4) {
                canvas.drawCircle(dotCenterX, visualCenterY, smallDotRadius, paint)
                dotCenterX += step
            }
        } else {
            canvas.drawText(currencySymbol, drawX, baselineY, symbolPaint)
            drawX += symbolWidth + symbolGap
            canvas.drawText(amountText, drawX, baselineY, paint)
        }

        return bitmap
    }
}
