package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.SolvoraNotification
import com.example.data.UiState
import com.example.localization.LocalSolvoraStrings
import com.example.ui.components.EmptyStatePanel
import com.example.ui.theme.SolvoraDesign

@Composable
fun NotificationsScreen(
    notificationsState: UiState<List<SolvoraNotification>>,
    onBack: () -> Unit,
    onMarkRead: (String) -> Unit,
    onMarkAllRead: (List<String>) -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalSolvoraStrings.current
    val unreadIds = (notificationsState as? UiState.Success)?.data
        ?.filter { !it.read }?.map { it.id }.orEmpty()

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("notifications_back")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text(strings.notificationsTitle, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                if (unreadIds.isNotEmpty()) {
                    TextButton(
                        onClick = { onMarkAllRead(unreadIds) },
                        modifier = Modifier.testTag("mark_all_read_btn")
                    ) {
                        Text(strings.markAllRead)
                    }
                }
            }
        }

        when (notificationsState) {
            is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            is UiState.Error -> Box(Modifier.fillMaxSize().padding(16.dp)) {
                EmptyStatePanel(Icons.Rounded.Notifications, "Unable to load notifications", notificationsState.message)
            }
            is UiState.Success -> {
                if (notificationsState.data.isEmpty()) {
                    Box(Modifier.fillMaxSize().padding(16.dp)) {
                        EmptyStatePanel(Icons.Rounded.Notifications, strings.notificationsTitle, strings.emptyNotifications)
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(notificationsState.data, key = { it.id }) { notif ->
                            val icon = when (notif.type) {
                                "ANSWER" -> Icons.Rounded.Forum
                                "REVIEW" -> Icons.Rounded.RateReview
                                "CONSULTATION" -> Icons.Rounded.Schedule
                                "PAYMENT" -> Icons.Rounded.Payments
                                else -> Icons.Rounded.Notifications
                            }
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { if (!notif.read) onMarkRead(notif.id) },
                                shape = RoundedCornerShape(16.dp),
                                color = if (notif.read) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                                border = BorderStroke(
                                    1.dp,
                                    if (notif.read) SolvoraDesign.colors.cardBorder else MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(40.dp)) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            notif.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = if (notif.read) FontWeight.Medium else FontWeight.Bold
                                        )
                                        Text(notif.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (notif.read) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = "Read", tint = SolvoraDesign.colors.success, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
