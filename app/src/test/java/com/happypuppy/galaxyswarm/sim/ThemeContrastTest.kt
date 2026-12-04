package com.happypuppy.galaxyswarm.sim

import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

class ThemeContrastTest {
    private data class Rgb(val r: Int, val g: Int, val b: Int)

    private fun parseHex(hex: String): Rgb {
        val clean = hex.removePrefix("#")
        return Rgb(
            clean.substring(0, 2).toInt(16),
            clean.substring(2, 4).toInt(16),
            clean.substring(4, 6).toInt(16),
        )
    }

    private fun relLuminance(c: Rgb): Double {
        fun channel(v: Int): Double {
            val s = v / 255.0
            return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(c.r) + 0.7152 * channel(c.g) + 0.0722 * channel(c.b)
    }

    private fun contrast(hexA: String, hexB: String): Double {
        val la = relLuminance(parseHex(hexA))
        val lb = relLuminance(parseHex(hexB))
        val hi = maxOf(la, lb)
        val lo = minOf(la, lb)
        return (hi + 0.05) / (lo + 0.05)
    }

    @Test
    fun primaryAndSecondaryTextMeetWcagAaAcrossAllDarkSurfaces() {
        val surfaces = listOf("#0B1020", "#11182C", "#18223D")
        for (bg in surfaces) {
            val primaryRatio = contrast("#F8FAFC", bg)
            val secondaryRatio = contrast("#94A3B8", bg)
            assertTrue("Primary text contrast $primaryRatio < 4.5 on $bg", primaryRatio >= 4.5)
            assertTrue("Secondary text contrast $secondaryRatio < 4.5 on $bg", secondaryRatio >= 4.5)
        }
    }

    @Test
    fun uiAccentsAndCtaButtonTextMeetWcagContrastThresholds() {
        val surfaces = listOf("#0B1020", "#11182C", "#18223D")
        val accents = listOf("#22D3EE", "#F59E0B", "#FB7185", "#34D399")
        for (bg in surfaces) {
            for (accent in accents) {
                val ratio = contrast(accent, bg)
                assertTrue("Accent $accent contrast $ratio < 3.0 on $bg", ratio >= 3.0)
            }
        }
        // Dark ink (#0B1020) on filled accent buttons (#22D3EE, #F59E0B, #34D399)
        for (buttonBg in listOf("#22D3EE", "#F59E0B", "#34D399")) {
            val ratio = contrast("#0B1020", buttonBg)
            assertTrue("Dark button text on $buttonBg contrast $ratio < 4.5", ratio >= 4.5)
        }
    }
}
