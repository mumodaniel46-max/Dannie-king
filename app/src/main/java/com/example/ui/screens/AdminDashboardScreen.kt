package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.ExpertProfile
import com.example.data.Guide
import com.example.data.MoneyUtils
import com.example.data.PaymentIntentRecord
import com.example.data.PlatformConfig
import com.example.data.Problem
import com.example.data.SponsoredListing
import com.example.data.UiState
import com.example.data.UserAccount
import com.example.localization.LocalSolvoraStrings
import com.example.ui.components.StatusPill
import com.example.ui.theme.SolvoraDesign

@Composable
fun AdminDashboardScreen(
    users: List<UserAccount>,
    experts: List<ExpertProfile>,
    problemsState: UiState<List<Problem>>,
    guidesState: UiState<List<Guide>>,
    payments: List<PaymentIntentRecord>,
    sponsoredListings: List<SponsoredListing>,
    config: PlatformConfig,
    busy: Boolean,
    onBack: () -> Unit,
    onVerifyExpert: (String, Boolean) -> Unit,
    onModerateProblem: (String, String, String) -> Unit,
    onModerateGuide: (String, String, String) -> Unit,
    onModerateListing: (String, String, String) -> Unit,
    onUpdatePaymentStatus: (PaymentIntentRecord, String) -> Unit,
    onSaveConfig: (Long, Long, Long, Long, String, String) -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalSolvoraStrings.current
    var tab by rememberSaveable { mutableStateOf("OVERVIEW") }

    val problems = (problemsState as? UiState.Success)?.data.orEmpty()
    val guides = (guidesState as? UiState.Success)?.data.orEmpty()
    val verifiedGrossCents = payments.filter { it.status == "VERIFIED_PAID" }.sumOf { it.grossAmountCents }
    val pendingGrossCents = payments.filter { it.status == "PENDING_PAYMENT" }.sumOf { it.grossAmountCents }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_btn")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Text(strings.adminDashboardTitle, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    StatusPill("LIVE DB", SolvoraDesign.colors.successContainer, SolvoraDesign.colors.success)
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("OVERVIEW", "USERS", "CONTENT", "SPONSORS", "PAYMENTS", "CONFIG", "PUBLISH").forEach { key ->
                        FilterChip(
                            selected = tab == key,
                            onClick = { tab = key },
                            label = { Text(key) },
                            modifier = Modifier.testTag("admin_tab_$key")
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (tab) {
                "OVERVIEW" -> {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            KpiCard("Users", "${users.size}", Modifier.weight(1f))
                            KpiCard("Problems", "${problems.size}", Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            KpiCard("Guides", "${guides.size}", Modifier.weight(1f))
                            KpiCard("Experts", "${experts.size}", Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            KpiCard("Verified Paid", MoneyUtils.format(verifiedGrossCents, "USD"), Modifier.weight(1f))
                            KpiCard("Pending Intents", MoneyUtils.format(pendingGrossCents, "USD"), Modifier.weight(1f))
                        }
                    }
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, SolvoraDesign.colors.cardBorder)
                        ) {
                            Text(
                                "All metrics above are queried live from Cloud Firestore. Pending intents represent unpaid checkout requests — SOLVORA never fabricates verified earnings.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }
                "USERS" -> {
                    item { Text("Experts (${experts.size})", style = MaterialTheme.typography.titleMedium) }
                    items(experts, key = { it.userId }) { ex ->
                        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainer, border = BorderStroke(1.dp, SolvoraDesign.colors.cardBorder)) {
                            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(Modifier.weight(1f)) {
                                    Text(ex.displayName, style = MaterialTheme.typography.titleSmall)
                                    Text("${ex.headline} • ${MoneyUtils.format(ex.hourlyRateCents, ex.currency)}/hr", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                OutlinedButton(onClick = { onVerifyExpert(ex.userId, !ex.verified) }) {
                                    Text(if (ex.verified) "Unverify" else "Verify")
                                }
                            }
                        }
                    }
                    item { Text("Accounts (${users.size})", style = MaterialTheme.typography.titleMedium) }
                    items(users, key = { it.userId }) { u ->
                        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainer, border = BorderStroke(1.dp, SolvoraDesign.colors.cardBorder)) {
                            Column(Modifier.fillMaxWidth().padding(14.dp)) {
                                Text(u.displayName, style = MaterialTheme.typography.titleSmall)
                                Text("${u.email} • ${u.membershipTier} • ${u.languageCode.uppercase()}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                "CONTENT" -> {
                    item { Text("Problems (${problems.size})", style = MaterialTheme.typography.titleMedium) }
                    items(problems, key = { it.id }) { p ->
                        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainer, border = BorderStroke(1.dp, SolvoraDesign.colors.cardBorder)) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(p.title, style = MaterialTheme.typography.titleSmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { onModerateProblem(p.id, "FLAGGED", "PUBLIC") }) { Text("Flag") }
                                    OutlinedButton(onClick = { onModerateProblem(p.id, "REMOVED", "PRIVATE") }) { Text("Hide") }
                                    OutlinedButton(onClick = { onModerateProblem(p.id, "OPEN", "PUBLIC") }) { Text("Restore") }
                                }
                            }
                        }
                    }
                    item { Text("Guides (${guides.size})", style = MaterialTheme.typography.titleMedium) }
                    items(guides, key = { it.id }) { g ->
                        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainer, border = BorderStroke(1.dp, SolvoraDesign.colors.cardBorder)) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(g.title, style = MaterialTheme.typography.titleSmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { onModerateGuide(g.id, "FLAGGED", "PUBLIC") }) { Text("Flag") }
                                    OutlinedButton(onClick = { onModerateGuide(g.id, "REMOVED", "PRIVATE") }) { Text("Hide") }
                                    OutlinedButton(onClick = { onModerateGuide(g.id, "PUBLISHED", "PUBLIC") }) { Text("Publish") }
                                }
                            }
                        }
                    }
                }
                "SPONSORS" -> {
                    if (sponsoredListings.isEmpty()) {
                        item { Text("No sponsored business submissions yet.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                    items(sponsoredListings, key = { it.id }) { s ->
                        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainer, border = BorderStroke(1.dp, SolvoraDesign.colors.cardBorder)) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(s.businessName, style = MaterialTheme.typography.titleSmall)
                                    StatusPill(s.status, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                                }
                                Text(s.tagline, style = MaterialTheme.typography.bodySmall)
                                Text(s.targetUrl, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = { onModerateListing(s.id, "ACTIVE", "PUBLIC") }) { Text("Approve") }
                                    OutlinedButton(onClick = { onModerateListing(s.id, "PAUSED", "PRIVATE") }) { Text("Pause") }
                                    OutlinedButton(onClick = { onModerateListing(s.id, "REJECTED", "PRIVATE") }) { Text("Reject") }
                                }
                            }
                        }
                    }
                }
                "PAYMENTS" -> {
                    if (payments.isEmpty()) {
                        item { Text("No checkout intents recorded yet.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                    items(payments, key = { it.id }) { pi ->
                        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainer, border = BorderStroke(1.dp, SolvoraDesign.colors.cardBorder)) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(pi.itemTitle, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                    StatusPill(
                                        pi.status,
                                        if (pi.status == "VERIFIED_PAID") SolvoraDesign.colors.successContainer else SolvoraDesign.colors.warningContainer,
                                        if (pi.status == "VERIFIED_PAID") SolvoraDesign.colors.success else SolvoraDesign.colors.warning
                                    )
                                }
                                Text("${pi.userName} • ${pi.referenceCode} • ${MoneyUtils.format(pi.grossAmountCents, pi.currency)} (Fee: ${pi.commissionRatePercent}%)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (pi.status == "PENDING_PAYMENT") {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(onClick = { onUpdatePaymentStatus(pi, "VERIFIED_PAID") }) { Text("Confirm Settled") }
                                        OutlinedButton(onClick = { onUpdatePaymentStatus(pi, "CANCELLED") }) { Text("Cancel") }
                                    }
                                }
                            }
                        }
                    }
                }
                "CONFIG" -> {
                    item {
                        ConfigEditorCard(config = config, busy = busy, onSave = onSaveConfig)
                    }
                }
                "PUBLISH" -> {
                    item {
                        PublishingChecklistCard()
                    }
                }
            }
            item { Spacer(Modifier.height(32.dp)) }
        }
    }
}

