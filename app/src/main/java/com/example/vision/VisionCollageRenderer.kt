package com.example.vision

import android.app.WallpaperManager
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.VisionTemplate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min

enum class WallpaperTarget(val label: String) {
    HOME("Home Screen"),
    LOCK("Lock Screen"),
    BOTH("Home & Lock Screen")
}

object VisionCollageRenderer {
    const val BOARD_WIDTH = 1080
    const val BOARD_HEIGHT = 1920

    private data class TileSpec(
        val rect: RectF,
        val rotationDeg: Float = 0f,
        val cornerRadius: Float = 18f,
        val polaroidFrame: Boolean = false
    )

    suspend fun renderCollage(
        context: Context,
        photoUris: List<Uri>,
        title: String,
        template: VisionTemplate,
        affirmations: List<String>,
        shuffleSeed: Int = 0
    ): Bitmap = withContext(Dispatchers.Default) {
        val bitmap = Bitmap.createBitmap(BOARD_WIDTH, BOARD_HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val serifTypeface = ResourcesCompat.getFont(context, R.font.playfair_display) ?: Typeface.SERIF
        val sansTypeface = ResourcesCompat.getFont(context, R.font.plus_jakarta_sans) ?: Typeface.SANS_SERIF
        val monoTypeface = ResourcesCompat.getFont(context, R.font.jetbrains_mono) ?: Typeface.MONOSPACE

        // Decode & downsample user-selected photos safely to avoid OOM
        val bitmaps = photoUris.take(15).mapNotNull { uri ->
            decodeSampledBitmap(context, uri, 720, 720)
        }
        val ordered = if (bitmaps.isNotEmpty() && shuffleSeed != 0) {
            val shift = ((shuffleSeed % bitmaps.size) + bitmaps.size) % bitmaps.size
            bitmaps.drop(shift) + bitmaps.take(shift)
        } else {
            bitmaps
        }

        when (template) {
            VisionTemplate.COQUETTE_PASTEL -> drawCoquettePastel(
                canvas, ordered, title, affirmations, serifTypeface, sansTypeface, monoTypeface
            )
            VisionTemplate.EDITORIAL_SCRAPBOOK -> drawEditorialScrapbook(
                canvas, ordered, title, affirmations, serifTypeface, sansTypeface
            )
            VisionTemplate.MANIFEST_DARK -> drawManifestDark(
                canvas, ordered, title, affirmations, serifTypeface, sansTypeface
            )
        }

        bitmaps.forEach { if (!it.isRecycled) it.recycle() }
        bitmap
    }

    private fun drawCoquettePastel(
        canvas: Canvas,
        photos: List<Bitmap>,
        title: String,
        affirmations: List<String>,
        serif: Typeface,
        sans: Typeface,
        mono: Typeface
    ) {
        // Soft warm linen-blush paper background
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, BOARD_WIDTH.toFloat(), BOARD_HEIGHT.toFloat(),
                intArrayOf(Color.parseColor("#FCF5F6"), Color.parseColor("#F7ECEF"), Color.parseColor("#F2E6F2")),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, BOARD_WIDTH.toFloat(), BOARD_HEIGHT.toFloat(), bgPaint)

        // Subtle scrapbook grid dots
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(35, 190, 120, 150)
        }
        for (y in 40 until BOARD_HEIGHT step 64) {
            for (x in 40 until BOARD_WIDTH step 64) {
                canvas.drawCircle(x.toFloat(), y.toFloat(), 2.2f, dotPaint)
            }
        }

