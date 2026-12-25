package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.MoneyUtils
import com.example.data.PaymentIntentRecord
import com.example.data.PlatformConfig
import com.example.data.SOLVORA_CATEGORIES
import com.example.data.UiState
import com.example.data.UserAccount
import com.example.localization.LanguageRegistry
import com.example.localization.LocalSolvoraStrings
import com.example.ui.components.CheckoutIntentSheet
import com.example.ui.components.SolvoraAvatar
import com.example.ui.components.StatusPill
import com.example.ui.theme.GoldPro
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SolvoraDesign

@Composable
fun ProfileScreen(
    accountState: UiState<UserAccount?>,
    userEmail: String,
    fallbackName: String,
    myPaymentIntents: List<PaymentIntentRecord>,
    config: PlatformConfig,
    currentLanguageCode: String,
    darkThemeEnabled: Boolean,
    isAdmin: Boolean,
    busy: Boolean,
    onOpenLanguagePicker: () -> Unit,
    onToggleDarkTheme: (Boolean) -> Unit,
    onEditProfile: (String, String, String, String, () -> Unit) -> Unit,
    onRequestProCheckout: (() -> Unit) -> Unit,
    onOpenSponsorSheet: () -> Unit,
    onOpenAdmin: () -> Unit,
    onSignOut: () -> Unit
) {
    val strings = LocalSolvoraStrings.current
    val account = (accountState as? UiState.Success)?.data
    val displayName = account?.displayName?.takeIf { it.isNotBlank() } ?: fallbackName
    val membership = account?.membershipTier ?: "FREE"
    val lang = LanguageRegistry.resolve(currentLanguageCode, config.customLanguagesCsv)

    var showEditSheet by remember { mutableStateOf(false) }
    var showProCheckout by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Profile Header Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, SolvoraDesign.colors.cardBorder)
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        SolvoraAvatar(displayName, sizeDp = 62)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(displayName, style = MaterialTheme.typography.titleLarge)
                                StatusPill(
                                    membership,
                                    if (membership == "PRO") GoldPro.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceContainerHighest,
                                    if (membership == "PRO") GoldPro else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (userEmail.isNotBlank()) {
                                Text(userEmail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (!account?.country.isNullOrBlank()) {
                                Text(account!!.country, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                            }
                        }
                    }
                    if (!account?.bio.isNullOrBlank()) {
                        Text(account!!.bio, style = MaterialTheme.typography.bodyMedium)
                    }
                    if (!account?.skills.isNullOrBlank()) {
                        StatusPill(account!!.skills, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                    OutlinedButton(
                        onClick = { showEditSheet = true },
                        modifier = Modifier.fillMaxWidth().testTag("edit_profile_btn")
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Edit Profile")
                    }
                }
            }
        }

        // Pro Membership Card (Honest Checkout Intent)
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, GoldPro.copy(alpha = 0.45f))
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = GoldPro)
                        Text(strings.profileMembershipTitle, style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = "Pro unlocks priority support, creator badge, and reduced fees. Monthly rate: ${MoneyUtils.format(config.proMonthlyPriceCents, "USD")}/mo (billed only after real Google Play Billing activation).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (membership != "PRO") {
                        Button(
                            onClick = { showProCheckout = true },
                            modifier = Modifier.fillMaxWidth().testTag("upgrade_pro_btn")
                        ) {
                            Text("${strings.upgradeToPro} • ${MoneyUtils.format(config.proMonthlyPriceCents, "USD")}/mo")
                        }
                    } else {
                        StatusPill("PRO ACTIVE", SolvoraDesign.colors.successContainer, SolvoraDesign.colors.success)
                    }
                }
            }
        }

        // Preferences & Monetization Tools
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, SolvoraDesign.colors.cardBorder)
            ) {
                Column {
                    ProfileRowItem(
                        icon = Icons.Rounded.Language,
                        title = strings.languageLabel,
                        subtitle = "${lang.nativeName} (${lang.englishName}${if (lang.isRtl) " • RTL" else ""})",
                        onClick = onOpenLanguagePicker,
                        tag = "profile_language_row"
                    )
                    HorizontalDivider(color = SolvoraDesign.colors.cardBorder)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Rounded.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text(if (darkThemeEnabled) strings.themeDarkNavy else strings.themeLightCrisp, style = MaterialTheme.typography.titleSmall)
                                Text("Switch between Dark Navy and Crisp White", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(
                            checked = darkThemeEnabled,
                            onCheckedChange = onToggleDarkTheme,
                            modifier = Modifier.testTag("theme_toggle_switch")
                        )
                    }
                    HorizontalDivider(color = SolvoraDesign.colors.cardBorder)
                    ProfileRowItem(
                        icon = Icons.Rounded.Campaign,
                        title = strings.sponsorBusinessCta,
                        subtitle = "Submit a Creator-Program-compliant business listing",
                        onClick = onOpenSponsorSheet,
                        tag = "profile_sponsor_row"
                    )
                    if (isAdmin) {
                        HorizontalDivider(color = SolvoraDesign.colors.cardBorder)
                        ProfileRowItem(
                            icon = Icons.Rounded.AdminPanelSettings,
                            title = strings.adminDashboardTitle,
                            subtitle = "Manage users, experts, posts, payments & publishing",
                            onClick = onOpenAdmin,
                            tag = "open_admin_dashboard_row"
                        )
                    }
                }
            }
        }

        // My Payment Intents (Honest Ledger)
        if (myPaymentIntents.isNotEmpty()) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Text("My Payment Intents", style = MaterialTheme.typography.titleMedium)
                }
            }
            items(myPaymentIntents.take(10), key = { it.id }) { pi ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, SolvoraDesign.colors.cardBorder)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(pi.itemTitle, style = MaterialTheme.typography.titleSmall)
                            Text("${pi.referenceCode} • ${MoneyUtils.format(pi.grossAmountCents, pi.currency)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusPill(
                            pi.status,
                            if (pi.status == "VERIFIED_PAID") SolvoraDesign.colors.successContainer else SolvoraDesign.colors.warningContainer,
                            if (pi.status == "VERIFIED_PAID") SolvoraDesign.colors.success else SolvoraDesign.colors.warning
                        )
                    }
                }
            }
        }

        // Privacy & Security Card
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, SolvoraDesign.colors.cardBorder)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Security, contentDescription = null, tint = SolvoraDesign.colors.success)
                        Text(strings.privacySecurityTitle, style = MaterialTheme.typography.titleSmall)
                    }
                    Text(
                        "• Personal emails & account details are strictly isolated to you and verified admins.\n" +
                        "• Paid guide full text is protected behind server-verified entitlement rules.\n" +
                        "• No third-party ad tracking SDKs or simulated payment charges.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Publishing Readiness Hint
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, SolvoraDesign.colors.cardBorder)
            ) {
                Row(
                    Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Rounded.RocketLaunch, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column(Modifier.weight(1f)) {
                        Text(strings.publishGuideTitle, style = MaterialTheme.typography.titleSmall)
                        Text("Play Billing + Stripe/Flutterwave webhook + Play Console Data Safety required before live paid launch.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // Sign Out
        item {
            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("sign_out_button"),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f))
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                Spacer(Modifier.width(8.dp))
                Text(strings.signOut, color = MaterialTheme.colorScheme.error)
            }
            Spacer(Modifier.height(72.dp))
        }
    }

    if (showEditSheet) {
        EditProfileSheet(
            initialName = displayName,
            initialBio = account?.bio.orEmpty(),
            initialCountry = account?.country.orEmpty(),
            initialSkills = account?.skills.orEmpty(),
            busy = busy,
            onSave = { n, b, c, s ->
                onEditProfile(n, b, c, s) { showEditSheet = false }
            },
            onDismiss = { showEditSheet = false }
        )
    }

    if (showProCheckout) {
        CheckoutIntentSheet(
            title = "SOLVORA Pro Membership (Monthly)",
            itemType = "MEMBERSHIP",
            grossCents = config.proMonthlyPriceCents,
            commissionPercent = 100L,
            currency = "USD",
            providerHint = "GOOGLE_PLAY_BILLING",
            checkoutBaseUrl = config.checkoutBaseUrl,
            busy = busy,
            onConfirmIntent = {
                onRequestProCheckout { showProCheckout = false }
            },
            onDismiss = { showProCheckout = false }
        )
    }
}

