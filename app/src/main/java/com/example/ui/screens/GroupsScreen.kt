package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.db.EqubGroupEntity
import com.example.domain.EqubCalculations
import com.example.domain.EtDate
import com.example.ui.GojeyUiState
import com.example.ui.components.EthiopianDateInputCard
import com.example.ui.components.SectionCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.DarkGreen
import com.example.ui.theme.DeepForest
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.GoldSoft
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.LightGreen
import com.example.ui.theme.LightGreenSoft
import com.example.ui.tr

private sealed class GroupViewMode {
    data object List : GroupViewMode()
    data class Form(val editingGroup: EqubGroupEntity? = null) : GroupViewMode()
    data class Detail(val groupId: Long) : GroupViewMode()
}

@Composable
fun GroupsScreen(
    uiState: GojeyUiState,
    onSaveGroup: (
        existingId: Long?,
        name: String,
        amountPerShare: Double,
        frequency: String,
        totalRounds: Int,
        startEtDate: EtDate,
        notes: String,
        onComplete: (Long) -> Unit
    ) -> Unit
) {
    var mode by remember { mutableStateOf<GroupViewMode>(GroupViewMode.List) }
    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("ALL") }

    when (val current = mode) {
        GroupViewMode.List -> {
            val filtered = remember(uiState.groupSummaries, searchQuery, statusFilter) {
                uiState.groupSummaries.filter { s ->
                    val matchesQuery = searchQuery.isBlank() ||
                        s.group.name.contains(searchQuery, ignoreCase = true)
                    val matchesStatus = statusFilter == "ALL" || s.group.status == statusFilter
                    matchesQuery && matchesStatus
                }
            }
            val currency = tr(R.string.currency_birr)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CreamBackground)
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(DarkGreen)
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tr(R.string.groups_title),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Button(
                        onClick = { mode = GroupViewMode.Form(null) },
                        modifier = Modifier.testTag("add_group_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GoldPrimary,
                            contentColor = DeepForest
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(
                            text = tr(R.string.add_group),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(tr(R.string.search_groups_hint)) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .testTag("groups_search_input"),
                    shape = RoundedCornerShape(14.dp)
                )

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val filters = listOf(
                        "ALL" to R.string.filter_all,
                        "ACTIVE" to R.string.status_active,
                        "COMPLETED" to R.string.status_completed,
                        "PAUSED" to R.string.status_paused
                    )
                    items(filters) { (key, labelRes) ->
                        FilterChip(
                            selected = statusFilter == key,
                            onClick = { statusFilter = key },
                            label = { Text(tr(labelRes)) }
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (filtered.isEmpty()) {
                        item {
                            SectionCard {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Groups,
                                        contentDescription = null,
                                        tint = InkMuted,
                                        modifier = Modifier.size(44.dp)
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = tr(R.string.no_groups_empty),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = InkMuted
                                    )
                                }
                            }
                        }
                    } else {
                        items(filtered, key = { it.group.id }) { summary ->
                            val g = summary.group
                            val freqText = when (g.frequency) {
                                "WEEKLY" -> tr(R.string.freq_weekly)
                                "MONTHLY" -> tr(R.string.freq_monthly)
                                else -> tr(R.string.freq_daily)
                            }
                            val statusText = when (g.status) {
                                "COMPLETED" -> tr(R.string.status_completed)
                                "PAUSED" -> tr(R.string.status_paused)
                                else -> tr(R.string.status_active)
                            }
                            SectionCard(onClick = { mode = GroupViewMode.Detail(g.id) }) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = g.name,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = InkDark,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        StatusPill(
                                            text = statusText,
                                            containerColor = if (g.status == "ACTIVE") LightGreenSoft else GoldSoft,
                                            contentColor = DarkGreen
                                        )
                                    }
                                    Text(
                                        text = "${EqubCalculations.formatMoney(g.amountPerShare)} $currency • $freqText • ${tr(R.string.round_label, g.currentRound, g.totalRounds)}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = InkMuted
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${tr(R.string.members_count_label, summary.memberCount)} • ${tr(R.string.tickets_count_label, summary.ticketCount)}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = DarkGreen
                                        )
                                        Text(
                                            text = "${EqubCalculations.formatMoney(summary.totalCollected)} $currency",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = DarkGreen
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        is GroupViewMode.Form -> {
            BackHandler { mode = GroupViewMode.List }
            GroupFormView(
                uiState = uiState,
                existingGroup = current.editingGroup,
                onCancel = { mode = GroupViewMode.List },
                onSave = { name, amount, freq, rounds, startDate, notes ->
                    onSaveGroup(
                        current.editingGroup?.id,
                        name,
                        amount,
                        freq,
                        rounds,
                        startDate,
                        notes
                    ) { savedId ->
                        mode = GroupViewMode.Detail(savedId)
                    }
                }
            )
        }

        is GroupViewMode.Detail -> {
            BackHandler { mode = GroupViewMode.List }
            GroupDetailView(
                uiState = uiState,
                groupId = current.groupId,
                onBack = { mode = GroupViewMode.List },
                onEdit = { grp -> mode = GroupViewMode.Form(grp) }
            )
        }
    }
}

@Composable
private fun GroupFormView(
    uiState: GojeyUiState,
    existingGroup: EqubGroupEntity?,
    onCancel: () -> Unit,
    onSave: (String, Double, String, Int, EtDate, String) -> Unit
) {
    var name by remember { mutableStateOf(existingGroup?.name.orEmpty()) }
    var amountText by remember {
        mutableStateOf(
            existingGroup?.amountPerShare?.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() }
                .orEmpty()
        )
    }
    var frequency by remember { mutableStateOf(existingGroup?.frequency ?: "DAILY") }
    var roundsText by remember { mutableStateOf(existingGroup?.totalRounds?.toString() ?: "30") }
    var startDate by remember {
        mutableStateOf(
            if (existingGroup != null) {
                EtDate(existingGroup.startEtYear, existingGroup.startEtMonth, existingGroup.startEtDay)
            } else {
                uiState.currentEtDate
            }
        )
    }
    var notes by remember { mutableStateOf(existingGroup?.notes.orEmpty()) }
    var showOptional by remember { mutableStateOf(existingGroup?.notes?.isNotBlank() == true) }
    var errorRes by remember { mutableStateOf<Int?>(null) }
    var isSaving by remember { mutableStateOf(false) }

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
            IconButton(onClick = onCancel) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = tr(R.string.cancel_btn),
                    tint = Color.White
                )
            }
            Text(
                text = if (existingGroup == null) tr(R.string.add_group) else tr(R.string.edit_group),
                style = MaterialTheme.typography.titleLarge,
                color = Color.White
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it; errorRes = null },
                label = { Text(tr(R.string.group_name)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("group_name_input")
            )

            OutlinedTextField(
                value = amountText,
                onValueChange = { raw ->
                    amountText = raw.filter { it.isDigit() || it == '.' }
                    errorRes = null
                },
                label = { Text(tr(R.string.amount_per_share)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("group_amount_input")
            )

            Text(
                text = tr(R.string.frequency),
                style = MaterialTheme.typography.labelLarge,
                color = InkDark
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "DAILY" to R.string.freq_daily,
                    "WEEKLY" to R.string.freq_weekly,
                    "MONTHLY" to R.string.freq_monthly
                ).forEach { (freqKey, labelRes) ->
                    FilterChip(
                        selected = frequency == freqKey,
                        onClick = { frequency = freqKey },
                        label = { Text(tr(labelRes)) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            OutlinedTextField(
                value = roundsText,
                onValueChange = { raw ->
                    roundsText = raw.filter { it.isDigit() }
                    errorRes = null
                },
                label = { Text(tr(R.string.total_rounds)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("group_rounds_input")
            )

            EthiopianDateInputCard(
                label = tr(R.string.start_et_date),
                date = startDate,
                onDateChanged = { startDate = it }
            )

            // Expandable Optional Info
            SectionCard(onClick = { showOptional = !showOptional }) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = tr(R.string.optional_more_info),
                            style = MaterialTheme.typography.titleMedium,
                            color = DarkGreen
                        )
                        Icon(
                            imageVector = if (showOptional) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = null,
                            tint = DarkGreen
                        )
                    }
                    AnimatedVisibility(visible = showOptional) {
                        Column {
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(
                                value = notes,
                                onValueChange = { notes = it },
                                label = { Text(tr(R.string.notes_label)) },
                                minLines = 2,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            if (errorRes != null) {
                Text(
                    text = tr(errorRes!!),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(tr(R.string.cancel_btn))
                }
                Button(
                    onClick = {
                        if (isSaving) return@Button
                        val amount = amountText.toDoubleOrNull() ?: 0.0
                        val rounds = roundsText.toIntOrNull() ?: 0
                        when {
                            name.isBlank() -> errorRes = R.string.validation_required
                            amount <= 0.0 || rounds <= 0 -> errorRes = R.string.validation_positive_number
                            else -> {
                                isSaving = true
                                onSave(name, amount, frequency, rounds, startDate, notes)
                            }
                        }
                    },
                    enabled = !isSaving,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("save_group_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldPrimary,
                        contentColor = DeepForest
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text = tr(R.string.save_btn),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

@Composable
private fun GroupDetailView(
    uiState: GojeyUiState,
    groupId: Long,
    onBack: () -> Unit,
    onEdit: (EqubGroupEntity) -> Unit
) {
    val summary = uiState.groupSummaries.firstOrNull { it.group.id == groupId } ?: return
    val group = summary.group
    val roundStatus = uiState.roundCollectionByGroupId[groupId]
    val groupMembers = uiState.memberSummaries.filter { it.group.id == groupId }
    val currency = tr(R.string.currency_birr)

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
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = tr(R.string.prev_step),
                        tint = Color.White
                    )
                }
                Text(
                    text = group.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = { onEdit(group) }) {
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = tr(R.string.edit_btn),
                    tint = GoldPrimary
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = tr(R.string.round_label, group.currentRound, group.totalRounds),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = DarkGreen
                        )
                        Text(
                            text = "${tr(R.string.amount_per_share)}: ${EqubCalculations.formatMoney(group.amountPerShare)} $currency",
                            style = MaterialTheme.typography.bodyLarge,
                            color = InkDark
                        )
                        Text(
                            text = "${tr(R.string.start_et_date)}: ${EtDate(group.startEtYear, group.startEtMonth, group.startEtDay).formatNumeric()}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkMuted
                        )
                        if (roundStatus != null && roundStatus.totalTickets > 0) {
                            val progress = roundStatus.collectedTicketsCount.toFloat() / roundStatus.totalTickets.toFloat()
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp),
                                color = LightGreen
                            )
                            Text(
                                text = "${roundStatus.collectedTicketsCount}/${roundStatus.totalTickets} ${tr(R.string.tickets_count_label, roundStatus.totalTickets)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = DarkGreen
                            )
                        }
                    }
                }
            }

            items(groupMembers, key = { it.member.id }) { mSummary ->
                SectionCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = mSummary.member.fullName,
                                style = MaterialTheme.typography.titleMedium,
                                color = InkDark
                            )
                            Text(
                                text = mSummary.ticketStatuses.joinToString(", ") { it.ticket.ticketNumber },
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkMuted
                            )
                        }
                        Text(
                            text = "${EqubCalculations.formatMoney(mSummary.totalOwedAmount)} $currency",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (mSummary.totalOwedAmount > 0) MaterialTheme.colorScheme.error else DarkGreen
                        )
                    }
                }
            }
        }
    }
}
