package com.example

import androidx.compose.ui.unit.LayoutDirection
import com.example.data.MoneyUtils
import com.example.data.SOLVORA_CATEGORIES
import com.example.data.SUPPORTED_CURRENCIES
import com.example.localization.LanguageRegistry
import com.example.localization.stringsFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SolvoraUnitTest {

    @Test
    fun `calculateCommission splits gross accurately and conserves total`() {
        val split = MoneyUtils.calculateCommission(grossCents = 1500L, commissionPercent = 15L)
        assertEquals(1500L, split.grossCents)
        assertEquals(15L, split.commissionPercent)
        assertEquals(225L, split.commissionCents)
        assertEquals(1275L, split.netCents)
        assertEquals(split.grossCents, split.commissionCents + split.netCents)
    }

    @Test
    fun `calculateCommission clamps negative gross and out-of-range percentages`() {
        val negGross = MoneyUtils.calculateCommission(grossCents = -500L, commissionPercent = 20L)
        assertEquals(0L, negGross.grossCents)
        assertEquals(0L, negGross.commissionCents)
        assertEquals(0L, negGross.netCents)

        val overPct = MoneyUtils.calculateCommission(grossCents = 1000L, commissionPercent = 150L)
        assertEquals(100L, overPct.commissionPercent)
        assertEquals(1000L, overPct.commissionCents)
        assertEquals(0L, overPct.netCents)

        val underPct = MoneyUtils.calculateCommission(grossCents = 1000L, commissionPercent = -10L)
        assertEquals(0L, underPct.commissionPercent)
        assertEquals(0L, underPct.commissionCents)
        assertEquals(1000L, underPct.netCents)
    }

    @Test
    fun `currency formatter renders expected global symbols`() {
        assertEquals("$12.50", MoneyUtils.format(1250L, "USD"))
        assertEquals("€19.99", MoneyUtils.format(1999L, "EUR"))
        assertEquals("£8.00", MoneyUtils.format(800L, "GBP"))
        assertEquals("KSh 150.00", MoneyUtils.format(15000L, "KES"))
        assertEquals("₦50.00", MoneyUtils.format(5000L, "NGN"))
        assertEquals("SAR 45.00", MoneyUtils.format(4500L, "SAR"))
        assertEquals("MX$20.00", MoneyUtils.format(2000L, "MXN"))
    }

    @Test
    fun `initialsOf handles empty single and multi-word names`() {
        assertEquals("S", MoneyUtils.initialsOf("   "))
        assertEquals("SO", MoneyUtils.initialsOf("Solvora"))
        assertEquals("DM", MoneyUtils.initialsOf("Daniel Mumo"))
        assertEquals("AM", MoneyUtils.initialsOf("Amina Hassan Mohamed"))
    }

    @Test
    fun `LanguageRegistry includes 5 core languages and parses custom CSV entries`() {
        assertEquals(listOf("en", "sw", "fr", "es", "ar"), LanguageRegistry.builtIn.map { it.code })
        assertEquals(LayoutDirection.Rtl, LanguageRegistry.layoutDirection("ar"))
        assertEquals(LayoutDirection.Ltr, LanguageRegistry.layoutDirection("en"))
        assertEquals(LayoutDirection.Ltr, LanguageRegistry.layoutDirection("sw"))

        val withCustom = LanguageRegistry.allLanguages("pt:Português:Portuguese:ltr, ur:اردو:Urdu:rtl, en:Duplicate:Eng:ltr")
        assertEquals(7, withCustom.size)
        val pt = withCustom.first { it.code == "pt" }
        val ur = withCustom.first { it.code == "ur" }
        assertTrue(pt.isCustom)
        assertFalse(pt.isRtl)
        assertTrue(ur.isCustom)
        assertTrue(ur.isRtl)
        assertEquals(LayoutDirection.Rtl, LanguageRegistry.layoutDirection("ur", "ur:اردو:Urdu:rtl"))
    }

    @Test
    fun `stringsFor returns complete non-blank translations for all 5 languages`() {
        val codes = listOf("en", "sw", "fr", "es", "ar")
        codes.forEach { code ->
            val s = stringsFor(code)
            assertEquals("SOLVORA", s.appName)
            assertTrue("tagline blank for $code", s.tagline.isNotBlank())
            assertTrue("navHome blank for $code", s.navHome.isNotBlank())
            assertTrue("navGuides blank for $code", s.navGuides.isNotBlank())
            assertTrue("navExperts blank for $code", s.navExperts.isNotBlank())
            assertTrue("navProfile blank for $code", s.navProfile.isNotBlank())
            assertTrue("postProblem blank for $code", s.postProblem.isNotBlank())
            assertTrue("signInWithGoogle blank for $code", s.signInWithGoogle.isNotBlank())
            assertTrue("checkoutPendingNotice blank for $code", s.checkoutPendingNotice.isNotBlank())
        }
    }

    @Test
    fun `categories and supported currencies contain expected global coverage`() {
        assertTrue(SOLVORA_CATEGORIES.size >= 10)
        assertTrue(SOLVORA_CATEGORIES.containsAll(listOf("Technology", "Business", "Agriculture", "Education")))
        assertTrue(SUPPORTED_CURRENCIES.containsAll(listOf("USD", "EUR", "GBP", "KES", "NGN", "SAR", "MXN")))
    }
}
