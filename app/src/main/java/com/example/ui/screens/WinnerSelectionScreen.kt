package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.WinnerSaveResult
import com.example.domain.EqubCalculations
import com.example.domain.TicketFinancialStatus
import com.example.ui.GojeyUiState
import com.example.ui.components.SectionCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DangerSoft
import com.example.ui.theme.DarkGreen
import com.example.ui.theme.DeepForest
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.GoldSoft
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.LightGreen
import com.example.ui.theme.LightGreenSoft
import com.example.ui.tr
import java.security.SecureRandom

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WinnerSelectionScreen(
    uiState: GojeyUiState,
    onBack: () -> Unit,
    onConfirmWinner: (groupId: Long, manualTicketId: Long?, onResult: (WinnerSaveResult) -> Unit) -> Unit
) {
    BackHandler { onBack() }

    var selectedGroupId by remember(uiState.groups) {
        mutableStateOf(uiState.groups.firstOrNull { it.status == "ACTIVE" }?.id ?: uiState.groups.firstOrNull()?.id)
    }
    var groupMenuExpanded by remember { mutableStateOf(false) }
    var pendingWinnerCandidate by remember { mutableStateOf<Pair<TicketFinancialStatus, Boolean>?>(null) } // status, isManual
    var manualPickMode by remember { mutableStateOf(false) }
    var feedbackBanner by remember { mutableStateOf<String?>(null) }

    val status = selectedGroupId?.let { uiState.roundCollectionByGroupId[it] }
    val currency = tr(R.string.currency_birr)
    val winnerSavedText = tr(R.string.winner_saved_msg)
    val noEligibleText = tr(R.string.no_eligible_tickets)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBackground)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(DarkGreen)
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr(R.string.prev_step), tint = Color.White)
            }
            Text(
                text = tr(R.string.winner_title),
                style = MaterialTheme.typography.titleLarge,
                color = Color.White
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (uiState.groups.isEmpty()) {
                item {
                    SectionCard {
                        Text(tr(R.string.no_groups_empty), color = InkMuted)
                    }
                }
            } else {
                item {
                    ExposedDropdownMenuBox(
                        expanded = groupMenuExpanded,
                        onExpandedChange = { groupMenuExpanded = !groupMenuExpanded }
                    ) {
                        OutlinedTextField(
                            value = status?.group?.name.orEmpty(),
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(tr(R.string.select_group)) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = groupMenuExpanded) },
                            modifier = Modifier
                                .menuAnchor()
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = groupMenuExpanded,
                            onDismissRequest = { groupMenuExpanded = false }
                        ) {
                            uiState.groups.forEach { g ->
                                DropdownMenuItem(
                                    text = { Text(g.name) },
                                    onClick = {
                                        selectedGroupId = g.id
                                        groupMenuExpanded = false
                                        manualPickMode = false
                                        feedbackBanner = null
                                    }
                                )
                            }
                        }
                    }
                }

                if (status != null) {
                    item {
                        SectionCard {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = status.group.name,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = InkDark
                                    )
                                    StatusPill(
                                        text = tr(R.string.round_label, status.currentRound, status.group.totalRounds),
                                        containerColor = GoldSoft,
                                        contentColor = DarkGreen
                                    )
                                }
                                Text(
                                    text = tr(R.string.round_prize_label, EqubCalculations.formatMoney(status.roundPotAmount)) + " ($currency)",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = DarkGreen
                                )
                            }
                        }
                    }

                    // Mandatory Full Collection Lock Banner
                    item {
                        val isLocked = !status.isRoundFullyCollected
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (isLocked) DangerSoft else LightGreenSoft,
                                    RoundedCornerShape(16.dp)
                                )
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = if (isLocked) Icons.Filled.Lock else Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = if (isLocked) DangerRed else LightGreen,
                                modifier = Modifier.size(28.dp)
                            )
                            Text(
                                text = if (isLocked) {
                                    tr(R.string.winner_locked_msg, status.collectedTicketsCount, status.totalTickets)
                                } else {
                                    tr(R.string.winner_unlocked_msg, status.collectedTicketsCount, status.totalTickets)
                                },
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = if (isLocked) DangerRed else DarkGreen,
                                modifier = Modifier.testTag("winner_lock_banner")
                            )
                        }
                    }

                    if (feedbackBanner != null) {
                        item {
                            SectionCard {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = GoldPrimary)
                                    Text(feedbackBanner!!, style = MaterialTheme.typography.titleMedium, color = DarkGreen)
                                }
                            }
                        }
                    }

                    // Action Buttons (Locked unless 100% collected AND eligible tickets exist)
                    item {
                        val canDraw = status.isRoundFullyCollected && status.eligibleTickets.isNotEmpty()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    val eligible = status.eligibleTickets
                                    if (eligible.isEmpty()) {
                                        feedbackBanner = noEligibleText
                                    } else {
                                        val picked = eligible[SecureRandom().nextInt(eligible.size)]
                                        pendingWinnerCandidate = picked to false
                                    }
                                },
                                enabled = canDraw,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .testTag("random_winner_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = GoldPrimary,
                                    contentColor = DeepForest
                                ),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Filled.Casino, contentDescription = null, modifier = Modifier.size(20.dp))
                                Text(" ${tr(R.string.random_winner_btn)}", fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = { manualPickMode = !manualPickMode },
                                enabled = canDraw,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .testTag("manual_winner_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Filled.TouchApp, contentDescription = null, modifier = Modifier.size(20.dp))
                                Text(" ${tr(R.string.manual_winner_btn)}")
                            }
                        }
                    }

                    // Unpaid tickets list when locked
                    if (!status.isRoundFullyCollected && status.unpaidTickets.isNotEmpty()) {
                        item {
                            Text(
                                text = tr(R.string.unpaid_tickets_header, status.unpaidTickets.size),
                                style = MaterialTheme.typography.titleMedium,
                                color = DangerRed
                            )
                        }
                        items(status.unpaidTickets, key = { "unpaid_${it.ticket.id}" }) { ts ->
                            SectionCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(ts.member.fullName, style = MaterialTheme.typography.titleMedium, color = InkDark)
                                        Text("${ts.ticket.ticketNumber} • ${ts.member.phoneNumber}", style = MaterialTheme.typography.bodyMedium, color = InkMuted)
                                    }
                                    StatusPill(
                                        text = "${EqubCalculations.formatMoney(ts.owedAmount)} $currency",
                                        containerColor = DangerSoft,
                                        contentColor = DangerRed
                                    )
                                }
                            }
                        }
                    }

                    // Eligible tickets list
                    item {
                        Text(
                            text = tr(R.string.eligible_tickets_header, status.eligibleTickets.size),
                            style = MaterialTheme.typography.titleMedium,
                            color = DarkGreen
                        )
                    }
                    if (status.eligibleTickets.isEmpty()) {
                        item {
                            SectionCard {
                                Text(tr(R.string.no_eligible_tickets), color = InkMuted)
                            }
                        }
                    } else {
                        items(status.eligibleTickets, key = { "elig_${it.ticket.id}" }) { ts ->
                            SectionCard(
                                onClick = if (status.isRoundFullyCollected && manualPickMode) {
                                    { pendingWinnerCandidate = ts to true }
                                } else null
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(ts.member.fullName, style = MaterialTheme.typography.titleMedium, color = InkDark)
                                        Text(ts.ticket.ticketNumber, style = MaterialTheme.typography.bodyMedium, color = InkMuted)
                                    }
                                    if (status.isRoundFullyCollected && manualPickMode) {
                                        StatusPill(
                                            text = tr(R.string.manual_winner_btn),
                                            containerColor = GoldSoft,
                                            contentColor = DarkGreen
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingWinnerCandidate?.let { (candidate, isManual) ->
        val gid = selectedGroupId ?: return@let
        val pot = status?.roundPotAmount ?: 0.0
        val round = status?.currentRound ?: 1
        val lockedText = tr(R.string.winner_locked_msg, status?.collectedTicketsCount ?: 0, status?.totalTickets ?: 0)
        AlertDialog(
            onDismissRequest = { pendingWinnerCandidate = null },
            title = { Text(tr(R.string.confirm_winner_title)) },
            text = {
                Text(
                    tr(
                        R.string.confirm_winner_msg,
                        round,
                        candidate.member.fullName,
                        candidate.ticket.ticketNumber,
                        EqubCalculations.formatMoney(pot)
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingWinnerCandidate = null
                        onConfirmWinner(gid, if (isManual) candidate.ticket.id else null) { res ->
                            feedbackBanner = when (res) {
                                is WinnerSaveResult.Success -> winnerSavedText
                                is WinnerSaveResult.RoundLocked -> lockedText
                                WinnerSaveResult.NoEligibleTickets -> noEligibleText
                                is WinnerSaveResult.Error -> res.message
                            }
                            manualPickMode = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = DeepForest)
                ) {
                    Text(tr(R.string.save_btn), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingWinnerCandidate = null }) {
                    Text(tr(R.string.cancel_btn))
                }
            }
        )
    }
}
