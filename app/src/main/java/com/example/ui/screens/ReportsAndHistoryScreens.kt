package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TableView
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.EqubCalculations
import com.example.domain.EtDate
import com.example.export.ReportExporter
import com.example.ui.GojeyUiState
import com.example.ui.components.SectionCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DarkGreen
import com.example.ui.theme.GoldSoft
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.LightGreenSoft
import com.example.ui.tr

@Composable
fun HistoryScreen(
    uiState: GojeyUiState,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    var selectedTab by remember { mutableIntStateOf(0) }
    val groupsById = uiState.groups.associateBy { it.id }
    val membersById = uiState.members.associateBy { it.id }
    val ticketsById = uiState.tickets.associateBy { it.id }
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
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr(R.string.prev_step), tint = Color.White)
            }
            Text(tr(R.string.history_title), style = MaterialTheme.typography.titleLarge, color = Color.White)
        }

        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text(tr(R.string.tab_payments_history)) })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text(tr(R.string.tab_winners_history)) })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text(tr(R.string.tab_audit_log)) })
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    if (uiState.payments.isEmpty()) {
                        item { SectionCard { Text(tr(R.string.no_recent_payments), color = InkMuted) } }
                    } else {
                        items(uiState.payments, key = { it.id }) { p ->
                            val dateStr = EtDate(p.etYear, p.etMonth, p.etDay).formatNumeric()
                            SectionCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(membersById[p.memberId]?.fullName ?: "-", style = MaterialTheme.typography.titleMedium, color = InkDark)
                                        Text(
                                            "${groupsById[p.groupId]?.name ?: "-"} • ${ticketsById[p.ticketId]?.ticketNumber ?: "-"} • ${p.receiptNumber}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = InkMuted
                                        )
                                        Text("$dateStr • ${p.etTimeFormatted}", style = MaterialTheme.typography.labelMedium, color = InkMuted)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("${EqubCalculations.formatMoney(p.amount)} $currency", fontWeight = FontWeight.Bold, color = DarkGreen)
                                        StatusPill(p.method, LightGreenSoft, DarkGreen)
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    if (uiState.winners.isEmpty()) {
                        item { SectionCard { Text("-", color = InkMuted) } }
                    } else {
                        items(uiState.winners, key = { it.id }) { w ->
                            val dateStr = EtDate(w.etYear, w.etMonth, w.etDay).formatNumeric()
                            SectionCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(membersById[w.memberId]?.fullName ?: "-", style = MaterialTheme.typography.titleMedium, color = InkDark)
                                        Text(
                                            "${groupsById[w.groupId]?.name ?: "-"} • ${ticketsById[w.ticketId]?.ticketNumber ?: "-"} • R${w.roundNumber}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = InkMuted
                                        )
                                        Text("$dateStr • ${w.etTimeFormatted}", style = MaterialTheme.typography.labelMedium, color = InkMuted)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("${EqubCalculations.formatMoney(w.payoutAmount)} $currency", fontWeight = FontWeight.Bold, color = DarkGreen)
                                        StatusPill(w.selectionMethod, GoldSoft, DarkGreen)
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    items(uiState.auditLogs, key = { it.id }) { log ->
                        SectionCard {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(log.action, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = DarkGreen)
                                    Text("${log.etDateFormatted} ${log.etTimeFormatted}", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                                }
                                Text(log.details, style = MaterialTheme.typography.bodyMedium, color = InkDark)
                            }
                        }
                    }
                }
            }
        }
    }
}

enum class ReportType(val titleRes: Int) {
    GROUP_FINANCIAL(R.string.report_group_financial),
    MEMBER_PAYMENT(R.string.report_member_payments),
    OUTSTANDING_ARREARS(R.string.report_outstanding_arrears),
    PAYMENT_HISTORY(R.string.report_payment_history),
    WINNER_HISTORY(R.string.report_winner_history),
    GENERAL_SUMMARY(R.string.report_general_summary)
}

