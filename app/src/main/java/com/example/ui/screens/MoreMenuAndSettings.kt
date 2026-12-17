package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.TableView
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.EqubRepository
import com.example.domain.AppLanguage
import com.example.domain.EqubCalculations
import com.example.domain.EtDate
import com.example.export.ReportExporter
import com.example.security.PinCrypto
import com.example.ui.GojeyUiState
import com.example.ui.components.GojeyLogo
import com.example.ui.components.SectionCard
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DarkGreen
import com.example.ui.theme.DeepForest
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.GoldSoft
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.LightGreenSoft
import com.example.ui.tr
import kotlinx.coroutines.launch

enum class MoreSubRoute {
    MENU,
    WINNER,
    HISTORY,
    REPORTS,
    ABOUT,
    SETTINGS,
    BACKUP
}

@Composable
fun MoreMenuScreen(
    onNavigate: (MoreSubRoute) -> Unit
) {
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
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = tr(R.string.more_title),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                MoreMenuRow(
                    title = tr(R.string.menu_winner),
                    icon = Icons.Filled.EmojiEvents,
                    iconBg = GoldSoft,
                    testTag = "more_winner_item",
                    onClick = { onNavigate(MoreSubRoute.WINNER) }
                )
            }
            item {
                MoreMenuRow(
                    title = tr(R.string.menu_history),
                    icon = Icons.Filled.History,
                    iconBg = LightGreenSoft,
                    testTag = "more_history_item",
                    onClick = { onNavigate(MoreSubRoute.HISTORY) }
                )
            }
            item {
                MoreMenuRow(
                    title = tr(R.string.menu_reports),
                    icon = Icons.Filled.Assessment,
                    iconBg = LightGreenSoft,
                    testTag = "more_reports_item",
                    onClick = { onNavigate(MoreSubRoute.REPORTS) }
                )
            }
            item {
                MoreMenuRow(
                    title = tr(R.string.menu_settings),
                    icon = Icons.Filled.Settings,
                    iconBg = LightGreenSoft,
                    testTag = "more_settings_item",
                    onClick = { onNavigate(MoreSubRoute.SETTINGS) }
                )
            }
            item {
                MoreMenuRow(
                    title = tr(R.string.menu_backup),
                    icon = Icons.Filled.Backup,
                    iconBg = GoldSoft,
                    testTag = "more_backup_item",
                    onClick = { onNavigate(MoreSubRoute.BACKUP) }
                )
            }
            item {
                MoreMenuRow(
                    title = tr(R.string.menu_about),
                    icon = Icons.Filled.Info,
                    iconBg = LightGreenSoft,
                    testTag = "more_about_item",
                    onClick = { onNavigate(MoreSubRoute.ABOUT) }
                )
            }
        }
    }
}

@Composable
private fun MoreMenuRow(
    title: String,
    icon: ImageVector,
    iconBg: Color,
    testTag: String,
    onClick: () -> Unit
) {
    SectionCard(
        onClick = onClick,
        modifier = Modifier.testTag(testTag)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(iconBg, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = DarkGreen, modifier = Modifier.size(24.dp))
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = InkDark
                )
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = InkMuted)
        }
    }
}

@Composable
fun SettingsScreen(
    uiState: GojeyUiState,
    onBack: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onChangePin: (currentPin: String, newPin: String, onResult: (Boolean, String?) -> Unit) -> Unit
) {
    BackHandler { onBack() }

    var showChangePinDialog by remember { mutableStateOf(false) }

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
                text = tr(R.string.settings_title),
                style = MaterialTheme.typography.titleLarge,
                color = Color.White
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SectionCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Language, contentDescription = null, tint = DarkGreen)
                        Text(tr(R.string.language_section), style = MaterialTheme.typography.titleMedium, color = DarkGreen)
                    }
                    listOf(
                        AppLanguage.TIGRINYA to R.string.lang_tigrinya,
                        AppLanguage.AMHARIC to R.string.lang_amharic,
                        AppLanguage.ENGLISH to R.string.lang_english
                    ).forEach { (lang, labelRes) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(tr(labelRes), style = MaterialTheme.typography.bodyLarge, color = InkDark)
                            RadioButton(
                                selected = uiState.language == lang,
                                onClick = { onSelectLanguage(lang) },
                                modifier = Modifier.testTag("lang_radio_${lang.code}")
                            )
                        }
                    }
                }
            }

            SectionCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Lock, contentDescription = null, tint = DarkGreen)
                        Text(tr(R.string.security_section), style = MaterialTheme.typography.titleMedium, color = DarkGreen)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(tr(R.string.biometric_toggle), style = MaterialTheme.typography.bodyLarge, color = InkDark)
                        Switch(
                            checked = uiState.securityConfig?.biometricEnabled == true,
                            onCheckedChange = onToggleBiometric
                        )
                    }

                    Button(
                        onClick = { showChangePinDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_change_pin_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = DeepForest),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(tr(R.string.change_pin_btn), fontWeight = FontWeight.Bold)
                    }
                }
            }

            SectionCard {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Shield, contentDescription = null, tint = DarkGreen)
                        Text(tr(R.string.device_lock_status), style = MaterialTheme.typography.titleMedium, color = DarkGreen)
                    }
                    val boundId = uiState.securityConfig?.boundDeviceId?.take(12)?.plus("…") ?: "-"
                    Text(
                        text = tr(R.string.device_id_label, boundId),
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkMuted
                    )
                }
            }
        }
    }

    if (showChangePinDialog) {
        ChangePinDialog(
            onDismiss = { showChangePinDialog = false },
            onSubmit = { currentPin, newPin, onDone ->
                onChangePin(currentPin, newPin, onDone)
            }
        )
    }
}

