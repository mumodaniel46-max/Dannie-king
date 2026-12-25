package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.auth.signOutUser
import com.example.data.Guide
import com.example.data.Problem
import com.example.data.UiState
import com.example.localization.LanguageRegistry
import com.example.localization.LocalSolvoraStrings
import com.example.ui.components.LanguageBadgeChip
import com.example.ui.components.LanguagePickerSheet
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SolvoraDesign
import com.example.viewmodel.SolvoraViewModel
import kotlinx.coroutines.flow.collectLatest

private enum class MainTab(
    val key: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("home", Icons.Rounded.Home, Icons.Outlined.Home),
    GUIDES("guides", Icons.AutoMirrored.Rounded.MenuBook, Icons.AutoMirrored.Outlined.MenuBook),
    EXPERTS("experts", Icons.Rounded.Groups, Icons.Outlined.Groups),
    PROFILE("profile", Icons.Rounded.Person, Icons.Outlined.Person)
}

private sealed interface OverlayRoute {
    data object None : OverlayRoute
    data class ProblemDetail(val problem: Problem) : OverlayRoute
    data object Notifications : OverlayRoute
    data object Admin : OverlayRoute
}

@Composable
fun SolvoraAppShell(
    viewModel: SolvoraViewModel,
    userEmail: String,
    userDisplayName: String,
    currentLanguageCode: String,
    darkThemeEnabled: Boolean,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val strings = LocalSolvoraStrings.current
    val snackbarHostState = remember { SnackbarHostState() }

    val accountState by viewModel.account.collectAsStateWithLifecycle()
    val config by viewModel.platformConfig.collectAsStateWithLifecycle()
    val problemsState by viewModel.problems.collectAsStateWithLifecycle()
    val guidesState by viewModel.guides.collectAsStateWithLifecycle()
    val expertsState by viewModel.experts.collectAsStateWithLifecycle()
    val sponsoredState by viewModel.sponsoredListings.collectAsStateWithLifecycle()
    val entitlements by viewModel.entitlements.collectAsStateWithLifecycle()
    val myBookings by viewModel.myClientConsultations.collectAsStateWithLifecycle()
    val incomingRequests by viewModel.myExpertConsultations.collectAsStateWithLifecycle()
    val myPaymentIntents by viewModel.myPaymentIntents.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notifications.collectAsStateWithLifecycle()
    val answersState by viewModel.selectedAnswers.collectAsStateWithLifecycle()
    val reviewsState by viewModel.selectedReviews.collectAsStateWithLifecycle()
    val lockedContent by viewModel.lockedGuideContent.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val filterMyLang by viewModel.filterMyLanguageOnly.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()

    val adminUsers by viewModel.adminUsers.collectAsStateWithLifecycle()
    val adminExperts by viewModel.adminExperts.collectAsStateWithLifecycle()
    val adminPayments by viewModel.adminPayments.collectAsStateWithLifecycle()
    val adminSponsored by viewModel.adminSponsoredListings.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(MainTab.HOME) }
    var overlay by remember { mutableStateOf<OverlayRoute>(OverlayRoute.None) }
    var selectedGuide by remember { mutableStateOf<Guide?>(null) }
    var showLanguagePicker by remember { mutableStateOf(false) }
    var showPostProblem by remember { mutableStateOf(false) }
    var showSponsorSheet by remember { mutableStateOf(false) }

    val unreadCount = (notificationsState as? UiState.Success)?.data?.count { !it.read } ?: 0
    val activeLang = LanguageRegistry.resolve(currentLanguageCode, config.customLanguagesCsv)

    LaunchedEffect(Unit) {
        viewModel.initializeAccount(currentLanguageCode, darkThemeEnabled)
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collectLatest { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Keep open problem synced with live Firestore updates
    val liveOverlay = when (val ov = overlay) {
        is OverlayRoute.ProblemDetail -> {
            val fresh = (problemsState as? UiState.Success)?.data?.firstOrNull { it.id == ov.problem.id } ?: ov.problem
            OverlayRoute.ProblemDetail(fresh)
        }
        else -> ov
    }

    val liveSelectedGuide = selectedGuide?.let { g ->
        (guidesState as? UiState.Success)?.data?.firstOrNull { it.id == g.id } ?: g
    }

    // Return to Home tab on system back when on a secondary tab with no active detail screen
    BackHandler(enabled = liveOverlay is OverlayRoute.None && liveSelectedGuide == null && currentTab != MainTab.HOME) {
        currentTab = MainTab.HOME
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                if (liveOverlay is OverlayRoute.None && liveSelectedGuide == null) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Brush.linearGradient(listOf(ElectricBlue, CyanAccent))),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("S", style = MaterialTheme.typography.titleMedium, color = PureWhite, fontWeight = FontWeight.Bold)
                                }
                                Column {
                                    Text(strings.appName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        strings.tagline,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary,
                                        maxLines = 1
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                LanguageBadgeChip(
                                    badge = activeLang.badge,
                                    onClick = { showLanguagePicker = true }
                                )
                                IconButton(
                                    onClick = { overlay = OverlayRoute.Notifications },
                                    modifier = Modifier.testTag("notifications_bell_btn")
                                ) {
                                    BadgedBox(
                                        badge = {
                                            if (unreadCount > 0) {
                                                Badge { Text(if (unreadCount > 9) "9+" else "$unreadCount") }
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Rounded.Notifications, contentDescription = strings.notificationsTitle)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            floatingActionButton = {
                if (liveOverlay is OverlayRoute.None && liveSelectedGuide == null && currentTab == MainTab.HOME) {
                    FloatingActionButton(
                        onClick = { showPostProblem = true },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = PureWhite,
                        modifier = Modifier.testTag("fab_post_problem")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = strings.postProblem)
                    }
                }
            },
            bottomBar = {
                if (!useRail && liveOverlay is OverlayRoute.None && liveSelectedGuide == null) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            val label = when (tab) {
                                MainTab.HOME -> strings.navHome
                                MainTab.GUIDES -> strings.navGuides
                                MainTab.EXPERTS -> strings.navExperts
                                MainTab.PROFILE -> strings.navProfile
                            }
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    currentTab = tab
                                    selectedGuide = null
                                    viewModel.selectGuide(null)
                                },
                                icon = {
                                    Icon(
                                        if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label, maxLines = 1) },
                                modifier = Modifier.testTag("nav_tab_${tab.key}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail && liveOverlay is OverlayRoute.None && liveSelectedGuide == null) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            val label = when (tab) {
                                MainTab.HOME -> strings.navHome
                                MainTab.GUIDES -> strings.navGuides
                                MainTab.EXPERTS -> strings.navExperts
                                MainTab.PROFILE -> strings.navProfile
                            }
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    currentTab = tab
                                    selectedGuide = null
                                    viewModel.selectGuide(null)
                                },
                                icon = { Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, contentDescription = label) },
                                label = { Text(label, maxLines = 1) }
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(modifier = Modifier.fillMaxSize().widthIn(max = 920.dp)) {
                        when (liveOverlay) {
                            is OverlayRoute.ProblemDetail -> {
                                ProblemDetailScreen(
                                    problem = liveOverlay.problem,
                                    answersState = answersState,
                                    currentUserId = viewModel.currentUserId,
                                    busy = busy,
                                    onBack = {
                                        viewModel.selectProblem(null)
                                        overlay = OverlayRoute.None
                                    },
                                    onMarkSolved = { viewModel.markProblemSolved(liveOverlay.problem.id) },
                                    onUpvoteProblem = { viewModel.upvoteProblem(liveOverlay.problem.id) },
                                    onSubmitAnswer = { body, onDone -> viewModel.postAnswer(liveOverlay.problem, body, onDone) },
                                    onMarkHelpful = { ansId -> viewModel.markAnswerHelpful(liveOverlay.problem.id, ansId) },
                                    onAcceptAnswer = { ansId -> viewModel.acceptAnswer(liveOverlay.problem.id, ansId) }
                                )
                            }
                            OverlayRoute.Notifications -> {
                                NotificationsScreen(
                                    notificationsState = notificationsState,
                                    onBack = { overlay = OverlayRoute.None },
                                    onMarkRead = viewModel::markNotificationRead,
                                    onMarkAllRead = viewModel::markAllNotificationsRead
                                )
                            }
                            OverlayRoute.Admin -> {
                                AdminDashboardScreen(
                                    users = adminUsers,
                                    experts = adminExperts,
                                    problemsState = problemsState,
                                    guidesState = guidesState,
                                    payments = adminPayments,
                                    sponsoredListings = adminSponsored,
                                    config = config,
                                    busy = busy,
                                    onBack = { overlay = OverlayRoute.None },
                                    onVerifyExpert = viewModel::adminVerifyExpert,
                                    onModerateProblem = viewModel::adminModerateProblem,
                                    onModerateGuide = viewModel::adminModerateGuide,
                                    onModerateListing = viewModel::adminModerateListing,
                                    onUpdatePaymentStatus = viewModel::adminSetPaymentStatus,
                                    onSaveConfig = viewModel::adminSaveConfig
                                )
                            }
                            OverlayRoute.None -> when (currentTab) {
                                MainTab.HOME -> HomeScreen(
                                    problemsState = problemsState,
                                    guidesState = guidesState,
                                    sponsoredState = sponsoredState,
                                    searchQuery = searchQuery,
                                    selectedCategory = selectedCategory,
                                    filterMyLanguageOnly = filterMyLang,
                                    currentLanguageCode = currentLanguageCode,
                                    onSearchChange = viewModel::setSearchQuery,
                                    onCategoryChange = viewModel::setSelectedCategory,
                                    onToggleMyLanguage = viewModel::setFilterMyLanguageOnly,
                                    onOpenProblem = { p ->
                                        viewModel.selectProblem(p.id)
                                        overlay = OverlayRoute.ProblemDetail(p)
                                    },
                                    onOpenGuide = { g ->
                                        selectedGuide = g
                                        viewModel.selectGuide(g)
                                        currentTab = MainTab.GUIDES
                                    },
                                    onOpenPostProblem = { showPostProblem = true },
                                    onNavigateGuides = { currentTab = MainTab.GUIDES },
                                    onNavigateExperts = { currentTab = MainTab.EXPERTS },
                                    onOpenSponsorSheet = { showSponsorSheet = true },
                                    onUpvoteProblem = viewModel::upvoteProblem
                                )
                                MainTab.GUIDES -> GuidesScreen(
                                    guidesState = guidesState,
                                    entitlements = entitlements,
                                    config = config,
                                    currentLanguageCode = currentLanguageCode,
                                    selectedGuide = liveSelectedGuide,
                                    lockedContent = lockedContent,
                                    reviewsState = reviewsState,
                                    currentUserId = viewModel.currentUserId,
                                    busy = busy,
                                    onSelectGuide = { g ->
                                        selectedGuide = g
                                        viewModel.selectGuide(g)
                                    },
                                    onPublishGuide = { t, s, p, b, c, l, m, price, curr, done ->
                                        viewModel.publishGuide(t, s, p, b, c, l, m, price, curr, done)
                                    },
                                    onPostReview = { g, r, c, done -> viewModel.postReview(g, r, c, done) },
                                    onRequestGuideCheckout = { g, done ->
                                        viewModel.createPendingPaymentIntent(
                                            itemType = "GUIDE",
                                            itemId = g.id,
                                            itemTitle = g.title,
                                            grossAmountCents = g.priceCents,
                                            commissionRatePercent = config.guideCommissionPercent,
                                            creatorUid = g.authorId,
                                            currency = g.currency,
                                            providerHint = "GOOGLE_PLAY_BILLING",
                                            onDone = { done() }
                                        )
                                    }
                                )
                                MainTab.EXPERTS -> ExpertsScreen(
                                    expertsState = expertsState,
                                    myBookingsState = myBookings,
                                    incomingRequestsState = incomingRequests,
                                    config = config,
                                    currentUserId = viewModel.currentUserId,
                                    busy = busy,
                                    onSaveExpertProfile = viewModel::saveExpertProfile,
                                    onRequestConsultation = viewModel::requestConsultation,
                                    onUpdateConsultationStatus = viewModel::updateConsultationStatus
                                )
                                MainTab.PROFILE -> ProfileScreen(
                                    accountState = accountState,
                                    userEmail = userEmail,
                                    fallbackName = userDisplayName,
                                    myPaymentIntents = myPaymentIntents,
                                    config = config,
                                    currentLanguageCode = currentLanguageCode,
                                    darkThemeEnabled = darkThemeEnabled,
                                    isAdmin = isAdmin,
                                    busy = busy,
                                    onOpenLanguagePicker = { showLanguagePicker = true },
                                    onToggleDarkTheme = viewModel::setDarkTheme,
                                    onEditProfile = { n, b, c, s, done ->
                                        viewModel.updateProfile(n, b, c, s, currentLanguageCode, darkThemeEnabled, done)
                                    },
                                    onRequestProCheckout = { done ->
                                        viewModel.createPendingPaymentIntent(
                                            itemType = "MEMBERSHIP",
                                            itemId = "solvora_pro_monthly",
                                            itemTitle = "SOLVORA Pro Monthly Membership",
                                            grossAmountCents = config.proMonthlyPriceCents,
                                            commissionRatePercent = 100L,
                                            creatorUid = "platform",
                                            currency = "USD",
                                            providerHint = "GOOGLE_PLAY_BILLING",
                                            onDone = { done() }
                                        )
                                    },
                                    onOpenSponsorSheet = { showSponsorSheet = true },
                                    onOpenAdmin = { overlay = OverlayRoute.Admin },
                                    onSignOut = {
                                        signOutUser(credentialManager, scope, onSignedOut)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showLanguagePicker) {
        LanguagePickerSheet(
            currentCode = currentLanguageCode,
            customLanguagesCsv = config.customLanguagesCsv,
            onSelect = { viewModel.setLanguage(it.code) },
            onDismiss = { showLanguagePicker = false }
        )
    }

    if (showPostProblem) {
        PostProblemSheet(
            defaultLanguage = currentLanguageCode,
            customLanguagesCsv = config.customLanguagesCsv,
            busy = busy,
            onSubmit = { title, desc, cat, lang, urgency, bounty ->
                viewModel.postProblem(title, desc, cat, lang, urgency, bounty) {
                    showPostProblem = false
                }
            },
            onDismiss = { showPostProblem = false }
        )
    }

    if (showSponsorSheet) {
        SponsorListingSheet(
            defaultLanguage = currentLanguageCode,
            suggestedFeeCents = config.sponsoredListingPriceCents,
            busy = busy,
            onSubmit = { name, tag, cat, lang, url, budget ->
                viewModel.submitSponsoredListing(name, tag, cat, lang, url, budget) {
                    showSponsorSheet = false
                }
            },
            onDismiss = { showSponsorSheet = false }
        )
    }
}
