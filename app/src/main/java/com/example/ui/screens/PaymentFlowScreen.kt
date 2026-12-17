package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PaymentSaveResult
import com.example.domain.EqubCalculations
import com.example.domain.EtDate
import com.example.export.ReceiptExportData
import com.example.export.ReportExporter
import com.example.ui.GojeyUiState
import com.example.ui.components.GojeyLogo
import com.example.ui.components.SectionCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.CreamBorder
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

@Composable
fun PaymentFlowScreen(
    uiState: GojeyUiState,
    onRecordPayment: (
        groupId: Long,
        memberId: Long,
        ticketId: Long,
        amount: Double,
        method: String,
        onResult: (PaymentSaveResult) -> Unit
    ) -> Unit
) {
    var step by remember { mutableIntStateOf(1) }
    var selectedGroupId by remember { mutableStateOf<Long?>(null) }
    var memberSearch by remember { mutableStateOf("") }
    var selectedMemberId by remember { mutableStateOf<Long?>(null) }
    var selectedTicketId by remember { mutableStateOf<Long?>(null) }
    var amountText by remember { mutableStateOf("") }
    var method by remember { mutableStateOf("CASH") }
    var showConfirmDialog by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var receiptState by remember { mutableStateOf<PaymentSaveResult.Success?>(null) }

    val selectedGroup = uiState.groups.firstOrNull { it.id == selectedGroupId }
    val groupMembers = remember(uiState.memberSummaries, selectedGroupId, memberSearch) {
        uiState.memberSummaries.filter { s ->
            s.group.id == selectedGroupId && (
                memberSearch.isBlank() ||
                    s.member.fullName.contains(memberSearch, ignoreCase = true) ||
                    s.member.phoneNumber.contains(memberSearch, ignoreCase = true)
                )
        }
    }
    val selectedMemberSummary = uiState.memberSummaries.firstOrNull { it.member.id == selectedMemberId }
    val selectedTicketStatus = selectedMemberSummary?.ticketStatuses?.firstOrNull { it.ticket.id == selectedTicketId }
    val currency = tr(R.string.currency_birr)

    if (step > 1 && receiptState == null) {
        BackHandler {
            errorMessage = null
            step--
        }
    }

    receiptState?.let { success ->
        val p = success.payment
        val gName = uiState.groups.firstOrNull { it.id == p.groupId }?.name ?: "-"
        val mName = uiState.members.firstOrNull { it.id == p.memberId }?.fullName ?: "-"
        val tNum = uiState.tickets.firstOrNull { it.id == p.ticketId }?.ticketNumber ?: "-"
        val receiptData = ReceiptExportData(
            receiptNumber = p.receiptNumber,
            memberName = mName,
            groupName = gName,
            ticketNumber = tNum,
            amountFormatted = "${EqubCalculations.formatMoney(p.amount)} $currency",
            method = p.method,
            etDateTime = "${EtDate(p.etYear, p.etMonth, p.etDay).formatNumeric()} • ${p.etTimeFormatted}",
            remainingDebtFormatted = "${EqubCalculations.formatMoney(success.remainingDebt)} $currency (${success.remainingUnpaidPeriods})"
        )
        PaymentReceiptView(
            receipt = receiptData,
            onDone = {
                receiptState = null
                step = 1
                selectedGroupId = null
                selectedMemberId = null
                selectedTicketId = null
                amountText = ""
                errorMessage = null
            }
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBackground)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(DarkGreen)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Text(
                text = tr(R.string.payment_title),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = tr(R.string.step_indicator, step),
                style = MaterialTheme.typography.labelLarge,
                color = GoldPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { step / 6f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp),
                color = GoldPrimary,
                trackColor = Color.White.copy(alpha = 0.25f)
            )
        }

        when (step) {
            1 -> {
                Text(
                    text = tr(R.string.step1_select_group),
                    style = MaterialTheme.typography.titleLarge,
                    color = InkDark,
                    modifier = Modifier.padding(16.dp)
                )
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (uiState.groupSummaries.isEmpty()) {
                        item {
                            SectionCard {
                                Text(tr(R.string.no_groups_empty), color = InkMuted)
                            }
                        }
                    } else {
                        items(uiState.groupSummaries, key = { it.group.id }) { summary ->
                            SectionCard(
                                onClick = {
                                    selectedGroupId = summary.group.id
                                    selectedMemberId = null
                                    selectedTicketId = null
                                    step = 2
                                }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(summary.group.name, style = MaterialTheme.typography.titleMedium, color = InkDark)
                                        Text(
                                            "${EqubCalculations.formatMoney(summary.group.amountPerShare)} $currency • ${tr(R.string.members_count_label, summary.memberCount)}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = InkMuted
                                        )
                                    }
                                    StatusPill(
                                        text = tr(R.string.round_label, summary.group.currentRound, summary.group.totalRounds),
                                        containerColor = LightGreenSoft,
                                        contentColor = DarkGreen
                                    )
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr(R.string.step2_select_member),
                        style = MaterialTheme.typography.titleLarge,
                        color = InkDark,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                    OutlinedTextField(
                        value = memberSearch,
                        onValueChange = { memberSearch = it },
                        placeholder = { Text(tr(R.string.search_members_hint)) },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (groupMembers.isEmpty()) {
                            item {
                                SectionCard { Text(tr(R.string.no_members_empty), color = InkMuted) }
                            }
                        } else {
                            items(groupMembers, key = { it.member.id }) { mSummary ->
                                SectionCard(
                                    onClick = {
                                        selectedMemberId = mSummary.member.id
                                        selectedTicketId = null
                                        step = 3
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(mSummary.member.fullName, style = MaterialTheme.typography.titleMedium, color = InkDark)
                                            Text(mSummary.member.phoneNumber, style = MaterialTheme.typography.bodyMedium, color = InkMuted)
                                        }
                                        StatusPill(
                                            text = "${EqubCalculations.formatMoney(mSummary.totalOwedAmount)} $currency (${mSummary.totalUnpaidPeriods})",
                                            containerColor = if (mSummary.totalOwedAmount > 0) DangerSoft else LightGreenSoft,
                                            contentColor = if (mSummary.totalOwedAmount > 0) DangerRed else DarkGreen
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            3 -> {
                val tickets = selectedMemberSummary?.ticketStatuses.orEmpty()
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr(R.string.step3_select_ticket),
                        style = MaterialTheme.typography.titleLarge,
                        color = InkDark,
                        modifier = Modifier.padding(16.dp)
                    )
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(tickets, key = { it.ticket.id }) { ts ->
                            SectionCard(
                                onClick = {
                                    selectedTicketId = ts.ticket.id
                                    val defaultAmt = if (ts.owedAmount > 0.0) ts.owedAmount else ts.group.amountPerShare
                                    amountText = if (defaultAmt % 1.0 == 0.0) defaultAmt.toLong().toString() else "%.2f".format(defaultAmt)
                                    errorMessage = null
                                    step = 4
                                }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "${ts.ticket.ticketNumber} (#${ts.ticket.shareIndex})",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = InkDark
                                        )
                                        Text(
                                            text = tr(
                                                R.string.partial_pay_hint,
                                                EqubCalculations.formatMoney(ts.owedAmount),
                                                ts.unpaidPeriods
                                            ),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (ts.owedAmount > 0) DangerRed else InkMuted
                                        )
                                    }
                                    StatusPill(
                                        text = if (ts.isCurrentRoundPaid) tr(R.string.settled_badge) else "${ts.unpaidPeriods}",
                                        containerColor = if (ts.isCurrentRoundPaid) LightGreenSoft else DangerSoft,
                                        contentColor = if (ts.isCurrentRoundPaid) DarkGreen else DangerRed
                                    )
                                }
                            }
                        }
                    }
                }
            }

            4 -> {
                val ts = selectedTicketStatus
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(tr(R.string.step4_enter_amount), style = MaterialTheme.typography.titleLarge, color = InkDark)
                    if (ts != null) {
                        SectionCard {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("${ts.member.fullName} • ${ts.ticket.ticketNumber}", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    tr(
                                        R.string.partial_pay_hint,
                                        EqubCalculations.formatMoney(ts.owedAmount),
                                        ts.unpaidPeriods
                                    ),
                                    color = if (ts.owedAmount > 0) DangerRed else DarkGreen
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val shareAmt = ts.group.amountPerShare
                            FilterChip(
                                selected = amountText.toDoubleOrNull() == shareAmt,
                                onClick = {
                                    amountText = if (shareAmt % 1.0 == 0.0) shareAmt.toLong().toString() else shareAmt.toString()
                                    errorMessage = null
                                },
                                label = { Text(tr(R.string.pay_one_share, EqubCalculations.formatMoney(shareAmt))) }
                            )
                            if (ts.owedAmount > shareAmt) {
                                FilterChip(
                                    selected = amountText.toDoubleOrNull() == ts.owedAmount,
                                    onClick = {
                                        amountText = if (ts.owedAmount % 1.0 == 0.0) ts.owedAmount.toLong().toString() else "%.2f".format(ts.owedAmount)
                                        errorMessage = null
                                    },
                                    label = { Text(tr(R.string.pay_all_owed, EqubCalculations.formatMoney(ts.owedAmount))) }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { raw ->
                            amountText = raw.filter { it.isDigit() || it == '.' }
                            errorMessage = null
                        },
                        label = { Text(tr(R.string.receipt_amount)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("payment_amount_input")
                    )

                    if (errorMessage != null) {
                        Text(errorMessage!!, color = DangerRed)
                    }
                }
            }

            5 -> {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(tr(R.string.step5_select_method), style = MaterialTheme.typography.titleLarge, color = InkDark)
                    SectionCard(
                        onClick = { method = "CASH" },
                        modifier = if (method == "CASH") Modifier.border(2.dp, GoldPrimary, RoundedCornerShape(18.dp)) else Modifier
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Filled.Payments, contentDescription = null, tint = DarkGreen, modifier = Modifier.size(28.dp))
                            Text(tr(R.string.method_cash), style = MaterialTheme.typography.titleMedium, color = InkDark)
                        }
                    }
                    SectionCard(
                        onClick = { method = "BANK" },
                        modifier = if (method == "BANK") Modifier.border(2.dp, GoldPrimary, RoundedCornerShape(18.dp)) else Modifier
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Filled.AccountBalance, contentDescription = null, tint = DarkGreen, modifier = Modifier.size(28.dp))
                            Text(tr(R.string.method_bank), style = MaterialTheme.typography.titleMedium, color = InkDark)
                        }
                    }
                }
            }

            6 -> {
                val ts = selectedTicketStatus
                val amountVal = amountText.toDoubleOrNull() ?: 0.0
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(tr(R.string.step6_review_confirm), style = MaterialTheme.typography.titleLarge, color = InkDark)
                    SectionCard {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SummaryLine(tr(R.string.receipt_group), selectedGroup?.name ?: "-")
                            SummaryLine(tr(R.string.receipt_member), ts?.member?.fullName ?: "-")
                            SummaryLine(tr(R.string.receipt_ticket), ts?.ticket?.ticketNumber ?: "-")
                            SummaryLine(tr(R.string.receipt_amount), "${EqubCalculations.formatMoney(amountVal)} $currency")
                            SummaryLine(tr(R.string.receipt_method), method)
                            SummaryLine(
                                tr(R.string.receipt_date_time),
                                "${uiState.currentEtDate.formatNumeric()} • ${uiState.currentEtTime}"
                            )
                        }
                    }
                    if (errorMessage != null) {
                        Text(errorMessage!!, color = DangerRed)
                    }
                }
            }
        }

        // Bottom Stepper Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (step > 1) {
                OutlinedButton(
                    onClick = {
                        errorMessage = null
                        step--
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(tr(R.string.prev_step))
                }
            }

            if (step in 4..5) {
                val invalidAmtStr = tr(R.string.invalid_amount_error)
                val overpayStr = tr(
                    R.string.overpayment_error,
                    EqubCalculations.formatMoney(selectedTicketStatus?.remainingTotalObligation ?: 0.0)
                )
                Button(
                    onClick = {
                        if (step == 4) {
                            val amt = amountText.toDoubleOrNull() ?: 0.0
                            val maxRem = selectedTicketStatus?.remainingTotalObligation ?: 0.0
                            when {
                                amt <= 0.0 -> errorMessage = invalidAmtStr
                                amt > maxRem + 0.01 -> errorMessage = overpayStr
                                else -> {
                                    errorMessage = null
                                    step = 5
                                }
                            }
                        } else {
                            step = 6
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("payment_next_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = DeepForest),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(tr(R.string.next_step), fontWeight = FontWeight.Bold)
                }
            } else if (step == 6) {
                Button(
                    onClick = { showConfirmDialog = true },
                    enabled = !isSubmitting,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("confirm_payment_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = DeepForest),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(tr(R.string.confirm_payment_btn), fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showConfirmDialog && selectedGroupId != null && selectedMemberId != null && selectedTicketId != null) {
        val amt = amountText.toDoubleOrNull() ?: 0.0
        val dupMsg = tr(R.string.duplicate_payment_error)
        val invalidMsg = tr(R.string.invalid_amount_error)
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            title = { Text(tr(R.string.confirm_payment_dialog_title)) },
            text = {
                Text(
                    tr(
                        R.string.confirm_payment_dialog_msg,
                        selectedMemberSummary?.member?.fullName ?: "",
                        selectedTicketStatus?.ticket?.ticketNumber ?: "",
                        EqubCalculations.formatMoney(amt),
                        method
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (isSubmitting) return@Button
                        isSubmitting = true
                        showConfirmDialog = false
                        onRecordPayment(selectedGroupId!!, selectedMemberId!!, selectedTicketId!!, amt, method) { res ->
                            isSubmitting = false
                            when (res) {
                                is PaymentSaveResult.Success -> receiptState = res
                                PaymentSaveResult.DuplicateDetected -> errorMessage = dupMsg
                                is PaymentSaveResult.Overpayment -> errorMessage = invalidMsg
                                is PaymentSaveResult.Error -> errorMessage = res.message
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = DeepForest)
                ) {
                    Text(tr(R.string.confirm_payment_btn), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDialog = false }) {
                    Text(tr(R.string.cancel_btn))
                }
            }
        )
    }
}

@Composable
private fun SummaryLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = InkMuted)
        Text(text = value, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), color = InkDark)
    }
}

@Composable
private fun PaymentReceiptView(
    receipt: ReceiptExportData,
    onDone: () -> Unit
) {
    val context = LocalContext.current
    var exportFeedback by remember { mutableStateOf<String?>(null) }
    val exportOkMsg = tr(R.string.export_success)
    val exportFailMsg = tr(R.string.export_failed)

    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            val doc = ReportExporter.buildReceiptPdfDocument(context, receipt)
            val ok = ReportExporter.exportPdfToUri(uri, context, doc)
            exportFeedback = if (ok) exportOkMsg else exportFailMsg
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBackground)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Filled.CheckCircle,
            contentDescription = null,
            tint = LightGreen,
            modifier = Modifier.size(56.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = tr(R.string.receipt_title),
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = DarkGreen
        )
        Spacer(modifier = Modifier.height(16.dp))

        SectionCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GojeyLogo(sizeDp = 44)
                    Column {
                        Text(tr(R.string.app_name), style = MaterialTheme.typography.titleMedium, color = DarkGreen)
                        Text("${tr(R.string.receipt_number)}: ${receipt.receiptNumber}", style = MaterialTheme.typography.bodyMedium, color = InkMuted)
                    }
                }
                HorizontalDivider(color = CreamBorder)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(GoldSoft, RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = receipt.amountFormatted,
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = DarkGreen
                    )
                }
                SummaryLine(tr(R.string.receipt_member), receipt.memberName)
                SummaryLine(tr(R.string.receipt_group), receipt.groupName)
                SummaryLine(tr(R.string.receipt_ticket), receipt.ticketNumber)
                SummaryLine(tr(R.string.receipt_method), receipt.method)
                SummaryLine(tr(R.string.receipt_date_time), receipt.etDateTime)
                SummaryLine(tr(R.string.receipt_remaining_debt), receipt.remainingDebtFormatted)
            }
        }

        if (exportFeedback != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(exportFeedback!!, color = DarkGreen, style = MaterialTheme.typography.bodyMedium)
        }

        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = { pdfLauncher.launch("${receipt.receiptNumber}.pdf") },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                Text(" ${tr(R.string.export_pdf)}")
            }
            OutlinedButton(
                onClick = {
                    ReportExporter.printPdfDocument(context, receipt.receiptNumber) {
                        ReportExporter.buildReceiptPdfDocument(context, receipt)
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                Text(" ${tr(R.string.print_receipt)}")
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = onDone,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("receipt_done_button"),
            colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = DeepForest),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text(tr(R.string.done_btn), fontWeight = FontWeight.Bold)
        }
    }
}
