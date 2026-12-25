package com.example

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.ExpertProfile
import com.example.data.Guide
import com.example.data.PlatformConfig
import com.example.data.Problem
import com.example.data.SolvoraNotification
import com.example.data.UiState
import com.example.data.UserAccount
import com.example.localization.LanguageRegistry
import com.example.localization.LocalSolvoraStrings
import com.example.localization.stringsFor
import com.example.ui.components.LanguagePickerSheet
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.ExpertsScreen
import com.example.ui.screens.GuidesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.theme.SolvoraTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
class SolvoraRobolectricUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun sampleProblems() = listOf(
        Problem(
            id = "p1",
            authorId = "u1",
            authorName = "Amina K",
            title = "Solar irrigation pump sizing",
            description = "How many solar panels do I need for a 2-acre maize farm in Kenya?",
            category = "Agriculture",
            language = "sw",
            status = "OPEN",
            answersCount = 2L,
            upvotesCount = 5L
        ),
        Problem(
            id = "p2",
            authorId = "u2",
            authorName = "Carlos M",
            title = "Migrate REST API to GraphQL",
            description = "Looking for a practical step-by-step migration strategy for mobile apps.",
            category = "Technology",
            language = "en",
            status = "SOLVED",
            answersCount = 4L,
            upvotesCount = 12L
        )
    )

    private fun sampleGuides() = listOf(
        Guide(
            id = "g1",
            authorId = "u3",
            authorName = "Grace W",
            title = "Zero-Budget Export Starter Guide",
            summary = "Practical checklist to export agricultural goods internationally.",
            previewContent = "Start by checking destination import certificates and HS codes.",
            freeBodyContent = "Full free guide body content goes here with actionable steps.",
            category = "Business",
            language = "en",
            readTimeMinutes = 10L,
            priceCents = 0L,
            currency = "USD"
        ),
        Guide(
            id = "g2",
            authorId = "u4",
            authorName = "Hassan A",
            title = "Enterprise Cloud Security Playbook",
            summary = "Advanced checklist covering zero-trust rules and IAM policies.",
            previewContent = "Preview of the first three security hardening controls.",
            category = "Technology",
            language = "ar",
            readTimeMinutes = 25L,
            priceCents = 1900L,
            currency = "USD"
        )
    )

    @Test
    fun `app context uses SOLVORA label and package name`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("SOLVORA", context.getString(R.string.app_name))
        assertEquals("com.aistudio.solvora.k7m4xq", context.packageName)
    }

    @Test
    fun `home screen filters problems by status and opens problem card`() {
        var openedProblemId: String? = null
        composeRule.setContent {
            CompositionLocalProvider(LocalSolvoraStrings provides stringsFor("en")) {
                SolvoraTheme(darkTheme = true, isArabic = false) {
                    HomeScreen(
                        problemsState = UiState.Success(sampleProblems()),
                        guidesState = UiState.Success(sampleGuides()),
                        sponsoredState = UiState.Success(emptyList()),
                        searchQuery = "",
                        selectedCategory = "All",
                        filterMyLanguageOnly = false,
                        currentLanguageCode = "en",
                        onSearchChange = {},
                        onCategoryChange = {},
                        onToggleMyLanguage = {},
                        onOpenProblem = { openedProblemId = it.id },
                        onOpenGuide = {},
                        onOpenPostProblem = {},
                        onNavigateGuides = {},
                        onNavigateExperts = {},
                        onOpenSponsorSheet = {},
                        onUpvoteProblem = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("problem_card_p1").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("problem_card_p2").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("problem_status_tab_SOLVED").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("problem_card_p1").assertDoesNotExist()
        composeRule.onNodeWithTag("problem_card_p2").performScrollTo().assertIsDisplayed().performClick()
        assertEquals("p2", openedProblemId)
    }

    @Test
    fun `guides screen filters free vs premium and searches guides`() {
        composeRule.setContent {
            CompositionLocalProvider(LocalSolvoraStrings provides stringsFor("en")) {
                SolvoraTheme(darkTheme = true) {
                    GuidesScreen(
                        guidesState = UiState.Success(sampleGuides()),
                        entitlements = emptyList(),
                        config = PlatformConfig(guideCommissionPercent = 15L),
                        currentLanguageCode = "en",
                        selectedGuide = null,
                        lockedContent = null,
                        reviewsState = UiState.Success(emptyList()),
                        currentUserId = "viewer_1",
                        busy = false,
                        onSelectGuide = {},
                        onPublishGuide = { _, _, _, _, _, _, _, _, _, _ -> },
                        onPostReview = { _, _, _, _ -> },
                        onRequestGuideCheckout = { _, _ -> }
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("guide_card_g1").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("guide_card_g2").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("guides_tab_PREMIUM").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("guide_card_g1").assertDoesNotExist()
        composeRule.onNodeWithTag("guide_card_g2").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("guides_tab_ALL").performScrollTo().performClick()
        composeRule.onNodeWithTag("guides_search_input").performScrollTo().performTextInput("Export")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("guide_card_g1").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("guide_card_g2").assertDoesNotExist()
    }

    @Test
    fun `paid guide detail stays locked without verified entitlement`() {
        val paidGuide = sampleGuides().last()
        composeRule.setContent {
            CompositionLocalProvider(LocalSolvoraStrings provides stringsFor("en")) {
                SolvoraTheme(darkTheme = true) {
                    GuidesScreen(
                        guidesState = UiState.Success(sampleGuides()),
                        entitlements = emptyList(),
                        config = PlatformConfig(guideCommissionPercent = 15L),
                        currentLanguageCode = "en",
                        selectedGuide = paidGuide,
                        lockedContent = null,
                        reviewsState = UiState.Success(emptyList()),
                        currentUserId = "viewer_1",
                        busy = false,
                        onSelectGuide = {},
                        onPublishGuide = { _, _, _, _, _, _, _, _, _, _ -> },
                        onPostReview = { _, _, _, _ -> },
                        onRequestGuideCheckout = { _, _ -> }
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Premium Guide Locked").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("guide_request_checkout_btn").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `experts screen displays verified expert and booking cta`() {
        val expert = ExpertProfile(
            userId = "exp1",
            displayName = "Dr. Sofia N",
            headline = "AgriTech & Solar Engineer",
            bio = "12 years designing solar irrigation systems.",
            specialties = "Agriculture, Solar",
            languages = "en, sw",
            hourlyRateCents = 5000L,
            currency = "USD",
            verified = true,
            available = true
        )
        composeRule.setContent {
            CompositionLocalProvider(LocalSolvoraStrings provides stringsFor("en")) {
                SolvoraTheme(darkTheme = true) {
                    ExpertsScreen(
                        expertsState = UiState.Success(listOf(expert)),
                        myBookingsState = UiState.Success(emptyList()),
                        incomingRequestsState = UiState.Success(emptyList()),
                        config = PlatformConfig(consultationCommissionPercent = 20L),
                        currentUserId = "viewer_1",
                        busy = false,
                        onSaveExpertProfile = { _, _, _, _, _, _, _, _, _ -> },
                        onRequestConsultation = { _, _, _, _, _, _, _ -> },
                        onUpdateConsultationStatus = { _, _ -> }
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Dr. Sofia N").assertIsDisplayed()
        composeRule.onNodeWithTag("book_expert_exp1").assertIsDisplayed()
    }

    @Test
    fun `profile screen gates admin dashboard strictly on isAdmin flag`() {
        var toggledDark = true
        composeRule.setContent {
            CompositionLocalProvider(LocalSolvoraStrings provides stringsFor("en")) {
                SolvoraTheme(darkTheme = true) {
                    ProfileScreen(
                        accountState = UiState.Success(UserAccount(userId = "u1", displayName = "Test User", membershipTier = "FREE")),
                        userEmail = "user@example.com",
                        fallbackName = "Test User",
                        myPaymentIntents = emptyList(),
                        config = PlatformConfig(),
                        currentLanguageCode = "en",
                        darkThemeEnabled = true,
                        isAdmin = false,
                        busy = false,
                        onOpenLanguagePicker = {},
                        onToggleDarkTheme = { toggledDark = it },
                        onEditProfile = { _, _, _, _, _ -> },
                        onRequestProCheckout = {},
                        onOpenSponsorSheet = {},
                        onOpenAdmin = {},
                        onSignOut = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("open_admin_dashboard_row").assertDoesNotExist()
        composeRule.onNodeWithTag("theme_toggle_switch").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertFalse(toggledDark)
    }

    @Test
    fun `notifications screen marks all unread notifications read`() {
        var markedIds: List<String> = emptyList()
        val items = listOf(
            SolvoraNotification(id = "n1", title = "New solution", message = "Someone answered.", type = "ANSWER", read = false),
            SolvoraNotification(id = "n2", title = "Review posted", message = "5 stars received.", type = "REVIEW", read = true)
        )
        composeRule.setContent {
            CompositionLocalProvider(LocalSolvoraStrings provides stringsFor("en")) {
                SolvoraTheme(darkTheme = true) {
                    NotificationsScreen(
                        notificationsState = UiState.Success(items),
                        onBack = {},
                        onMarkRead = {},
                        onMarkAllRead = { markedIds = it }
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mark_all_read_btn").assertIsDisplayed().performClick()
        assertEquals(listOf("n1"), markedIds)
    }

    @Test
    fun `language picker lists Arabic RTL and selects custom language`() {
        var selectedCode = ""
        composeRule.setContent {
            CompositionLocalProvider(
                LocalLayoutDirection provides LanguageRegistry.layoutDirection("ar"),
                LocalSolvoraStrings provides stringsFor("ar")
            ) {
                SolvoraTheme(darkTheme = true, isArabic = true) {
                    LanguagePickerSheet(
                        currentCode = "en",
                        customLanguagesCsv = "pt:Português:Portuguese:ltr",
                        onSelect = { selectedCode = it.code },
                        onDismiss = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("language_option_ar").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("language_option_pt").performScrollTo().assertIsDisplayed().performClick()
        assertEquals("pt", selectedCode)
    }

    @Test
    fun `admin dashboard displays live counts and switches tabs`() {
        composeRule.setContent {
            CompositionLocalProvider(LocalSolvoraStrings provides stringsFor("en")) {
                SolvoraTheme(darkTheme = true) {
                    AdminDashboardScreen(
                        users = listOf(UserAccount(userId = "u1", displayName = "Alice", email = "a@example.com")),
                        experts = emptyList(),
                        problemsState = UiState.Success(sampleProblems()),
                        guidesState = UiState.Success(sampleGuides()),
                        payments = emptyList(),
                        sponsoredListings = emptyList(),
                        config = PlatformConfig(),
                        busy = false,
                        onBack = {},
                        onVerifyExpert = { _, _ -> },
                        onModerateProblem = { _, _, _ -> },
                        onModerateGuide = { _, _, _ -> },
                        onModerateListing = { _, _, _ -> },
                        onUpdatePaymentStatus = { _, _ -> },
                        onSaveConfig = { _, _, _, _, _, _ -> }
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("LIVE DB").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_tab_CONFIG").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Platform Monetization & Languages").assertIsDisplayed()
        assertTrue(true)
    }
}
