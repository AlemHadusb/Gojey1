package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.example.domain.EqubCalculations
import com.example.domain.EtDate
import com.example.ui.GojeyUiState
import com.example.ui.components.EthiopianDateInputCard
import com.example.ui.components.SectionCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DangerSoft
import com.example.ui.theme.DarkGreen
import com.example.ui.theme.DeepForest
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.LightGreenSoft
import com.example.ui.tr

@Composable
fun MembersScreen(
    uiState: GojeyUiState,
    openAddImmediately: Boolean = false,
    onConsumeQuickAdd: () -> Unit = {},
    onRegisterMember: (
        groupId: Long,
        fullName: String,
        phoneNumber: String,
        shareCount: Int,
        regEtDate: EtDate,
        address: String,
        guarantorName: String,
        guarantorPhone: String,
        notes: String,
        onComplete: (Long) -> Unit
    ) -> Unit
) {
    var showForm by remember(openAddImmediately) {
        if (openAddImmediately) onConsumeQuickAdd()
        mutableStateOf(openAddImmediately)
    }
    var searchQuery by remember { mutableStateOf("") }
    var selectedGroupFilter by remember { mutableStateOf<Long?>(null) }

    if (showForm) {
        BackHandler { showForm = false }
        MemberRegistrationForm(
            uiState = uiState,
            onCancel = { showForm = false },
            onSave = { groupId, name, phone, shares, date, addr, gName, gPhone, notes ->
                onRegisterMember(groupId, name, phone, shares, date, addr, gName, gPhone, notes) {
                    showForm = false
                }
            }
        )
        return
    }

    val filtered = remember(uiState.memberSummaries, searchQuery, selectedGroupFilter) {
        uiState.memberSummaries.filter { s ->
            val matchesGroup = selectedGroupFilter == null || s.group.id == selectedGroupFilter
            val q = searchQuery.trim()
            val matchesQuery = q.isBlank() ||
                s.member.fullName.contains(q, ignoreCase = true) ||
                s.member.phoneNumber.contains(q, ignoreCase = true) ||
                s.ticketStatuses.any { it.ticket.ticketNumber.contains(q, ignoreCase = true) }
            matchesGroup && matchesQuery
        }
    }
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
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = tr(R.string.members_title),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )
            Button(
                onClick = { showForm = true },
                modifier = Modifier.testTag("add_member_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = GoldPrimary,
                    contentColor = DeepForest
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Text(
                    text = tr(R.string.add_member),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(tr(R.string.search_members_hint)) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .testTag("members_search_input"),
            shape = RoundedCornerShape(14.dp)
        )

        if (uiState.groups.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedGroupFilter == null,
                        onClick = { selectedGroupFilter = null },
                        label = { Text(tr(R.string.filter_all)) }
                    )
                }
                items(uiState.groups, key = { it.id }) { g ->
                    FilterChip(
                        selected = selectedGroupFilter == g.id,
                        onClick = { selectedGroupFilter = g.id },
                        label = { Text(g.name) }
                    )
                }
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
                            Icon(Icons.Filled.People, contentDescription = null, tint = InkMuted, modifier = Modifier.size(44.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = tr(R.string.no_members_empty),
                                style = MaterialTheme.typography.bodyLarge,
                                color = InkMuted
                            )
                        }
                    }
                }
            } else {
                items(filtered, key = { it.member.id }) { summary ->
                    val m = summary.member
                    val regDateStr = EtDate(m.regEtYear, m.regEtMonth, m.regEtDay).formatNumeric()
                    val ticketStr = summary.ticketStatuses.joinToString(", ") { it.ticket.ticketNumber }
                    val hasDebt = summary.totalOwedAmount > 0.01

                    SectionCard {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = m.fullName,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = InkDark,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                StatusPill(
                                    text = if (hasDebt) {
                                        if (summary.group.frequency == "DAILY") {
                                            tr(R.string.unpaid_days_badge, summary.totalUnpaidPeriods)
                                        } else {
                                            tr(R.string.unpaid_periods_badge, summary.totalUnpaidPeriods)
                                        }
                                    } else {
                                        tr(R.string.settled_badge)
                                    },
                                    containerColor = if (hasDebt) DangerSoft else LightGreenSoft,
                                    contentColor = if (hasDebt) DangerRed else DarkGreen
                                )
                            }
                            Text(
                                text = "${summary.group.name} • ${m.phoneNumber} • $regDateStr",
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkMuted
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = tr(R.string.tickets_list_label, ticketStr),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = DarkGreen,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = tr(R.string.debt_amount_label, EqubCalculations.formatMoney(summary.totalOwedAmount)) +
                                        " ($currency)",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (hasDebt) DangerRed else DarkGreen
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MemberRegistrationForm(
    uiState: GojeyUiState,
    onCancel: () -> Unit,
    onSave: (Long, String, String, Int, EtDate, String, String, String, String) -> Unit
) {
    var selectedGroupId by remember { mutableStateOf(uiState.groups.firstOrNull()?.id) }
    var groupMenuExpanded by remember { mutableStateOf(false) }
    var fullName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var shareCountText by remember { mutableStateOf("1") }
    var regDate by remember { mutableStateOf(uiState.currentEtDate) }

    var showOptional by remember { mutableStateOf(false) }
    var address by remember { mutableStateOf("") }
    var guarantorName by remember { mutableStateOf("") }
    var guarantorPhone by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var errorRes by remember { mutableStateOf<Int?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    val selectedGroup = uiState.groups.firstOrNull { it.id == selectedGroupId }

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
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr(R.string.cancel_btn), tint = Color.White)
            }
            Text(
                text = tr(R.string.add_member),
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
            if (uiState.groups.isEmpty()) {
                SectionCard {
                    Text(
                        text = tr(R.string.create_group_first),
                        style = MaterialTheme.typography.bodyLarge,
                        color = DangerRed
                    )
                }
            } else {
                ExposedDropdownMenuBox(
                    expanded = groupMenuExpanded,
                    onExpandedChange = { groupMenuExpanded = !groupMenuExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedGroup?.name.orEmpty(),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(tr(R.string.select_group)) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = groupMenuExpanded) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                            .testTag("member_group_dropdown")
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
                                }
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = fullName,
                onValueChange = { fullName = it; errorRes = null },
                label = { Text(tr(R.string.full_name)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("member_name_input")
            )

            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it.filter { c -> c.isDigit() || c == '+' }; errorRes = null },
                label = { Text(tr(R.string.phone_number)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("member_phone_input")
            )

            OutlinedTextField(
                value = shareCountText,
                onValueChange = { shareCountText = it.filter { c -> c.isDigit() }.take(2); errorRes = null },
                label = { Text(tr(R.string.share_count)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("member_shares_input")
            )

            EthiopianDateInputCard(
                label = tr(R.string.reg_et_date),
                date = regDate,
                onDateChanged = { regDate = it }
            )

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
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedTextField(
                                value = address,
                                onValueChange = { address = it },
                                label = { Text(tr(R.string.address_label)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = guarantorName,
                                onValueChange = { guarantorName = it },
                                label = { Text(tr(R.string.guarantor_name)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = guarantorPhone,
                                onValueChange = { guarantorPhone = it.filter { c -> c.isDigit() || c == '+' } },
                                label = { Text(tr(R.string.guarantor_phone)) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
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
                        val gid = selectedGroupId
                        val shares = shareCountText.toIntOrNull() ?: 0
                        when {
                            gid == null -> errorRes = R.string.create_group_first
                            fullName.isBlank() || phone.isBlank() -> errorRes = R.string.validation_required
                            shares <= 0 -> errorRes = R.string.validation_positive_number
                            else -> {
                                isSaving = true
                                onSave(gid, fullName, phone, shares, regDate, address, guarantorName, guarantorPhone, notes)
                            }
                        }
                    },
                    enabled = !isSaving && uiState.groups.isNotEmpty(),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("save_member_button"),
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
