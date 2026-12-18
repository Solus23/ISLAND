package com.example.dynamicisland.utils

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor

object ColorExtractor {

    /**
     * Lightweight, dependency-free vibrant accent extraction from a Bitmap.
     * Samples a coarse grid of pixels, skips near-black/near-white/gray pixels,
     * and returns an ARGB color int boosted slightly for readable Liquid Glass glow.
     */
    fun extractVibrantAccentArgb(bitmap: Bitmap?): Int? {
        if (bitmap == null || bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) {
            return null
        }

        val stepX = (bitmap.width / 16).coerceAtLeast(1)
        val stepY = (bitmap.height / 16).coerceAtLeast(1)
        val hsv = FloatArray(3)

        var bestScore = -1f
        var bestR = 0L
        var bestG = 0L
        var bestB = 0L
        var vibrantCount = 0

        // Bucket hue into 12 sectors (30 deg each) to pick the most dominant vibrant cluster
        val bucketCount = IntArray(12)
        val bucketScore = FloatArray(12)
        val bucketR = LongArray(12)
        val bucketG = LongArray(12)
        val bucketB = LongArray(12)

        var y = 0
        while (y < bitmap.height) {
            var x = 0
            while (x < bitmap.width) {
                val pixel = runCatching { bitmap.getPixel(x, y) }.getOrDefault(0)
                if (AndroidColor.alpha(pixel) >= 180) {
                    AndroidColor.colorToHSV(pixel, hsv)
                    val sat = hsv[1]
                    val value = hsv[2]
                    if (sat >= 0.25f && value in 0.22f..0.96f) {
                        val sector = ((hsv[0] / 30f).toInt()).coerceIn(0, 11)
                        val weight = sat * 1.4f + (1f - kotlin.math.abs(value - 0.65f)) * 0.6f
                        bucketCount[sector]++
                        bucketScore[sector] += weight
                        bucketR[sector] += AndroidColor.red(pixel)
                        bucketG[sector] += AndroidColor.green(pixel)
                        bucketB[sector] += AndroidColor.blue(pixel)
                        vibrantCount++
                    }
                }
                x += stepX
            }
            y += stepY
        }

        if (vibrantCount == 0) return null

        var winningSector = 0
        for (i in 0 until 12) {
            if (bucketScore[i] > bestScore) {
                bestScore = bucketScore[i]
                winningSector = i
            }
        }

        val count = bucketCount[winningSector].coerceAtLeast(1)
        bestR = bucketR[winningSector] / count
        bestG = bucketG[winningSector] / count
        bestB = bucketB[winningSector] / count

        val avgColor = AndroidColor.rgb(bestR.toInt(), bestG.toInt(), bestB.toInt())
        AndroidColor.colorToHSV(avgColor, hsv)
        // Ensure glow color stays luminous on dark surfaces without clipping to neon white
        hsv[1] = hsv[1].coerceIn(0.45f, 0.88f)
        hsv[2] = hsv[2].coerceIn(0.68f, 0.96f)
        return AndroidColor.HSVToColor(hsv)
    }
}
