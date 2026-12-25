package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Entitlement
import com.example.data.Guide
import com.example.data.LockedGuideContent
import com.example.data.MoneyUtils
import com.example.data.PlatformConfig
import com.example.data.Review
import com.example.data.SOLVORA_CATEGORIES
import com.example.data.SUPPORTED_CURRENCIES
import com.example.data.UiState
import com.example.localization.LanguageRegistry
import com.example.localization.LocalSolvoraStrings
import com.example.ui.components.CheckoutIntentSheet
import com.example.ui.components.CommissionBreakdownCard
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.InteractiveStarPicker
import com.example.ui.components.RatingStarsRow
import com.example.ui.components.SolvoraAvatar
import com.example.ui.components.SolvoraHeroBanner
import com.example.ui.components.StatusPill
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SolvoraDesign

@Composable
fun GuidesScreen(
    guidesState: UiState<List<Guide>>,
    entitlements: List<Entitlement>,
    config: PlatformConfig,
    currentLanguageCode: String,
    selectedGuide: Guide?,
    lockedContent: LockedGuideContent?,
    reviewsState: UiState<List<Review>>,
    currentUserId: String,
    busy: Boolean,
    onSelectGuide: (Guide?) -> Unit,
    onPublishGuide: (
        title: String,
        summary: String,
        preview: String,
        fullBody: String,
        category: String,
        language: String,
        readTime: Long,
        priceCents: Long,
        currency: String,
        onDone: () -> Unit
    ) -> Unit,
    onPostReview: (Guide, Int, String, () -> Unit) -> Unit,
    onRequestGuideCheckout: (Guide, () -> Unit) -> Unit
) {
    val strings = LocalSolvoraStrings.current
    var filterTab by rememberSaveable { mutableStateOf("ALL") }
    var guideSearch by rememberSaveable { mutableStateOf("") }
    var guideCategory by rememberSaveable { mutableStateOf("All") }
    var showComposer by remember { mutableStateOf(false) }

    if (selectedGuide != null) {
        val unlocked = !selectedGuide.paid ||
            selectedGuide.authorId == currentUserId ||
            entitlements.any { it.guideId == selectedGuide.id && it.status == "VERIFIED_PAID" }
        GuideDetailScreen(
            guide = selectedGuide,
            unlocked = unlocked,
            lockedContent = lockedContent,
            reviewsState = reviewsState,
            config = config,
            busy = busy,
            onBack = { onSelectGuide(null) },
            onPostReview = { rating, comment, onDone -> onPostReview(selectedGuide, rating, comment, onDone) },
            onRequestCheckout = { onDone -> onRequestGuideCheckout(selectedGuide, onDone) }
        )
        return
    }

    val filtered = remember(guidesState, filterTab, guideSearch, guideCategory) {
        val list = (guidesState as? UiState.Success)?.data.orEmpty()
        list.filter { g ->
            val matchTab = when (filterTab) {
                "FREE" -> !g.paid
                "PREMIUM" -> g.paid
                else -> true
            }
            val matchCat = guideCategory == "All" || g.category.equals(guideCategory, ignoreCase = true)
            val matchQuery = guideSearch.isBlank() ||
                g.title.contains(guideSearch, ignoreCase = true) ||
                g.summary.contains(guideSearch, ignoreCase = true) ||
                g.category.contains(guideSearch, ignoreCase = true)
            matchTab && matchCat && matchQuery
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "guides_banner") {
            SolvoraHeroBanner(
                imageRes = R.drawable.img_premium_guides,
                badge = "CREATOR SHARE ${100 - config.guideCommissionPercent}%",
                title = strings.navGuides,
                subtitle = "Publish free & premium practical guides. Platform fee: ${config.guideCommissionPercent}%.",
                heightDp = 164
            ) {
                Button(
                    onClick = { showComposer = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("open_publish_guide_btn")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.publishGuide)
                }
            }
        }

        item(key = "guides_search") {
            OutlinedTextField(
                value = guideSearch,
                onValueChange = { guideSearch = it },
                placeholder = { Text(strings.searchHint, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (guideSearch.isNotEmpty()) {
                        IconButton(onClick = { guideSearch = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().testTag("guides_search_input")
            )
        }

        item(key = "guides_tabs") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("ALL" to strings.tabAll, "FREE" to strings.tabFree, "PREMIUM" to strings.tabPremium).forEach { (key, label) ->
                        FilterChip(
                            selected = filterTab == key,
                            onClick = { filterTab = key },
                            label = { Text(label) },
                            modifier = Modifier.testTag("guides_tab_$key")
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    (listOf("All") + SOLVORA_CATEGORIES).forEach { cat ->
                        FilterChip(
                            selected = guideCategory == cat,
                            onClick = { guideCategory = cat },
                            label = { Text(cat) }
                        )
                    }
                }
            }
        }

        when (guidesState) {
            is UiState.Loading -> item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> item {
                EmptyStatePanel(Icons.AutoMirrored.Rounded.MenuBook, "Couldn't load guides", guidesState.message)
            }
            is UiState.Success -> {
                if (filtered.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.AutoMirrored.Rounded.MenuBook,
                            title = strings.emptyGuidesTitle,
                            description = strings.emptyGuidesDesc,
                            actionLabel = strings.publishGuide,
                            onAction = { showComposer = true }
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { guide ->
                        GuideCard(
                            guide = guide,
                            unlocked = !guide.paid || guide.authorId == currentUserId ||
                                entitlements.any { it.guideId == guide.id && it.status == "VERIFIED_PAID" },
                            onClick = { onSelectGuide(guide) }
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(72.dp)) }
    }

    if (showComposer) {
        PublishGuideSheet(
            defaultLanguage = currentLanguageCode,
            customLanguagesCsv = config.customLanguagesCsv,
            commissionPercent = config.guideCommissionPercent,
            busy = busy,
            onSubmit = { title, summary, preview, body, cat, lang, mins, priceCents, curr ->
                onPublishGuide(title, summary, preview, body, cat, lang, mins, priceCents, curr) {
                    showComposer = false
                }
            },
            onDismiss = { showComposer = false }
        )
    }
}

@Composable
private fun GuideCard(
    guide: Guide,
    unlocked: Boolean,
    onClick: () -> Unit
) {
    val strings = LocalSolvoraStrings.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("guide_card_${guide.id}"),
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
                StatusPill(
                    label = "${guide.category} • ${guide.language.uppercase()}",
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
                if (guide.paid) {
                    StatusPill(
                        label = if (unlocked) "OWNED" else MoneyUtils.format(guide.priceCents, guide.currency),
                        containerColor = if (unlocked) SolvoraDesign.colors.successContainer else SolvoraDesign.colors.warningContainer,
                        contentColor = if (unlocked) SolvoraDesign.colors.success else SolvoraDesign.colors.warning,
                        icon = if (unlocked) Icons.Rounded.CheckCircle else Icons.Rounded.Lock
                    )
                } else {
                    StatusPill(strings.freeLabel, SolvoraDesign.colors.successContainer, SolvoraDesign.colors.success)
                }
            }
            Text(guide.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(guide.summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3, overflow = TextOverflow.Ellipsis)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SolvoraAvatar(guide.authorName, sizeDp = 28)
                    Text(guide.authorName, style = MaterialTheme.typography.labelMedium)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${guide.readTimeMinutes}m", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    RatingStarsRow(guide.averageRating, guide.ratingCount)
                }
            }
        }
    }
}

@Composable
private fun GuideDetailScreen(
    guide: Guide,
    unlocked: Boolean,
    lockedContent: LockedGuideContent?,
    reviewsState: UiState<List<Review>>,
    config: PlatformConfig,
    busy: Boolean,
    onBack: () -> Unit,
    onPostReview: (Int, String, () -> Unit) -> Unit,
    onRequestCheckout: (() -> Unit) -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalSolvoraStrings.current
    var showCheckout by remember { mutableStateOf(false) }
    var rating by remember { mutableIntStateOf(5) }
    var reviewText by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("guide_detail_back")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text(guide.category, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                RatingStarsRow(guide.averageRating, guide.ratingCount)
                Spacer(Modifier.width(12.dp))
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, SolvoraDesign.colors.cardBorder)
                ) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            SolvoraAvatar(guide.authorName, sizeDp = 36)
                            Column(Modifier.weight(1f)) {
                                Text(guide.authorName, style = MaterialTheme.typography.titleSmall)
                                Text("${guide.readTimeMinutes} min read • ${guide.language.uppercase()}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            StatusPill(
                                label = if (guide.paid) MoneyUtils.format(guide.priceCents, guide.currency) else strings.freeLabel,
                                containerColor = if (guide.paid) SolvoraDesign.colors.warningContainer else SolvoraDesign.colors.successContainer,
                                contentColor = if (guide.paid) SolvoraDesign.colors.warning else SolvoraDesign.colors.success
                            )
                        }
                        Text(guide.title, style = MaterialTheme.typography.headlineSmall)
                        Text(guide.summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        HorizontalDivider(color = SolvoraDesign.colors.cardBorder)
                        Text("Preview", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                        Text(guide.previewContent, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }

            item {
                if (unlocked) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, SolvoraDesign.colors.success.copy(alpha = 0.5f))
                    ) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatusPill("FULL GUIDE ACCESS", SolvoraDesign.colors.successContainer, SolvoraDesign.colors.success, icon = Icons.Rounded.CheckCircle)
                            val body = if (!guide.paid) guide.freeBodyContent else lockedContent?.bodyContent.orEmpty()
                            if (body.isNotBlank()) {
                                Text(body, style = MaterialTheme.typography.bodyLarge)
                            } else {
                                Text("Loading protected content...", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, SolvoraDesign.colors.warning.copy(alpha = 0.6f))
                    ) {
                        Column(
                            Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, tint = SolvoraDesign.colors.warning)
                                Text(strings.lockedGuideTitle, style = MaterialTheme.typography.titleMedium)
                            }
                            Text(strings.lockedGuideDesc, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            CommissionBreakdownCard(
                                grossCents = guide.priceCents,
                                commissionPercent = config.guideCommissionPercent,
                                currency = guide.currency
                            )
                            Button(
                                onClick = { showCheckout = true },
                                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("guide_request_checkout_btn")
                            ) {
                                Text("${strings.requestCheckout} • ${MoneyUtils.format(guide.priceCents, guide.currency)}", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Write Review
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, SolvoraDesign.colors.cardBorder)
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(strings.writeReview, style = MaterialTheme.typography.titleMedium)
                        InteractiveStarPicker(selected = rating, onSelect = { rating = it })
                        OutlinedTextField(
                            value = reviewText,
                            onValueChange = { reviewText = it },
                            placeholder = { Text("Share what helped you most...") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth().testTag("review_comment_input")
                        )
                        Button(
                            onClick = {
                                if (reviewText.trim().length >= 3) {
                                    onPostReview(rating, reviewText) { reviewText = "" }
                                }
                            },
                            enabled = !busy && reviewText.trim().length >= 3,
                            modifier = Modifier.align(Alignment.End).testTag("submit_review_btn")
                        ) {
                            Text(strings.submit)
                        }
                    }
                }
            }

            item {
                Text(strings.reviewsTitle, style = MaterialTheme.typography.titleLarge)
            }

            when (reviewsState) {
                is UiState.Loading -> item { CircularProgressIndicator() }
                is UiState.Error -> item { Text(reviewsState.message, color = MaterialTheme.colorScheme.error) }
                is UiState.Success -> {
                    if (reviewsState.data.isEmpty()) {
                        item { Text("No reviews yet. Be the first to rate this guide!", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    } else {
                        items(reviewsState.data, key = { it.id }) { rev ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, SolvoraDesign.colors.cardBorder)
                            ) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(rev.authorName, style = MaterialTheme.typography.labelLarge)
                                        RatingStarsRow(rev.rating.toDouble(), 1)
                                    }
                                    Text(rev.comment, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(32.dp)) }
        }
    }

    if (showCheckout) {
        CheckoutIntentSheet(
            title = guide.title,
            itemType = "GUIDE",
            grossCents = guide.priceCents,
            commissionPercent = config.guideCommissionPercent,
            currency = guide.currency,
            providerHint = "GOOGLE_PLAY_BILLING",
            checkoutBaseUrl = config.checkoutBaseUrl,
            busy = busy,
            onConfirmIntent = {
                onRequestCheckout { showCheckout = false }
            },
            onDismiss = { showCheckout = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PublishGuideSheet(
    defaultLanguage: String,
    customLanguagesCsv: String = "",
    commissionPercent: Long,
    busy: Boolean,
    onSubmit: (String, String, String, String, String, String, Long, Long, String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalSolvoraStrings.current
    val availableLanguages = remember(customLanguagesCsv) { LanguageRegistry.allLanguages(customLanguagesCsv) }
    var title by remember { mutableStateOf("") }
    var summary by remember { mutableStateOf("") }
    var preview by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Business") }
    var language by remember { mutableStateOf(defaultLanguage) }
    var readMinutesText by remember { mutableStateOf("12") }
    var isPaid by remember { mutableStateOf(false) }
    var priceText by remember { mutableStateOf("15.00") }
    var currency by remember { mutableStateOf("USD") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val rawPriceCents = (priceText.toDoubleOrNull() ?: 0.0).let { (it * 100).toLong() }
    val parsedPriceCents = if (isPaid) rawPriceCents.coerceAtLeast(100L) else 0L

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
            Text(strings.publishGuide, style = MaterialTheme.typography.titleLarge)

            OutlinedTextField(value = title, onValueChange = { title = it; errorText = null }, label = { Text("Guide Title (min 5 chars)") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("guide_title_input"))
            OutlinedTextField(value = summary, onValueChange = { summary = it; errorText = null }, label = { Text("Short Summary (min 10 chars)") }, minLines = 2, modifier = Modifier.fillMaxWidth().testTag("guide_summary_input"))
            OutlinedTextField(value = preview, onValueChange = { preview = it; errorText = null }, label = { Text("Public Preview / Key Takeaways") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = body, onValueChange = { body = it; errorText = null }, label = { Text("Full Guide Content (stored securely if paid)") }, minLines = 4, modifier = Modifier.fillMaxWidth().testTag("guide_body_input"))

            Text("Category", style = MaterialTheme.typography.labelLarge)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SOLVORA_CATEGORIES.forEach { cat ->
                    FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = readMinutesText,
                    onValueChange = { readMinutesText = it.filter(Char::isDigit) },
                    label = { Text("Read mins") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(strings.tabPremium, style = MaterialTheme.typography.labelLarge)
                    Switch(checked = isPaid, onCheckedChange = { isPaid = it }, modifier = Modifier.testTag("guide_paid_switch"))
                }
            }

            if (isPaid) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it },
                        label = { Text("Price") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Row(modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SUPPORTED_CURRENCIES.forEach { cur ->
                            FilterChip(selected = currency == cur, onClick = { currency = cur }, label = { Text(cur) })
                        }
                    }
                }
                CommissionBreakdownCard(
                    grossCents = parsedPriceCents,
                    commissionPercent = commissionPercent,
                    currency = currency
                )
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

            if (errorText != null) {
                Text(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = {
                    when {
                        title.trim().length < 5 -> errorText = "Title must be at least 5 characters."
                        summary.trim().length < 10 -> errorText = "Summary must be at least 10 characters."
                        preview.trim().length < 10 -> errorText = "Preview must be at least 10 characters."
                        body.trim().length < 10 -> errorText = "Full content must be at least 10 characters."
                        isPaid && rawPriceCents < 100L -> errorText = "Paid guide price must be at least 1.00 $currency."
                        else -> onSubmit(title, summary, preview, body, category, language, readMinutesText.toLongOrNull() ?: 10L, parsedPriceCents, currency)
                    }
                },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("submit_guide_button")
            ) {
                if (busy) CircularProgressIndicator(Modifier.size(20.dp), color = PureWhite, strokeWidth = 2.dp)
                else Text(strings.publishGuide, fontWeight = FontWeight.Bold)
            }
        }
    }
}
