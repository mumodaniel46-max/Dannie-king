package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Guide
import com.example.data.MoneyUtils
import com.example.data.Problem
import com.example.data.SOLVORA_CATEGORIES
import com.example.data.SponsoredListing
import com.example.data.UiState
import com.example.localization.LanguageRegistry
import com.example.localization.LocalSolvoraStrings
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.RatingStarsRow
import com.example.ui.components.SolvoraAvatar
import com.example.ui.components.SolvoraHeroBanner
import com.example.ui.components.StatusPill
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SolvoraDesign

@Composable
fun HomeScreen(
    problemsState: UiState<List<Problem>>,
    guidesState: UiState<List<Guide>>,
    sponsoredState: UiState<List<SponsoredListing>>,
    searchQuery: String,
    selectedCategory: String,
    filterMyLanguageOnly: Boolean,
    currentLanguageCode: String,
    onSearchChange: (String) -> Unit,
    onCategoryChange: (String) -> Unit,
    onToggleMyLanguage: (Boolean) -> Unit,
    onOpenProblem: (Problem) -> Unit,
    onOpenGuide: (Guide) -> Unit,
    onOpenPostProblem: () -> Unit,
    onNavigateGuides: () -> Unit,
    onNavigateExperts: () -> Unit,
    onOpenSponsorSheet: () -> Unit,
    onUpvoteProblem: (String) -> Unit
) {
    val strings = LocalSolvoraStrings.current
    val context = LocalContext.current
    var statusFilter by rememberSaveable { mutableStateOf("ALL") }

    val filteredProblems = remember(problemsState, searchQuery, selectedCategory, filterMyLanguageOnly, currentLanguageCode, statusFilter) {
        val list = (problemsState as? UiState.Success)?.data.orEmpty()
        list.filter { p ->
            val matchCat = selectedCategory == "All" || p.category.equals(selectedCategory, ignoreCase = true)
            val matchLang = !filterMyLanguageOnly || p.language.equals(currentLanguageCode, ignoreCase = true)
            val matchStatus = when (statusFilter) {
                "OPEN" -> p.status == "OPEN"
                "SOLVED" -> p.status == "SOLVED"
                else -> true
            }
            val matchQuery = searchQuery.isBlank() ||
                p.title.contains(searchQuery, ignoreCase = true) ||
                p.description.contains(searchQuery, ignoreCase = true) ||
                p.category.contains(searchQuery, ignoreCase = true)
            matchCat && matchLang && matchStatus && matchQuery
        }
    }

    val featuredGuides = remember(guidesState, searchQuery, selectedCategory, filterMyLanguageOnly, currentLanguageCode) {
        val list = (guidesState as? UiState.Success)?.data.orEmpty()
        list.filter { g ->
            val matchCat = selectedCategory == "All" || g.category.equals(selectedCategory, ignoreCase = true)
            val matchLang = !filterMyLanguageOnly || g.language.equals(currentLanguageCode, ignoreCase = true)
            val matchQuery = searchQuery.isBlank() ||
                g.title.contains(searchQuery, ignoreCase = true) ||
                g.summary.contains(searchQuery, ignoreCase = true)
            matchCat && matchLang && matchQuery
        }.take(6)
    }

    val activeSponsors = (sponsoredState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Executive Hero Banner
        item(key = "hero") {
            SolvoraHeroBanner(
                imageRes = R.drawable.img_hero_solvora,
                badge = "GLOBAL • 5+ LANGUAGES",
                title = strings.heroTitle,
                subtitle = strings.heroSubtitle,
                heightDp = 186
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onOpenPostProblem,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("hero_post_problem_btn")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.postProblem, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onNavigateExperts,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.45f)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("hero_book_expert_btn")
                    ) {
                        Text(strings.navExperts, color = PureWhite, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }
                }
            }
        }

        // Quick Action Trio
        item(key = "quick_actions") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionTile(
                    icon = Icons.Rounded.Lightbulb,
                    label = strings.postProblem,
                    onClick = onOpenPostProblem,
                    modifier = Modifier.weight(1f).testTag("quick_post_problem")
                )
                QuickActionTile(
                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                    label = strings.navGuides,
                    onClick = onNavigateGuides,
                    modifier = Modifier.weight(1f).testTag("quick_guides")
                )
                QuickActionTile(
                    icon = Icons.Rounded.Groups,
                    label = strings.navExperts,
                    onClick = onNavigateExperts,
                    modifier = Modifier.weight(1f).testTag("quick_experts")
                )
            }
        }

        // Search Field
        item(key = "search") {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text(strings.searchHint, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_search_input")
            )
        }

        // Categories + Language Scope
        item(key = "filters") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !filterMyLanguageOnly,
                        onClick = { onToggleMyLanguage(false) },
                        label = { Text(strings.allLanguagesFilter) },
                        modifier = Modifier.testTag("filter_all_langs")
                    )
                    FilterChip(
                        selected = filterMyLanguageOnly,
                        onClick = { onToggleMyLanguage(true) },
                        label = { Text("${strings.myLanguageFilter} (${currentLanguageCode.uppercase()})") },
                        modifier = Modifier.testTag("filter_my_lang")
                    )
                    (listOf("All") + SOLVORA_CATEGORIES).forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { onCategoryChange(cat) },
                            label = { Text(cat) },
                            modifier = Modifier.testTag("category_chip_${cat.lowercase().replace(" ", "_")}")
                        )
                    }
                }
            }
        }

        // Featured Guides Carousel
        if (featuredGuides.isNotEmpty()) {
            item(key = "guides_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.featuredGuides, style = MaterialTheme.typography.titleLarge)
                    TextButton(onClick = onNavigateGuides) {
                        Text(strings.tabAll)
                    }
                }
            }
            item(key = "guides_row") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(featuredGuides, key = { it.id }) { guide ->
                        Surface(
                            modifier = Modifier
                                .width(248.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { onOpenGuide(guide) }
                                .testTag("home_guide_card_${guide.id}"),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, SolvoraDesign.colors.cardBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StatusPill(
                                        label = guide.category,
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    if (guide.paid) {
                                        StatusPill(
                                            label = MoneyUtils.format(guide.priceCents, guide.currency),
                                            containerColor = SolvoraDesign.colors.warningContainer,
                                            contentColor = SolvoraDesign.colors.warning,
                                            icon = Icons.Rounded.Lock
                                        )
                                    } else {
                                        StatusPill(
                                            label = strings.freeLabel,
                                            containerColor = SolvoraDesign.colors.successContainer,
                                            contentColor = SolvoraDesign.colors.success
                                        )
                                    }
                                }
                                Text(
                                    text = guide.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = guide.summary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${guide.readTimeMinutes}m • ${guide.language.uppercase()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    RatingStarsRow(guide.averageRating, guide.ratingCount)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Sponsored Business Listings (Creator Program compliant alternative to third-party Ad SDKs)
        item(key = "sponsored_section") {
            if (activeSponsors.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Campaign, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                            Text(strings.sponsoredLabel, style = MaterialTheme.typography.titleSmall)
                        }
                        TextButton(onClick = onOpenSponsorSheet) {
                            Text(strings.sponsorBusinessCta)
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(activeSponsors, key = { it.id }) { listing ->
                            Surface(
                                modifier = Modifier
                                    .width(260.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        runCatching {
                                            val uri = Uri.parse(listing.targetUrl)
                                            if (uri.scheme.equals("https", ignoreCase = true) || uri.scheme.equals("http", ignoreCase = true)) {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                                            }
                                        }
                                    },
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.45f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        StatusPill(
                                            label = "${strings.sponsoredLabel} • ${listing.category}",
                                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                        Text(listing.businessName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(listing.tagline, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = "Open listing", tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Community Problems Header + Status Filter
        item(key = "problems_header") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(strings.communityProblems, style = MaterialTheme.typography.titleLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("ALL" to strings.tabAll, "OPEN" to strings.tabOpen, "SOLVED" to strings.tabSolved).forEach { (key, label) ->
                        FilterChip(
                            selected = statusFilter == key,
                            onClick = { statusFilter = key },
                            label = { Text(label) },
                            modifier = Modifier.testTag("problem_status_tab_$key")
                        )
                    }
                }
            }
        }

        when (problemsState) {
            is UiState.Loading -> item(key = "prob_loading") {
                Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> item(key = "prob_error") {
                EmptyStatePanel(
                    icon = Icons.Rounded.Forum,
                    title = "Couldn't load problems",
                    description = problemsState.message
                )
            }
            is UiState.Success -> {
                if (filteredProblems.isEmpty()) {
                    item(key = "prob_empty") {
                        EmptyStatePanel(
                            icon = Icons.Rounded.Lightbulb,
                            title = strings.emptyProblemsTitle,
                            description = strings.emptyProblemsDesc,
                            actionLabel = strings.postProblem,
                            onAction = onOpenPostProblem
                        )
                    }
                } else {
                    items(filteredProblems, key = { it.id }) { problem ->
                        ProblemCard(
                            problem = problem,
                            onClick = { onOpenProblem(problem) },
                            onUpvote = { onUpvoteProblem(problem.id) }
                        )
                    }
                }
            }
        }

        item(key = "bottom_pad") { Spacer(Modifier.height(72.dp)) }
    }
}

@Composable
private fun QuickActionTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, SolvoraDesign.colors.cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ProblemCard(
    problem: Problem,
    onClick: () -> Unit,
    onUpvote: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalSolvoraStrings.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("problem_card_${problem.id}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, SolvoraDesign.colors.cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    SolvoraAvatar(name = problem.authorName, sizeDp = 34)
                    Column {
                        Text(problem.authorName, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${problem.category} • ${problem.language.uppercase()}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                StatusPill(
                    label = if (problem.status == "SOLVED") strings.solvedBadge else strings.openBadge,
                    containerColor = if (problem.status == "SOLVED") SolvoraDesign.colors.successContainer else MaterialTheme.colorScheme.primaryContainer,
                    contentColor = if (problem.status == "SOLVED") SolvoraDesign.colors.success else MaterialTheme.colorScheme.onPrimaryContainer,
                    icon = if (problem.status == "SOLVED") Icons.Rounded.CheckCircle else null
                )
            }

            Text(
                text = problem.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = problem.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.Forum, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                        Text("${problem.answersCount} ${strings.solutionsCount}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (problem.urgency == "URGENT") {
                        StatusPill("URGENT", SolvoraDesign.colors.warningContainer, SolvoraDesign.colors.warning)
                    }
                }
                TextButton(
                    onClick = onUpvote,
                    modifier = Modifier.testTag("upvote_problem_${problem.id}")
                ) {
                    Icon(Icons.Rounded.ThumbUp, contentDescription = strings.helpful, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("${problem.upvotesCount}")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostProblemSheet(
    defaultLanguage: String,
    customLanguagesCsv: String = "",
    busy: Boolean,
    onSubmit: (title: String, desc: String, category: String, language: String, urgency: String, bountyNote: String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalSolvoraStrings.current
    val availableLanguages = remember(customLanguagesCsv) { LanguageRegistry.allLanguages(customLanguagesCsv) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(SOLVORA_CATEGORIES.first()) }
    var language by remember { mutableStateOf(defaultLanguage) }
    var urgency by remember { mutableStateOf("NORMAL") }
    var bountyNote by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(strings.postProblem, style = MaterialTheme.typography.titleLarge)

            OutlinedTextField(
                value = title,
                onValueChange = { title = it; errorText = null },
                label = { Text("Problem Title (min 5 chars)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("post_problem_title")
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it; errorText = null },
                label = { Text("Describe the challenge & context (min 10 chars)") },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth().testTag("post_problem_desc")
            )

            Text("Category", style = MaterialTheme.typography.labelLarge)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SOLVORA_CATEGORIES.forEach { cat ->
                    FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                }
            }

            Text("Urgency", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("LOW", "NORMAL", "URGENT").forEach { level ->
                    FilterChip(selected = urgency == level, onClick = { urgency = level }, label = { Text(level) })
                }
            }

            Text("Language", style = MaterialTheme.typography.labelLarge)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                availableLanguages.forEach { lang ->
                    FilterChip(
                        selected = language.equals(lang.code, ignoreCase = true),
                        onClick = { language = lang.code },
                        label = { Text(lang.badge) }
                    )
                }
            }

            OutlinedTextField(
                value = bountyNote,
                onValueChange = { bountyNote = it },
                label = { Text("Optional incentive note (non-binding)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (errorText != null) {
                Text(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = {
                    when {
                        title.trim().length < 5 -> errorText = "Title must be at least 5 characters."
                        description.trim().length < 10 -> errorText = "Description must be at least 10 characters."
                        else -> onSubmit(title, description, category, language, urgency, bountyNote)
                    }
                },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("submit_problem_button")
            ) {
                if (busy) CircularProgressIndicator(Modifier.size(20.dp), color = PureWhite, strokeWidth = 2.dp)
                else Text(strings.submit, fontWeight = FontWeight.Bold)
            }
        }
    }
}