@Composable
private fun ChangePinDialog(
    onDismiss: () -> Unit,
    onSubmit: (String, String, (Boolean, String?) -> Unit) -> Unit
) {
    var currentPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var errorRes by remember { mutableStateOf<Int?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr(R.string.change_pin_btn)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = currentPin,
                    onValueChange = { currentPin = it.filter(Char::isDigit).take(4); errorRes = null },
                    label = { Text(tr(R.string.current_pin_label)) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true
                )
                OutlinedTextField(
                    value = newPin,
                    onValueChange = { newPin = it.filter(Char::isDigit).take(4); errorRes = null },
                    label = { Text(tr(R.string.new_pin_label)) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true
                )
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = { confirmPin = it.filter(Char::isDigit).take(4); errorRes = null },
                    label = { Text(tr(R.string.confirm_pin_label)) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true
                )
                if (errorRes != null) {
                    Text(tr(errorRes!!), color = DangerRed, style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        newPin.length != 4 -> errorRes = R.string.pin_must_be_4_digits
                        newPin == PinCrypto.DEFAULT_PIN -> errorRes = R.string.pin_cannot_be_default
                        newPin != confirmPin -> errorRes = R.string.pin_mismatch_error
                        else -> onSubmit(currentPin, newPin) { ok, err ->
                            if (ok) onDismiss()
                            else errorRes = if (err == "WRONG_CURRENT") R.string.pin_wrong_error else R.string.pin_must_be_4_digits
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = DeepForest)
            ) {
                Text(tr(R.string.save_btn), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(tr(R.string.cancel_btn)) }
        }
    )
}

@Composable
fun BackupRestoreScreen(
    uiState: GojeyUiState,
    repository: EqubRepository,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isWorking by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    val backupOkMsg = tr(R.string.backup_success)
    val restoreOkMsg = tr(R.string.restore_success)
    val restoreInvalidMsg = tr(R.string.restore_invalid)
    val exportOkMsg = tr(R.string.export_success)
    val exportFailMsg = tr(R.string.export_failed)

    val backupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isWorking = true
                val ok = repository.exportBackupToUri(uri)
                isWorking = false
                statusMessage = if (ok) backupOkMsg else exportFailMsg
            }
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isWorking = true
                val ok = repository.restoreBackupFromUri(uri)
                isWorking = false
                statusMessage = if (ok) restoreOkMsg else restoreInvalidMsg
            }
        }
    }

    val excelAllLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            isWorking = true
            val groupsById = uiState.groups.associateBy { it.id }
            val membersById = uiState.members.associateBy { it.id }
            val ticketsById = uiState.tickets.associateBy { it.id }
            val headers = listOf("Receipt", "Group", "Member", "Ticket", "Round", "Amount", "Method", "Ethiopian Date", "Ethiopian Time")
            val rows = uiState.payments.map { p ->
                listOf(
                    p.receiptNumber,
                    groupsById[p.groupId]?.name ?: "-",
                    membersById[p.memberId]?.fullName ?: "-",
                    ticketsById[p.ticketId]?.ticketNumber ?: "-",
                    p.roundNumber.toString(),
                    EqubCalculations.formatMoney(p.amount),
                    p.method,
                    EtDate(p.etYear, p.etMonth, p.etDay).formatNumeric(),
                    p.etTimeFormatted
                )
            }
            val ok = ReportExporter.exportExcelCsv(context, uri, "Gojey Equb Full Export", headers, rows)
            isWorking = false
            statusMessage = if (ok) exportOkMsg else exportFailMsg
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
            Text(
                text = tr(R.string.backup_title),
                style = MaterialTheme.typography.titleLarge,
                color = Color.White
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SectionCard {
                Text(tr(R.string.backup_desc), style = MaterialTheme.typography.bodyLarge, color = InkDark)
            }

            if (isWorking) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(color = DarkGreen)
                }
            }

            Button(
                onClick = { backupLauncher.launch("gojey_equb_backup_${uiState.currentEtDate.year}_${uiState.currentEtDate.month}_${uiState.currentEtDate.day}.json") },
                enabled = !isWorking,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("backup_db_button"),
                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = DeepForest),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Filled.CloudUpload, contentDescription = null)
                Text("  ${tr(R.string.backup_db_btn)}", fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
                onClick = { restoreLauncher.launch(arrayOf("application/json", "*/*")) },
                enabled = !isWorking,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("restore_db_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Filled.CloudDownload, contentDescription = null, tint = DarkGreen)
                Text("  ${tr(R.string.restore_db_btn)}", color = DarkGreen, fontWeight = FontWeight.SemiBold)
            }

            OutlinedButton(
                onClick = { excelAllLauncher.launch("gojey_equb_all_payments.csv") },
                enabled = !isWorking,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("export_all_excel_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Filled.TableView, contentDescription = null, tint = DarkGreen)
                Text("  ${tr(R.string.export_excel_all_btn)}", color = DarkGreen, fontWeight = FontWeight.SemiBold)
            }

            if (statusMessage != null) {
                SectionCard {
                    Text(statusMessage!!, style = MaterialTheme.typography.titleMedium, color = DarkGreen)
                }
            }
        }
    }
}

@Composable
fun AboutScreen(onBack: () -> Unit) {
    BackHandler { onBack() }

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
            Text(tr(R.string.about_title), style = MaterialTheme.typography.titleLarge, color = Color.White)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            GojeyLogo(sizeDp = 96)
            Text(
                text = tr(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = DarkGreen
            )
            Text(
                text = tr(R.string.app_tagline),
                style = MaterialTheme.typography.titleMedium,
                color = InkMuted
            )
            SectionCard {
                Text(
                    text = tr(R.string.about_body),
                    style = MaterialTheme.typography.bodyLarge,
                    color = InkDark
                )
            }
        }
    }
}
