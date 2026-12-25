package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.mutableLongStateOf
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
import com.example.R
import com.example.data.Consultation
import com.example.data.ExpertProfile
import com.example.data.MoneyUtils
import com.example.data.PlatformConfig
import com.example.data.SUPPORTED_CURRENCIES
import com.example.data.UiState
import com.example.localization.LocalSolvoraStrings
import com.example.ui.components.CommissionBreakdownCard
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.SolvoraAvatar
import com.example.ui.components.SolvoraHeroBanner
import com.example.ui.components.StatusPill
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SolvoraDesign

@Composable
fun ExpertsScreen(
    expertsState: UiState<List<ExpertProfile>>,
    myBookingsState: UiState<List<Consultation>>,
    incomingRequestsState: UiState<List<Consultation>>,
    config: PlatformConfig,
    currentUserId: String,
    busy: Boolean,
    onSaveExpertProfile: (String, String, String, String, String, Long, String, Boolean, () -> Unit) -> Unit,
    onRequestConsultation: (ExpertProfile, String, String, String, Long, String, () -> Unit) -> Unit,
    onUpdateConsultationStatus: (String, String) -> Unit
) {
    val strings = LocalSolvoraStrings.current
    var activeTab by rememberSaveable { mutableStateOf("DIRECTORY") }
    var showBecomeExpert by remember { mutableStateOf(false) }
    var bookingExpert by remember { mutableStateOf<ExpertProfile?>(null) }
    val myExpertProfile = (expertsState as? UiState.Success)?.data?.firstOrNull { it.userId == currentUserId }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SolvoraHeroBanner(
                imageRes = R.drawable.img_experts_banner,
                badge = "EXPERT PAYOUT ${100 - config.consultationCommissionPercent}%",
                title = strings.expertDirectoryTitle,
                subtitle = strings.expertDirectorySubtitle,
                heightDp = 164
            ) {
                Button(
                    onClick = { showBecomeExpert = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("become_expert_btn")
                ) {
                    Text(strings.becomeExpert)
                }
            }
        }

        item {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = activeTab == "DIRECTORY", onClick = { activeTab = "DIRECTORY" }, label = { Text(strings.navExperts) })
                FilterChip(selected = activeTab == "BOOKINGS", onClick = { activeTab = "BOOKINGS" }, label = { Text(strings.myBookings) })
                FilterChip(selected = activeTab == "REQUESTS", onClick = { activeTab = "REQUESTS" }, label = { Text(strings.clientRequests) })
            }
        }

        when (activeTab) {
            "DIRECTORY" -> when (expertsState) {
                is UiState.Loading -> item { Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
                is UiState.Error -> item { EmptyStatePanel(Icons.Rounded.Groups, "Couldn't load experts", expertsState.message) }
                is UiState.Success -> {
                    if (expertsState.data.isEmpty()) {
                        item {
                            EmptyStatePanel(
                                icon = Icons.Rounded.Groups,
                                title = strings.emptyExpertsTitle,
                                description = strings.emptyExpertsDesc,
                                actionLabel = strings.becomeExpert,
                                onAction = { showBecomeExpert = true }
                            )
                        }
                    } else {
                        items(expertsState.data, key = { it.userId }) { expert ->
                            ExpertCard(
                                expert = expert,
                                isSelf = expert.userId == currentUserId,
                                onBook = { bookingExpert = expert },
                                onEdit = { showBecomeExpert = true }
                            )
                        }
                    }
                }
            }
            "BOOKINGS" -> when (myBookingsState) {
                is UiState.Loading -> item { CircularProgressIndicator() }
                is UiState.Error -> item { Text(myBookingsState.message, color = MaterialTheme.colorScheme.error) }
                is UiState.Success -> {
                    if (myBookingsState.data.isEmpty()) {
                        item { EmptyStatePanel(Icons.Rounded.CalendarMonth, "No bookings yet", "Book a verified expert to schedule a consultation.") }
                    } else {
                        items(myBookingsState.data, key = { it.id }) { c ->
                            ConsultationCard(c, isExpertView = false, onStatusChange = { onUpdateConsultationStatus(c.id, it) })
                        }
                    }
                }
            }
            "REQUESTS" -> when (incomingRequestsState) {
                is UiState.Loading -> item { CircularProgressIndicator() }
                is UiState.Error -> item { Text(incomingRequestsState.message, color = MaterialTheme.colorScheme.error) }
                is UiState.Success -> {
                    if (incomingRequestsState.data.isEmpty()) {
                        item { EmptyStatePanel(Icons.Rounded.CalendarMonth, "No client requests yet", "When clients request a session with you, they appear here.") }
                    } else {
                        items(incomingRequestsState.data, key = { it.id }) { c ->
                            ConsultationCard(c, isExpertView = true, onStatusChange = { onUpdateConsultationStatus(c.id, it) })
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(72.dp)) }
    }

    if (showBecomeExpert) {
        ExpertProfileSheet(
            existing = myExpertProfile,
            busy = busy,
            onSave = { headline, bio, specs, langs, tz, rate, curr, avail ->
                onSaveExpertProfile(headline, bio, specs, langs, tz, rate, curr, avail) { showBecomeExpert = false }
            },
            onDismiss = { showBecomeExpert = false }
        )
    }

    bookingExpert?.let { expert ->
        BookConsultationSheet(
            expert = expert,
            commissionPercent = config.consultationCommissionPercent,
            busy = busy,
            onSubmit = { topic, date, slot, duration, notes ->
                onRequestConsultation(expert, topic, date, slot, duration, notes) { bookingExpert = null }
            },
            onDismiss = { bookingExpert = null }
        )
    }
}

@Composable
private fun ExpertCard(
    expert: ExpertProfile,
    isSelf: Boolean,
    onBook: () -> Unit,
    onEdit: () -> Unit
) {
    val strings = LocalSolvoraStrings.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, SolvoraDesign.colors.cardBorder)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SolvoraAvatar(expert.displayName, sizeDp = 46)
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(expert.displayName, style = MaterialTheme.typography.titleMedium)
                        if (expert.verified) {
                            Icon(Icons.Rounded.Verified, contentDescription = strings.verifiedBadge, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                        }
                    }
                    Text(expert.headline, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                    text = "${MoneyUtils.format(expert.hourlyRateCents, expert.currency)}${strings.perHour}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.Bold
                )
            }
            if (expert.bio.isNotBlank()) {
                Text(expert.bio, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                StatusPill(expert.specialties, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                StatusPill("Lang: ${expert.languages.uppercase()}", MaterialTheme.colorScheme.surfaceContainerHighest, MaterialTheme.colorScheme.onSurfaceVariant)
                if (!expert.verified) StatusPill("PENDING VERIFICATION", SolvoraDesign.colors.warningContainer, SolvoraDesign.colors.warning)
            }
            if (isSelf) {
                OutlinedButton(onClick = onEdit, modifier = Modifier.fillMaxWidth()) {
                    Text("Edit My Expert Profile")
                }
            } else {
                Button(
                    onClick = onBook,
                    modifier = Modifier.fillMaxWidth().testTag("book_expert_${expert.userId}")
                ) {
                    Text(strings.bookExpert, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun ConsultationCard(
    c: Consultation,
    isExpertView: Boolean,
    onStatusChange: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, SolvoraDesign.colors.cardBorder)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(c.topic, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                StatusPill(
                    c.status,
                    if (c.status == "COMPLETED") SolvoraDesign.colors.successContainer else MaterialTheme.colorScheme.primaryContainer,
                    if (c.status == "COMPLETED") SolvoraDesign.colors.success else MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Text(
                text = if (isExpertView) "Client: ${c.clientName}" else "Expert: ${c.expertName}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text("${c.preferredDate} • ${c.preferredSlot} • ${c.durationMinutes} min", style = MaterialTheme.typography.bodySmall)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Total: ${MoneyUtils.format(c.grossAmountCents, c.currency)}", style = MaterialTheme.typography.labelLarge)
                StatusPill(
                    c.paymentStatus,
                    if (c.paymentStatus == "VERIFIED_PAID") SolvoraDesign.colors.successContainer else SolvoraDesign.colors.warningContainer,
                    if (c.paymentStatus == "VERIFIED_PAID") SolvoraDesign.colors.success else SolvoraDesign.colors.warning
                )
            }
            if (isExpertView && c.status == "REQUESTED") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { onStatusChange("ACCEPTED") }, modifier = Modifier.weight(1f)) { Text("Accept") }
                    OutlinedButton(onClick = { onStatusChange("CANCELLED") }, modifier = Modifier.weight(1f)) { Text("Decline") }
                }
            } else if (isExpertView && c.status == "ACCEPTED") {
                Button(onClick = { onStatusChange("COMPLETED") }, modifier = Modifier.fillMaxWidth()) { Text("Mark Completed") }
            } else if (!isExpertView && c.status in listOf("REQUESTED", "ACCEPTED")) {
                OutlinedButton(onClick = { onStatusChange("CANCELLED") }, modifier = Modifier.fillMaxWidth()) { Text("Cancel Booking") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExpertProfileSheet(
    existing: ExpertProfile?,
    busy: Boolean,
    onSave: (String, String, String, String, String, Long, String, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var headline by remember(existing) { mutableStateOf(existing?.headline.orEmpty()) }
    var bio by remember(existing) { mutableStateOf(existing?.bio.orEmpty()) }
    var specialties by remember(existing) { mutableStateOf(existing?.specialties.orEmpty()) }
    var languages by remember(existing) { mutableStateOf(existing?.languages?.takeIf { it.isNotBlank() } ?: "en, sw") }
    var timezone by remember(existing) { mutableStateOf(existing?.timezone?.takeIf { it.isNotBlank() } ?: "UTC") }
    var rateText by remember(existing) { mutableStateOf(existing?.let { (it.hourlyRateCents / 100.0).toString() } ?: "40") }
    var currency by remember(existing) { mutableStateOf(existing?.currency?.takeIf { it.isNotBlank() } ?: "USD") }
    var available by remember(existing) { mutableStateOf(existing?.available ?: true) }
    var errorText by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Expert Profile Application", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(headline, { headline = it; errorText = null }, label = { Text("Professional Headline") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(specialties, { specialties = it; errorText = null }, label = { Text("Specialties (e.g., Cloud, AgriTech, Finance)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(bio, { bio = it }, label = { Text("Bio & Track Record") }, minLines = 3, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(languages, { languages = it }, label = { Text("Languages") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(timezone, { timezone = it }, label = { Text("Timezone") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    rateText,
                    { rateText = it },
                    label = { Text("Hourly Rate") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SUPPORTED_CURRENCIES.forEach { cur ->
                        FilterChip(selected = currency == cur, onClick = { currency = cur }, label = { Text(cur) })
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Available for bookings")
                Switch(checked = available, onCheckedChange = { available = it })
            }
            if (errorText != null) Text(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            Button(
                onClick = {
                    val rateCents = ((rateText.toDoubleOrNull() ?: 35.0) * 100).toLong().coerceAtLeast(500L)
                    when {
                        headline.trim().length < 3 -> errorText = "Please enter a headline."
                        specialties.trim().length < 2 -> errorText = "Please enter your specialties."
                        else -> onSave(headline, bio, specialties, languages, timezone, rateCents, currency, available)
                    }
                },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                if (busy) CircularProgressIndicator(Modifier.size(20.dp), color = PureWhite, strokeWidth = 2.dp)
                else Text("Save Expert Profile", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BookConsultationSheet(
    expert: ExpertProfile,
    commissionPercent: Long,
    busy: Boolean,
    onSubmit: (String, String, String, Long, String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalSolvoraStrings.current
    var topic by remember { mutableStateOf("") }
    var date by remember { mutableStateOf("2027-01-10") }
    var slot by remember { mutableStateOf("14:00 UTC") }
    var duration by remember { mutableLongStateOf(60L) }
    var notes by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val grossCents = ((expert.hourlyRateCents * duration) / 60L).coerceAtLeast(100L)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("${strings.bookExpert}: ${expert.displayName}", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(topic, { topic = it; errorText = null }, label = { Text("Consultation Topic") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(date, { date = it }, label = { Text("Preferred Date") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(slot, { slot = it }, label = { Text("Time Slot") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            Text("Duration", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(30L, 60L, 90L, 120L).forEach { mins ->
                    FilterChip(selected = duration == mins, onClick = { duration = mins }, label = { Text("${mins}m") })
                }
            }
            OutlinedTextField(notes, { notes = it }, label = { Text("Context / questions for the expert") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            CommissionBreakdownCard(grossCents, commissionPercent, expert.currency)
            Text(
                text = strings.checkoutPendingNotice,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (errorText != null) Text(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            Button(
                onClick = {
                    when {
                        topic.trim().length < 4 -> errorText = "Topic must be at least 4 characters."
                        date.trim().length < 4 -> errorText = "Please enter a preferred date."
                        slot.trim().length < 3 -> errorText = "Please enter a preferred time slot."
                        else -> onSubmit(topic, date, slot, duration, notes)
                    }
                },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("confirm_booking_btn")
            ) {
                if (busy) CircularProgressIndicator(Modifier.size(20.dp), color = PureWhite, strokeWidth = 2.dp)
                else Text("Request Booking (Pending Payment)", fontWeight = FontWeight.Bold)
            }
        }
    }
}