@Composable
fun ReportsScreen(
    uiState: GojeyUiState,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    var selectedReport by remember { mutableStateOf(ReportType.GROUP_FINANCIAL) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedGroupFilter by remember { mutableStateOf<Long?>(null) }
    var exportStatus by remember { mutableStateOf<String?>(null) }

    val groupsById = uiState.groups.associateBy { it.id }
    val membersById = uiState.members.associateBy { it.id }
    val ticketsById = uiState.tickets.associateBy { it.id }

    val reportTitle = tr(selectedReport.titleRes)
    val exportOkMsg = tr(R.string.export_success)
    val exportFailMsg = tr(R.string.export_failed)

    val (headers, rows) = remember(selectedReport, uiState, searchQuery, selectedGroupFilter) {
        buildReportTable(
            type = selectedReport,
            uiState = uiState,
            groupsById = groupsById,
            membersById = membersById,
            ticketsById = ticketsById,
            searchQuery = searchQuery.trim(),
            groupIdFilter = selectedGroupFilter
        )
    }

    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            val doc = ReportExporter.buildReportPdfDocument(
                context = context,
                title = reportTitle,
                subtitle = "${uiState.currentEtDate.formatNumeric()} • ${uiState.currentEtTime}",
                headers = headers,
                rows = rows
            )
            val ok = ReportExporter.exportPdfToUri(uri, context, doc)
            exportStatus = if (ok) exportOkMsg else exportFailMsg
        }
    }

    val excelLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            val ok = ReportExporter.exportExcelCsv(context, uri, reportTitle, headers, rows)
            exportStatus = if (ok) exportOkMsg else exportFailMsg
        }
    }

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
            Text(tr(R.string.reports_title), style = MaterialTheme.typography.titleLarge, color = Color.White)
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(ReportType.entries) { rt ->
                FilterChip(
                    selected = selectedReport == rt,
                    onClick = { selectedReport = rt; exportStatus = null },
                    label = { Text(tr(rt.titleRes)) },
                    modifier = Modifier.testTag("report_chip_${rt.name}")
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
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(14.dp)
        )

        if (uiState.groups.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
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

        // Export / Print Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { pdfLauncher.launch("gojey_${selectedReport.name.lowercase()}.pdf") },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                Text(" PDF")
            }
            OutlinedButton(
                onClick = { excelLauncher.launch("gojey_${selectedReport.name.lowercase()}.csv") },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Filled.TableView, contentDescription = null, modifier = Modifier.size(16.dp))
                Text(" Excel")
            }
            OutlinedButton(
                onClick = {
                    ReportExporter.printPdfDocument(context, reportTitle) {
                        ReportExporter.buildReportPdfDocument(
                            context = context,
                            title = reportTitle,
                            subtitle = "${uiState.currentEtDate.formatNumeric()} • ${uiState.currentEtTime}",
                            headers = headers,
                            rows = rows
                        )
                    }
                },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                Text(" ${tr(R.string.print_receipt)}")
            }
        }

        if (exportStatus != null) {
            Text(
                text = exportStatus!!,
                color = DarkGreen,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(rows) { row ->
                SectionCard {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        headers.forEachIndexed { idx, header ->
                            val cell = row.getOrElse(idx) { "-" }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(header, style = MaterialTheme.typography.bodyMedium, color = InkMuted)
                                Text(
                                    cell,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (selectedReport == ReportType.OUTSTANDING_ARREARS && idx == headers.lastIndex) DangerRed else InkDark
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun buildReportTable(
    type: ReportType,
    uiState: GojeyUiState,
    groupsById: Map<Long, com.example.data.db.EqubGroupEntity>,
    membersById: Map<Long, com.example.data.db.MemberEntity>,
    ticketsById: Map<Long, com.example.data.db.TicketEntity>,
    searchQuery: String,
    groupIdFilter: Long?
): Pair<List<String>, List<List<String>>> {
    return when (type) {
        ReportType.GROUP_FINANCIAL -> {
            val headers = listOf("Group", "Round", "Members", "Tickets", "Collected", "Outstanding")
            val rows = uiState.groupSummaries
                .filter { (groupIdFilter == null || it.group.id == groupIdFilter) && (searchQuery.isBlank() || it.group.name.contains(searchQuery, true)) }
                .map { s ->
                    listOf(
                        s.group.name,
                        "${s.group.currentRound}/${s.group.totalRounds}",
                        s.memberCount.toString(),
                        s.ticketCount.toString(),
                        EqubCalculations.formatMoney(s.totalCollected),
                        EqubCalculations.formatMoney(s.totalOutstanding)
                    )
                }
            headers to rows
        }

        ReportType.MEMBER_PAYMENT -> {
            val headers = listOf("Member", "Group", "Tickets", "Paid", "Arrears")
            val rows = uiState.memberSummaries
                .filter {
                    (groupIdFilter == null || it.group.id == groupIdFilter) &&
                        (searchQuery.isBlank() || it.member.fullName.contains(searchQuery, true) || it.member.phoneNumber.contains(searchQuery, true))
                }
                .map { m ->
                    listOf(
                        m.member.fullName,
                        m.group.name,
                        m.member.shareCount.toString(),
                        EqubCalculations.formatMoney(m.totalPaid),
                        EqubCalculations.formatMoney(m.totalOwedAmount)
                    )
                }
            headers to rows
        }

        ReportType.OUTSTANDING_ARREARS -> {
            val headers = listOf("Member", "Group", "Unpaid Periods", "Total Debt")
            val rows = uiState.memberSummaries
                .filter {
                    it.totalOwedAmount > 0.01 &&
                        (groupIdFilter == null || it.group.id == groupIdFilter) &&
                        (searchQuery.isBlank() || it.member.fullName.contains(searchQuery, true))
                }
                .map { m ->
                    listOf(
                        m.member.fullName,
                        m.group.name,
                        m.totalUnpaidPeriods.toString(),
                        EqubCalculations.formatMoney(m.totalOwedAmount)
                    )
                }
            headers to rows
        }

        ReportType.PAYMENT_HISTORY -> {
            val headers = listOf("Receipt", "Member", "Ticket", "Amount", "Method", "Et Date")
            val rows = uiState.payments
                .filter {
                    (groupIdFilter == null || it.groupId == groupIdFilter) &&
                        (searchQuery.isBlank() || (membersById[it.memberId]?.fullName?.contains(searchQuery, true) == true) || it.receiptNumber.contains(searchQuery, true))
                }
                .map { p ->
                    listOf(
                        p.receiptNumber,
                        membersById[p.memberId]?.fullName ?: "-",
                        ticketsById[p.ticketId]?.ticketNumber ?: "-",
                        EqubCalculations.formatMoney(p.amount),
                        p.method,
                        EtDate(p.etYear, p.etMonth, p.etDay).formatNumeric()
                    )
                }
            headers to rows
        }

        ReportType.WINNER_HISTORY -> {
            val headers = listOf("Group", "Round", "Winner", "Ticket", "Amount", "Et Date")
            val rows = uiState.winners
                .filter {
                    (groupIdFilter == null || it.groupId == groupIdFilter) &&
                        (searchQuery.isBlank() || (membersById[it.memberId]?.fullName?.contains(searchQuery, true) == true))
                }
                .map { w ->
                    listOf(
                        groupsById[w.groupId]?.name ?: "-",
                        w.roundNumber.toString(),
                        membersById[w.memberId]?.fullName ?: "-",
                        ticketsById[w.ticketId]?.ticketNumber ?: "-",
                        EqubCalculations.formatMoney(w.payoutAmount),
                        EtDate(w.etYear, w.etMonth, w.etDay).formatNumeric()
                    )
                }
            headers to rows
        }

        ReportType.GENERAL_SUMMARY -> {
            val stats = uiState.dashboardStats
            val headers = listOf("Metric", "Value")
            val rows = listOf(
                listOf("Ethiopian Date", uiState.currentEtDate.formatNumeric()),
                listOf("Total Groups", stats.totalGroups.toString()),
                listOf("Total Members", stats.totalMembers.toString()),
                listOf("Total Tickets", stats.totalTickets.toString()),
                listOf("Total Collected", EqubCalculations.formatMoney(stats.totalCollected)),
                listOf("Total Outstanding", EqubCalculations.formatMoney(stats.totalOutstanding)),
                listOf("Total Winners", uiState.winners.size.toString())
            )
            headers to rows
        }
    }
}