@Composable
private fun KpiCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, SolvoraDesign.colors.cardBorder)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun ConfigEditorCard(
    config: PlatformConfig,
    busy: Boolean,
    onSave: (Long, Long, Long, Long, String, String) -> Unit
) {
    var guidePct by remember(config) { mutableStateOf(config.guideCommissionPercent.toString()) }
    var consultPct by remember(config) { mutableStateOf(config.consultationCommissionPercent.toString()) }
    var proPrice by remember(config) { mutableStateOf((config.proMonthlyPriceCents / 100.0).toString()) }
    var sponsorPrice by remember(config) { mutableStateOf((config.sponsoredListingPriceCents / 100.0).toString()) }
    var checkoutUrl by remember(config) { mutableStateOf(config.checkoutBaseUrl) }
    var customLangs by remember(config) { mutableStateOf(config.customLanguagesCsv) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, SolvoraDesign.colors.cardBorder)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Platform Monetization & Languages", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(guidePct, { guidePct = it.filter(Char::isDigit) }, label = { Text("Guide Fee %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                OutlinedTextField(consultPct, { consultPct = it.filter(Char::isDigit) }, label = { Text("Consult Fee %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(proPrice, { proPrice = it }, label = { Text("Pro $/mo") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                OutlinedTextField(sponsorPrice, { sponsorPrice = it }, label = { Text("Sponsor $") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
            }
            OutlinedTextField(checkoutUrl, { checkoutUrl = it }, label = { Text("External Payment Portal URL (https://)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(customLangs, { customLangs = it }, label = { Text("Extra Languages CSV (code:Native:English:ltr/rtl)") }, placeholder = { Text("pt:Português:Portuguese:ltr,ur:اردو:Urdu:rtl") }, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    onSave(
                        guidePct.toLongOrNull() ?: 15L,
                        consultPct.toLongOrNull() ?: 20L,
                        ((proPrice.toDoubleOrNull() ?: 12.0) * 100).toLong().coerceAtLeast(100L),
                        ((sponsorPrice.toDoubleOrNull() ?: 49.0) * 100).toLong().coerceAtLeast(100L),
                        checkoutUrl,
                        customLangs
                    )
                },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("Save Configuration", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun PublishingChecklistCard() {
    val steps = listOf(
        "1. Firebase Backend Ready" to "Firestore database & security rules are deployed. Add your release keystore SHA-1/SHA-256 to Firebase Console before signing AAB.",
        "2. In-App Digital Goods" to "Integrate Google Play Billing Library for Paid Guides & Pro Memberships, verifying purchase tokens on a server via Real-time Developer Notifications.",
        "3. Global Consultation Payouts" to "Connect Stripe Connect, Flutterwave, or Paystack on your backend to verify payments and automate creator/expert payouts globally.",
        "4. Advertising Policy Note" to "Third-party Ad SDKs (e.g., AdMob) are omitted to remain eligible for the Google Play Creator Program. Sponsored Business Listings are built in as a compliant option.",
        "5. Play Console Listing" to "Upload a signed .aab, Privacy Policy URL, Data Safety form, screenshots (phone + tablet), and complete the content rating questionnaire."
    )
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, SolvoraDesign.colors.cardBorder)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.RocketLaunch, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("SOLVORA Launch Checklist", style = MaterialTheme.typography.titleMedium)
            }
            steps.forEach { (title, desc) ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SolvoraDesign.colors.success)
                    Column {
                        Text(title, style = MaterialTheme.typography.titleSmall)
                        Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