        val tiles = listOf(
            TileSpec(RectF(26f, 28f, 360f, 440f), -2.5f, 22f, polaroidFrame = true),
            TileSpec(RectF(392f, 20f, 708f, 365f), 1.8f, 26f, polaroidFrame = false),
            TileSpec(RectF(730f, 34f, 1054f, 470f), -1.4f, 22f, polaroidFrame = true),
            TileSpec(RectF(24f, 472f, 310f, 890f), 1.6f, 20f, polaroidFrame = false),
            TileSpec(RectF(328f, 392f, 720f, 815f), -0.8f, 28f, polaroidFrame = false),
            TileSpec(RectF(742f, 502f, 1056f, 940f), 2.1f, 20f, polaroidFrame = true),
            TileSpec(RectF(30f, 1060f, 430f, 1460f), -1.6f, 24f, polaroidFrame = true),
            TileSpec(RectF(452f, 1045f, 1052f, 1480f), 1.1f, 30f, polaroidFrame = false),
            TileSpec(RectF(28f, 1500f, 356f, 1882f), 2.2f, 22f, polaroidFrame = true),
            TileSpec(RectF(382f, 1508f, 728f, 1884f), -1.2f, 26f, polaroidFrame = false),
            TileSpec(RectF(750f, 1500f, 1054f, 1880f), 1.7f, 22f, polaroidFrame = true),
        )

        drawPhotosInTiles(canvas, photos, tiles, pastelFallback = true, frameColor = Color.WHITE)