@Composable
private fun ProfileRowItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditProfileSheet(
    initialName: String,
    initialBio: String,
    initialCountry: String,
    initialSkills: String,
    busy: Boolean,
    onSave: (String, String, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var bio by remember { mutableStateOf(initialBio) }
    var country by remember { mutableStateOf(initialCountry) }
    var skills by remember { mutableStateOf(initialSkills) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Edit Profile", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(name, { name = it }, label = { Text("Display Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(bio, { bio = it }, label = { Text("Bio") }, minLines = 3, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(country, { country = it }, label = { Text("Country / Region") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(skills, { skills = it }, label = { Text("Skills & Expertise") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = { if (name.isNotBlank()) onSave(name, bio, country, skills) },
                enabled = !busy && name.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                if (busy) CircularProgressIndicator(Modifier.size(20.dp), color = PureWhite, strokeWidth = 2.dp)
                else Text("Save Profile", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SponsorListingSheet(
    defaultLanguage: String,
    suggestedFeeCents: Long,
    busy: Boolean,
    onSubmit: (String, String, String, String, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalSolvoraStrings.current
    var businessName by remember { mutableStateOf("") }
    var tagline by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Business") }
    var language by remember { mutableStateOf(defaultLanguage) }
    var targetUrl by remember { mutableStateOf("https://") }
    var budgetNote by remember { mutableStateOf("Standard listing (${MoneyUtils.format(suggestedFeeCents, "USD")}/mo)") }
    var errorText by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(strings.sponsorBusinessCta, style = MaterialTheme.typography.titleLarge)
            Text(
                "Creator-Program-compliant business directory listing (no third-party ad tracking SDKs). Reviewed by admins before going live.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(businessName, { businessName = it; errorText = null }, label = { Text("Business / Brand Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(tagline, { tagline = it; errorText = null }, label = { Text("Short Value Proposition") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(targetUrl, { targetUrl = it; errorText = null }, label = { Text("Website URL (https://...)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(budgetNote, { budgetNote = it }, label = { Text("Package / Budget Note") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SOLVORA_CATEGORIES.take(6).forEach { cat ->
                    FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                }
            }
            if (errorText != null) Text(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            Button(
                onClick = {
                    when {
                        businessName.trim().length < 2 -> errorText = "Business name is required."
                        tagline.trim().length < 5 -> errorText = "Tagline must be at least 5 characters."
                        targetUrl.trim().length < 8 -> errorText = "Enter a valid website URL."
                        else -> onSubmit(businessName, tagline, category, language, targetUrl, budgetNote)
                    }
                },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("submit_sponsor_btn")
            ) {
                if (busy) CircularProgressIndicator(Modifier.size(20.dp), color = PureWhite, strokeWidth = 2.dp)
                else Text("Submit for Review", fontWeight = FontWeight.Bold)
            }
        }
    }
}
