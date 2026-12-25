package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.Answer
import com.example.data.Problem
import com.example.data.UiState
import com.example.localization.LocalSolvoraStrings
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.SolvoraAvatar
import com.example.ui.components.StatusPill
import com.example.ui.theme.SolvoraDesign

@Composable
fun ProblemDetailScreen(
    problem: Problem,
    answersState: UiState<List<Answer>>,
    currentUserId: String,
    busy: Boolean,
    onBack: () -> Unit,
    onMarkSolved: () -> Unit,
    onUpvoteProblem: () -> Unit,
    onSubmitAnswer: (String, () -> Unit) -> Unit,
    onMarkHelpful: (String) -> Unit,
    onAcceptAnswer: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalSolvoraStrings.current
    var answerText by remember { mutableStateOf("") }
    val isAuthor = problem.authorId == currentUserId

    Column(modifier = Modifier.fillMaxSize()) {
        // Header bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("problem_detail_back")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text(
                    text = problem.category,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                StatusPill(
                    label = if (problem.status == "SOLVED") strings.solvedBadge else strings.openBadge,
                    containerColor = if (problem.status == "SOLVED") SolvoraDesign.colors.successContainer else MaterialTheme.colorScheme.primaryContainer,
                    contentColor = if (problem.status == "SOLVED") SolvoraDesign.colors.success else MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(Modifier.width(8.dp))
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "problem_body") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, SolvoraDesign.colors.cardBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SolvoraAvatar(problem.authorName, sizeDp = 40)
                            Column {
                                Text(problem.authorName, style = MaterialTheme.typography.titleSmall)
                                Text("${problem.language.uppercase()} • ${problem.urgency}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Text(problem.title, style = MaterialTheme.typography.headlineSmall)
                        Text(problem.description, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f))
                        if (problem.bountyNote.isNotBlank()) {
                            StatusPill(
                                label = "Note: ${problem.bountyNote}",
                                containerColor = SolvoraDesign.colors.warningContainer,
                                contentColor = SolvoraDesign.colors.warning
                            )
                        }
                        HorizontalDivider(color = SolvoraDesign.colors.cardBorder)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(onClick = onUpvoteProblem) {
                                Icon(Icons.Rounded.ThumbUp, contentDescription = strings.helpful, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("${strings.helpful} (${problem.upvotesCount})")
                            }
                            if (isAuthor && problem.status != "SOLVED") {
                                OutlinedButton(
                                    onClick = onMarkSolved,
                                    modifier = Modifier.testTag("mark_problem_solved_btn")
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.markSolved)
                                }
                            }
                        }
                    }
                }
            }

            item(key = "answers_header") {
                Text(
                    text = "${strings.solutionsCount} (${problem.answersCount})",
                    style = MaterialTheme.typography.titleLarge
                )
            }

            when (answersState) {
                is UiState.Loading -> item {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> item {
                    Text(answersState.message, color = MaterialTheme.colorScheme.error)
                }
                is UiState.Success -> {
                    if (answersState.data.isEmpty()) {
                        item {
                            EmptyStatePanel(
                                icon = Icons.Rounded.Forum,
                                title = "No solutions yet",
                                description = "Share your practical advice below to help solve this challenge."
                            )
                        }
                    } else {
                        items(answersState.data, key = { it.id }) { answer ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (answer.accepted) SolvoraDesign.colors.successContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(
                                    1.dp,
                                    if (answer.accepted) SolvoraDesign.colors.success else SolvoraDesign.colors.cardBorder
                                )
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
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            SolvoraAvatar(answer.authorName, sizeDp = 30)
                                            Text(answer.authorName, style = MaterialTheme.typography.labelLarge)
                                        }
                                        if (answer.accepted) {
                                            StatusPill(
                                                label = "ACCEPTED",
                                                containerColor = SolvoraDesign.colors.successContainer,
                                                contentColor = SolvoraDesign.colors.success,
                                                icon = Icons.Rounded.CheckCircle
                                            )
                                        }
                                    }
                                    Text(answer.body, style = MaterialTheme.typography.bodyMedium)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        TextButton(onClick = { onMarkHelpful(answer.id) }) {
                                            Icon(Icons.Rounded.ThumbUp, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("${strings.helpful} (${answer.helpfulCount})")
                                        }
                                        if (isAuthor && !answer.accepted) {
                                            TextButton(
                                                onClick = { onAcceptAnswer(answer.id) },
                                                modifier = Modifier.testTag("accept_answer_${answer.id}")
                                            ) {
                                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(15.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Accept")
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

        // Composer footer
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            tonalElevation = 4.dp,
            border = BorderStroke(1.dp, SolvoraDesign.colors.cardBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = answerText,
                    onValueChange = { answerText = it },
                    placeholder = { Text(strings.submitSolution) },
                    modifier = Modifier.weight(1f).testTag("answer_input"),
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp)
                )
                Button(
                    onClick = {
                        if (answerText.trim().length >= 5) {
                            onSubmitAnswer(answerText) { answerText = "" }
                        }
                    },
                    enabled = !busy && answerText.trim().length >= 5,
                    modifier = Modifier.height(52.dp).testTag("submit_answer_btn"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = strings.submitSolution, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}