        // Center varsity "2027" + title banner ribbon
        val ribbonRect = RectF(150f, 835f, 930f, 1020f)
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(42, 130, 50, 82)
        }
        canvas.drawRoundRect(RectF(ribbonRect.left + 8f, ribbonRect.top + 10f, ribbonRect.right + 8f, ribbonRect.bottom + 10f), 42f, 42f, shadowPaint)

        val bannerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFFFFF")
        }
        val bannerStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 5f
            color = Color.parseColor("#F48FB1")
        }
        canvas.drawRoundRect(ribbonRect, 42f, 42f, bannerPaint)
        canvas.drawRoundRect(ribbonRect, 42f, 42f, bannerStroke)

        val yearPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(serif, Typeface.BOLD)
            textSize = 112f
            color = Color.parseColor("#EC407A")
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("2027", BOARD_WIDTH / 2f, 946f, yearPaint)

        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(sans, Typeface.BOLD)
            textSize = 28f
            letterSpacing = 0.14f
            color = Color.parseColor("#3E2731")
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(title.uppercase().take(28), BOARD_WIDTH / 2f, 994f, subtitlePaint)

        // Aesthetic pill stickers around the collage
        val pills = affirmations.ifEmpty { VisionTemplate.COQUETTE_PASTEL.defaultAffirmations }
        val pillPositions = listOf(
            Triple(165f, 456f, -5f),
            Triple(935f, 480f, 6f),
            Triple(220f, 1040f, 3f),
            Triple(860f, 1492f, -4f),
            Triple(540f, 1495f, 2f)
        )
        pills.take(pillPositions.size).forEachIndexed { idx, label ->
            val (cx, cy, rot) = pillPositions[idx]
            val bgHex = if (idx % 2 == 0) "#1F1821" else "#FCE4EC"
            val fgHex = if (idx % 2 == 0) "#FFFFFF" else "#AD1457"
            drawStickerPill(
                canvas, label, cx, cy, rot,
                Color.parseColor(bgHex), Color.parseColor(fgHex),
                if (idx == 1) mono else sans
            )
        }
    }

    private fun drawEditorialScrapbook(
        canvas: Canvas,
        photos: List<Bitmap>,
        title: String,
        affirmations: List<String>,
        serif: Typeface,
        sans: Typeface
    ) {
        // Warm cream background with crisp tight Pinterest masonry gutters
        canvas.drawColor(Color.parseColor("#F4EFE8"))

        val g = 10f
        val tiles = listOf(
            TileSpec(RectF(g, g, 355f, 420f), 0f, 8f),
            TileSpec(RectF(365f, g, 715f, 310f), 0f, 8f),
            TileSpec(RectF(725f, g, 1070f, 470f), 0f, 8f),
            TileSpec(RectF(g, 430f, 355f, 860f), 0f, 8f),
            TileSpec(RectF(365f, 320f, 715f, 825f), 0f, 8f),
            TileSpec(RectF(725f, 480f, 1070f, 860f), 0f, 8f),
            TileSpec(RectF(g, 870f, 270f, 1320f), 0f, 8f),
            TileSpec(RectF(280f, 870f, 640f, 1280f), 0f, 8f),
            TileSpec(RectF(650f, 870f, 1070f, 1340f), 0f, 8f),
            TileSpec(RectF(g, 1330f, 370f, 1640f), 0f, 8f),
            TileSpec(RectF(380f, 1290f, 640f, 1640f), 0f, 8f),
            TileSpec(RectF(650f, 1350f, 1070f, 1640f), 0f, 8f),
            TileSpec(RectF(g, 1650f, 340f, 1910f), 0f, 8f),
            TileSpec(RectF(350f, 1650f, 720f, 1910f), 0f, 8f),
            TileSpec(RectF(730f, 1650f, 1070f, 1910f), 0f, 8f),
        )

        drawPhotosInTiles(canvas, photos, tiles, pastelFallback = false, frameColor = Color.TRANSPARENT)

        // Magazine cutout "VISION BOARD" centerpiece
        val letters = title.ifBlank { "VISION BOARD" }.uppercase().take(12)
        val cutoutColors = listOf(
            "#FDE68A" to "#18181B",
            "#FBCFE8" to "#831843",
            "#BFDBFE" to "#1E3A8A",
            "#BBF7D0" to "#14532D",
            "#FFFFFF" to "#111827",
            "#DDD6FE" to "#4C1D95"
        )

        val backdropRect = RectF(100f, 825f, 980f, 990f)
        val backdropPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(235, 250, 246, 241) }
        canvas.drawRoundRect(backdropRect, 20f, 20f, backdropPaint)

        val letterWidth = 68f
        val totalW = letters.length * letterWidth
        val startX = (BOARD_WIDTH - totalW) / 2f + 8f
        val letterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            textSize = 54f
        }
        letters.forEachIndexed { idx, ch ->
            if (ch == ' ') return@forEachIndexed
            val (bg, fg) = cutoutColors[idx % cutoutColors.size]
            val cx = startX + idx * letterWidth + letterWidth / 2f - 8f
            val cy = 908f + if (idx % 2 == 0) -6f else 6f
            val angle = if (idx % 2 == 0) -4f else 4f
            canvas.save()
            canvas.rotate(angle, cx, cy)
            val box = RectF(cx - 28f, cy - 38f, cx + 28f, cy + 34f)
            val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor(bg) }
            val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 3f
                color = Color.parseColor("#1A1715")
            }
            canvas.drawRect(box, boxPaint)
            canvas.drawRect(box, border)
            letterPaint.typeface = if (idx % 2 == 0) Typeface.create(serif, Typeface.BOLD) else Typeface.create(sans, Typeface.BOLD)
            letterPaint.color = Color.parseColor(fg)
            canvas.drawText(ch.toString(), cx, cy + 16f, letterPaint)
            canvas.restore()
        }

        // Bold editorial quote cards
        val quotes = affirmations.ifEmpty { VisionTemplate.EDITORIAL_SCRAPBOOK.defaultAffirmations }
        quotes.take(3).forEachIndexed { idx, quote ->
            when (idx) {
                0 -> drawQuoteStickerCard(canvas, quote, 200f, 360f, -3f, Color.parseColor("#FAF6F1"), Color.parseColor("#1A1715"), sans)
                1 -> drawQuoteStickerCard(canvas, quote, 830f, 1340f, 2.5f, Color.parseColor("#E9F59E"), Color.parseColor("#1A1715"), sans)
                2 -> drawQuoteStickerCard(canvas, quote, 540f, 1650f, -1.5f, Color.parseColor("#1A1715"), Color.parseColor("#FAF6F1"), serif)
            }
        }
    }

    private fun drawManifestDark(
        canvas: Canvas,
        photos: List<Bitmap>,
        title: String,
        affirmations: List<String>,
        serif: Typeface,
        sans: Typeface
    ) {
        // Obsidian espresso backdrop
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, BOARD_HEIGHT.toFloat(),
                intArrayOf(Color.parseColor("#141015"), Color.parseColor("#1E161E"), Color.parseColor("#0E0B10")),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, BOARD_WIDTH.toFloat(), BOARD_HEIGHT.toFloat(), bgPaint)

        val g = 14f
        val tiles = listOf(
            TileSpec(RectF(g, g, 532f, 430f), 0f, 24f),
            TileSpec(RectF(548f, g, 1066f, 430f), 0f, 24f),
            TileSpec(RectF(g, 446f, 355f, 920f), 0f, 22f),
            TileSpec(RectF(371f, 446f, 709f, 920f), 0f, 22f),
            TileSpec(RectF(725f, 446f, 1066f, 920f), 0f, 22f),
            TileSpec(RectF(g, 936f, 532f, 1420f), 0f, 24f),
            TileSpec(RectF(548f, 936f, 1066f, 1420f), 0f, 24f),
            TileSpec(RectF(g, 1436f, 355f, 1904f), 0f, 22f),
            TileSpec(RectF(371f, 1436f, 709f, 1904f), 0f, 22f),
            TileSpec(RectF(725f, 1436f, 1066f, 1904f), 0f, 22f),
        )

        drawPhotosInTiles(canvas, photos, tiles, pastelFallback = false, frameColor = Color.TRANSPARENT)

        // Moody gradient veil over center for crisp editorial typography contrast
        val veilPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 700f, 0f, 1180f,
                intArrayOf(Color.TRANSPARENT, Color.argb(185, 16, 12, 18), Color.TRANSPARENT),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 700f, BOARD_WIDTH.toFloat(), 1180f, veilPaint)

        // Glowing neon pill at top-center
        val neonLabel = affirmations.firstOrNull()?.uppercase() ?: "CONSISTENCY"
        drawStickerPill(
            canvas, neonLabel, BOARD_WIDTH / 2f, 675f, 0f,
            Color.argb(215, 25, 16, 24), Color.parseColor("#FF80AB"), sans, borderColor = Color.parseColor("#FF80AB")
        )

        // Editorial serif "2027" + title
        val yearPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(serif, Typeface.BOLD)
            textSize = 160f
            color = Color.parseColor("#FAF6F1")
            textAlign = Paint.Align.CENTER
            setShadowLayer(22f, 0f, 6f, Color.argb(160, 0, 0, 0))
        }
        canvas.drawText("2027", BOARD_WIDTH / 2f, 995f, yearPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(serif, Typeface.ITALIC)
            textSize = 40f
            color = Color.parseColor("#F5D0FE")
            textAlign = Paint.Align.CENTER
            setShadowLayer(12f, 0f, 4f, Color.argb(170, 0, 0, 0))
        }
        canvas.drawText(title.take(30), BOARD_WIDTH / 2f, 1060f, titlePaint)

        // Subtle italic manifestation affirmations on corners
        val affs = affirmations.drop(1).ifEmpty { VisionTemplate.MANIFEST_DARK.defaultAffirmations.drop(1) }
        val positions = listOf(270f to 225f, 810f to 225f, 270f to 1680f, 810f to 1680f)
        val affPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(serif, Typeface.ITALIC)
            textSize = 36f
            color = Color.parseColor("#FFF8F2")
            textAlign = Paint.Align.CENTER
            setShadowLayer(18f, 0f, 4f, Color.argb(230, 0, 0, 0))
        }
        affs.take(positions.size).forEachIndexed { idx, line ->
            val (cx, cy) = positions[idx]
            canvas.drawText(line.take(26), cx, cy, affPaint)
        }
    }

    private fun drawPhotosInTiles(
        canvas: Canvas,
        photos: List<Bitmap>,
        tiles: List<TileSpec>,
        pastelFallback: Boolean,
        frameColor: Int
    ) {
        val fallbackColors = if (pastelFallback) {
            listOf("#F8D7E3", "#E9DDFB", "#DCEFE6", "#FBE6D4", "#F2DCE8")
        } else {
            listOf("#2B242B", "#3A2D36", "#231E26", "#42322F", "#1F2429")
        }

        val placeholderPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(70, 255, 255, 255)
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(46, 0, 0, 0)
        }

        tiles.forEachIndexed { idx, spec ->
            canvas.save()
            val cx = spec.rect.centerX()
            val cy = spec.rect.centerY()
            if (spec.rotationDeg != 0f) canvas.rotate(spec.rotationDeg, cx, cy)

            if (spec.polaroidFrame) {
                val outer = RectF(
                    spec.rect.left - 12f,
                    spec.rect.top - 12f,
                    spec.rect.right + 12f,
                    spec.rect.bottom + 28f
                )
                canvas.drawRoundRect(RectF(outer.left + 6f, outer.top + 8f, outer.right + 6f, outer.bottom + 8f), 14f, 14f, shadowPaint)
                val fp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = frameColor }
                canvas.drawRoundRect(outer, 14f, 14f, fp)
            }

            val clipPath = Path().apply {
                addRoundRect(spec.rect, spec.cornerRadius, spec.cornerRadius, Path.Direction.CW)
            }
            canvas.clipPath(clipPath)

            if (photos.isNotEmpty()) {
                val photo = photos[idx % photos.size]
                drawCenterCrop(canvas, photo, spec.rect)
            } else {
                placeholderPaint.color = Color.parseColor(fallbackColors[idx % fallbackColors.size])
                canvas.drawRect(spec.rect, placeholderPaint)
            }

            canvas.restore()

            if (!spec.polaroidFrame && photos.isNotEmpty()) {
                canvas.save()
                if (spec.rotationDeg != 0f) canvas.rotate(spec.rotationDeg, cx, cy)
                canvas.drawRoundRect(spec.rect, spec.cornerRadius, spec.cornerRadius, strokePaint)
                canvas.restore()
            }
        }
    }

    private fun drawCenterCrop(canvas: Canvas, bitmap: Bitmap, target: RectF) {
        val bw = bitmap.width.toFloat()
        val bh = bitmap.height.toFloat()
        val tw = target.width()
        val th = target.height()
        val scale = max(tw / bw, th / bh)
        val dx = (tw - bw * scale) / 2f + target.left
        val dy = (th - bh * scale) / 2f + target.top
        val matrix = Matrix().apply {
            setScale(scale, scale)
            postTranslate(dx, dy)
        }
        canvas.drawBitmap(bitmap, matrix, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
    }

    private fun drawStickerPill(
        canvas: Canvas,
        text: String,
        cx: Float,
        cy: Float,
        rotation: Float,
        bgColor: Int,
        fgColor: Int,
        typeface: Typeface,
        borderColor: Int? = null
    ) {
        val label = text.take(22)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
            textSize = 30f
            color = fgColor
            textAlign = Paint.Align.CENTER
        }
        val bounds = Rect()
        paint.getTextBounds(label, 0, label.length, bounds)
        val padH = 34f
        val padV = 18f
        val rect = RectF(
            cx - bounds.width() / 2f - padH,
            cy - bounds.height() / 2f - padV,
            cx + bounds.width() / 2f + padH,
            cy + bounds.height() / 2f + padV
        )
        canvas.save()
        canvas.rotate(rotation, cx, cy)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgColor }
        canvas.drawRoundRect(rect, 999f, 999f, bg)
        if (borderColor != null) {
            val bp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 3.5f
                color = borderColor
            }
            canvas.drawRoundRect(rect, 999f, 999f, bp)
        }
        canvas.drawText(label, cx, cy + bounds.height() / 2f - 2f, paint)
        canvas.restore()
    }

    private fun drawQuoteStickerCard(
        canvas: Canvas,
        text: String,
        cx: Float,
        cy: Float,
        rotation: Float,
        bgColor: Int,
        fgColor: Int,
        typeface: Typeface
    ) {
        val label = text.take(26)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
            textSize = 30f
            color = fgColor
            textAlign = Paint.Align.CENTER
        }
        val tw = paint.measureText(label)
        val rect = RectF(cx - tw / 2f - 28f, cy - 32f, cx + tw / 2f + 28f, cy + 32f)
        canvas.save()
        canvas.rotate(rotation, cx, cy)
        val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(65, 0, 0, 0) }
        canvas.drawRoundRect(RectF(rect.left + 4f, rect.top + 6f, rect.right + 4f, rect.bottom + 6f), 14f, 14f, shadow)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgColor }
        canvas.drawRoundRect(rect, 14f, 14f, bg)
        canvas.drawText(label, cx, cy + 10f, paint)
        canvas.restore()
    }

    private fun decodeSampledBitmap(context: Context, uri: Uri, reqW: Int, reqH: Int): Bitmap? {
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            var inSampleSize = 1
            if (bounds.outHeight > reqH || bounds.outWidth > reqW) {
                val halfH = bounds.outHeight / 2
                val halfW = bounds.outWidth / 2
                while (halfH / inSampleSize >= reqH && halfW / inSampleSize >= reqW) {
                    inSampleSize *= 2
                }
            }
            val opts = BitmapFactory.Options().apply {
                this.inSampleSize = max(1, inSampleSize)
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            }
        }.getOrNull()
    }

    suspend fun saveBoardToAppStorage(context: Context, bitmap: Bitmap, fileName: String): String =
        withContext(Dispatchers.IO) {
            val dir = File(context.filesDir, "vision_boards").apply { mkdirs() }
            val safeName = fileName.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.ifBlank { "board" }
            val file = File(dir, "${safeName}_${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 92, out)
            }
            file.absolutePath
        }

    suspend fun saveBoardToGallery(context: Context, bitmap: Bitmap, title: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val clean = title.filter { it.isLetterOrDigit() || it == '_' }.ifBlank { "aura_2027" }
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, "Aura2027_${clean}_${System.currentTimeMillis()}.png")
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Aura2027")
                        put(MediaStore.Images.Media.IS_PENDING, 1)
                    }
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: error("Could not create gallery entry.")
                resolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
                } ?: error("Could not write image file.")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                }
            }
        }

    suspend fun setAsWallpaper(
        context: Context,
        bitmap: Bitmap,
        target: WallpaperTarget
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val wm = WallpaperManager.getInstance(context)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                val flag = when (target) {
                    WallpaperTarget.HOME -> WallpaperManager.FLAG_SYSTEM
                    WallpaperTarget.LOCK -> WallpaperManager.FLAG_LOCK
                    WallpaperTarget.BOTH -> WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
                }
                wm.setBitmap(bitmap, null, true, flag)
            } else {
                wm.setBitmap(bitmap)
            }
            Unit
        }
    }

    fun copyPhotoUriToInternal(context: Context, uri: Uri): Uri? {
        return runCatching {
            val dir = File(context.filesDir, "vision_photos").apply { mkdirs() }
            val dest = File(dir, "photo_${System.nanoTime()}.jpg")
            val bmp = decodeSampledBitmap(context, uri, 900, 900) ?: return null
            FileOutputStream(dest).use { out ->
                bmp.compress(Bitmap.CompressFormat.JPEG, 88, out)
            }
            bmp.recycle()
            Uri.fromFile(dest)
        }.getOrNull()
    }
}
