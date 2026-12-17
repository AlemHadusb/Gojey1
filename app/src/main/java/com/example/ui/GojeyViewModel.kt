package com.example.ui

import android.app.Application
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.EqubRepository
import com.example.data.PaymentSaveResult
import com.example.data.WinnerSaveResult
import com.example.data.db.AuditLogEntity
import com.example.data.db.EqubGroupEntity
import com.example.data.db.GojeyDatabase
import com.example.data.db.MemberEntity
import com.example.data.db.PaymentEntity
import com.example.data.db.SecurityConfigEntity
import com.example.data.db.TicketEntity
import com.example.data.db.WinnerEntity
import com.example.domain.AppLanguage
import com.example.domain.EqubCalculations
import com.example.domain.EtDate
import com.example.domain.EthiopianCalendar
import com.example.domain.GroupRoundCollectionStatus
import com.example.domain.GroupSummary
import com.example.domain.MemberFinancialSummary
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale

val LocalAppResources = staticCompositionLocalOf<Resources> {
    error("LocalAppResources not provided")
}

val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.TIGRINYA }

@Composable
@ReadOnlyComposable
fun tr(@StringRes id: Int, vararg formatArgs: Any): String {
    val res = LocalAppResources.current
    return if (formatArgs.isEmpty()) res.getString(id) else res.getString(id, *formatArgs)
}

fun Context.localizedResources(language: AppLanguage): Resources {
    val config = Configuration(resources.configuration)
    config.setLocale(Locale(language.code))
    return createConfigurationContext(config).resources
}

sealed class AppGateState {
    data object Loading : AppGateState()
    data class DeviceBlocked(val reason: String) : AppGateState()
    data object AutoTimeBlocked : AppGateState()
    data object PinLoginRequired : AppGateState()
    data object ForceChangeDefaultPin : AppGateState()
    data object Authenticated : AppGateState()
}

data class DashboardStats(
    val totalGroups: Int = 0,
    val totalMembers: Int = 0,
    val totalTickets: Int = 0,
    val totalCollected: Double = 0.0,
    val totalOutstanding: Double = 0.0,
    val activeRound: Int = 1
)

data class GojeyUiState(
    val gateState: AppGateState = AppGateState.Loading,
    val language: AppLanguage = AppLanguage.TIGRINYA,
    val currentEtDate: EtDate = EthiopianCalendar.today(),
    val currentEtTime: String = "",
    val securityConfig: SecurityConfigEntity? = null,
    val groups: List<EqubGroupEntity> = emptyList(),
    val groupSummaries: List<GroupSummary> = emptyList(),
    val members: List<MemberEntity> = emptyList(),
    val memberSummaries: List<MemberFinancialSummary> = emptyList(),
    val tickets: List<TicketEntity> = emptyList(),
    val payments: List<PaymentEntity> = emptyList(),
    val winners: List<WinnerEntity> = emptyList(),
    val auditLogs: List<AuditLogEntity> = emptyList(),
    val dashboardStats: DashboardStats = DashboardStats(),
    val roundCollectionByGroupId: Map<Long, GroupRoundCollectionStatus> = emptyMap(),
    val failedPinAttempts: Int = 0,
    val pinLockoutRemainingSec: Int = 0,
    val pinError: String? = null
)

class GojeyViewModel(application: Application) : AndroidViewModel(application) {

    private val db = GojeyDatabase.getInstance(application)
    val repository = EqubRepository(application, db)

    private val _gateState = MutableStateFlow<AppGateState>(AppGateState.Loading)
    private val _nowMillis = MutableStateFlow(System.currentTimeMillis())
    private val _failedAttempts = MutableStateFlow(0)
    private val _lockoutSec = MutableStateFlow(0)
    private val _pinError = MutableStateFlow<String?>(null)
    private var deviceTrusted = true
    private var deviceBlockReason = ""

    private data class CoreCollections(
        val groups: List<EqubGroupEntity>,
        val members: List<MemberEntity>,
        val tickets: List<TicketEntity>,
        val payments: List<PaymentEntity>,
        val winners: List<WinnerEntity>
    )

    private data class SecuritySnapshot(
        val gate: AppGateState,
        val config: SecurityConfigEntity?,
        val auditLogs: List<AuditLogEntity>,
        val nowMillis: Long,
        val failedAttempts: Int,
        val lockoutSec: Int,
        val pinError: String?
    )

    private val coreFlow = combine(
        repository.groupsFlow,
        repository.membersFlow,
        repository.ticketsFlow,
        repository.paymentsFlow,
        repository.winnersFlow
    ) { groups, members, tickets, payments, winners ->
        CoreCollections(groups, members, tickets, payments, winners)
    }

    private val securityFlow = combine(
        _gateState,
        repository.securityConfigFlow,
        repository.auditLogsFlow,
        _nowMillis,
        _failedAttempts
    ) { gate, config, logs, now, fails ->
        SecuritySnapshot(gate, config, logs, now, fails, _lockoutSec.value, _pinError.value)
    }.combine(_lockoutSec) { snap, lockSec ->
        snap.copy(lockoutSec = lockSec)
    }.combine(_pinError) { snap, err ->
        snap.copy(pinError = err)
    }

    val uiState: StateFlow<GojeyUiState> = combine(coreFlow, securityFlow) { core, sec ->
        val language = AppLanguage.fromCode(sec.config?.preferredLanguage)
        val currentDate = EthiopianCalendar.fromMillis(sec.nowMillis)
        val currentTime = EthiopianCalendar.formatEthiopianTime(sec.nowMillis, language)

        val groupsById = core.groups.associateBy { it.id }
        val membersById = core.members.associateBy { it.id }
        val ticketsByMember = core.tickets.groupBy { it.memberId }
        val ticketsByGroup = core.tickets.groupBy { it.groupId }
        val paymentsByTicket = core.payments.groupBy { it.ticketId }

        val memberSummaries = core.members.mapNotNull { member ->
            val group = groupsById[member.groupId] ?: return@mapNotNull null
            EqubCalculations.calculateMemberSummary(
                member = member,
                group = group,
                tickets = ticketsByMember[member.id].orEmpty(),
                paymentsByTicket = paymentsByTicket,
                currentEtDate = currentDate
            )
        }

        val summariesByGroup = memberSummaries.groupBy { it.group.id }
        val groupSummaries = core.groups.map { group ->
            val groupMembers = summariesByGroup[group.id].orEmpty()
            val groupTickets = ticketsByGroup[group.id].orEmpty()
            val groupCollected = core.payments.filter { it.groupId == group.id }.sumOf { it.amount }
            val groupOutstanding = groupMembers.sumOf { it.totalOwedAmount }
            GroupSummary(
                group = group,
                memberCount = groupMembers.size,
                ticketCount = groupTickets.size,
                totalCollected = groupCollected,
                totalOutstanding = groupOutstanding
            )
        }

        val roundStatusMap = core.groups.associate { group ->
            group.id to EqubCalculations.calculateRoundCollectionStatus(
                group = group,
                membersById = membersById,
                groupTickets = ticketsByGroup[group.id].orEmpty(),
                paymentsByTicket = paymentsByTicket,
                currentEtDate = currentDate
            )
        }

        val totalCollected = core.payments.sumOf { it.amount }
        val totalOutstanding = memberSummaries.sumOf { it.totalOwedAmount }
        val activeRound = core.groups.firstOrNull { it.status == "ACTIVE" }?.currentRound ?: 1

        GojeyUiState(
            gateState = sec.gate,
            language = language,
            currentEtDate = currentDate,
            currentEtTime = currentTime,
            securityConfig = sec.config,
            groups = core.groups,
            groupSummaries = groupSummaries,
            members = core.members,
            memberSummaries = memberSummaries,
            tickets = core.tickets,
            payments = core.payments,
            winners = core.winners,
            auditLogs = sec.auditLogs,
            dashboardStats = DashboardStats(
                totalGroups = core.groups.size,
                totalMembers = core.members.size,
                totalTickets = core.tickets.size,
                totalCollected = totalCollected,
                totalOutstanding = totalOutstanding,
                activeRound = activeRound
            ),
            roundCollectionByGroupId = roundStatusMap,
            failedPinAttempts = sec.failedAttempts,
            pinLockoutRemainingSec = sec.lockoutSec,
            pinError = sec.pinError
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = GojeyUiState()
    )

    init {
        evaluateSecurityGates()
        startClockTicker()
    }

    private fun startClockTicker() {
        viewModelScope.launch {
            while (true) {
                delay(15_000L)
                _nowMillis.value = System.currentTimeMillis()
            }
        }
    }

    fun evaluateSecurityGates() {
        viewModelScope.launch {
            _nowMillis.value = System.currentTimeMillis()
            val (config, integrity) = repository.initializeAndVerifySecurity()
            deviceTrusted = integrity.isTrusted
            deviceBlockReason = integrity.reason

            if (!deviceTrusted) {
                _gateState.value = AppGateState.DeviceBlocked(deviceBlockReason)
                return@launch
            }
            if (!repository.isAutoTimeEnabled()) {
                _gateState.value = AppGateState.AutoTimeBlocked
                return@launch
            }
            val current = _gateState.value
            if (current == AppGateState.Authenticated && !config.isDefaultPin) {
                return@launch
            }
            if (current == AppGateState.ForceChangeDefaultPin && config.isDefaultPin) {
                return@launch
            }
            _gateState.value = AppGateState.PinLoginRequired
        }
    }

    fun onResumeCheck() {
        _nowMillis.value = System.currentTimeMillis()
        if (!deviceTrusted) {
            _gateState.value = AppGateState.DeviceBlocked(deviceBlockReason)
            return
        }
        if (!repository.isAutoTimeEnabled()) {
            _gateState.value = AppGateState.AutoTimeBlocked
            return
        }
        if (_gateState.value == AppGateState.AutoTimeBlocked) {
            _gateState.value = AppGateState.PinLoginRequired
        }
    }

    fun submitPin(pin: String) {
        if (_lockoutSec.value > 0) return
        viewModelScope.launch {
            val valid = repository.verifyPin(pin)
            if (valid) {
                _failedAttempts.value = 0
                _pinError.value = null
                val cfg = uiState.value.securityConfig
                if (cfg == null || cfg.isDefaultPin) {
                    _gateState.value = AppGateState.ForceChangeDefaultPin
                } else {
                    _gateState.value = AppGateState.Authenticated
                }
            } else {
                val fails = _failedAttempts.value + 1
                _failedAttempts.value = fails
                _pinError.value = "WRONG_PIN"
                if (fails >= 5) {
                    startLockoutCountdown(30)
                }
            }
        }
    }

    fun unlockWithBiometric() {
        val cfg = uiState.value.securityConfig ?: return
        if (!cfg.isDefaultPin && cfg.biometricEnabled && deviceTrusted && repository.isAutoTimeEnabled()) {
            _pinError.value = null
            _failedAttempts.value = 0
            _gateState.value = AppGateState.Authenticated
        }
    }

    private fun startLockoutCountdown(seconds: Int) {
        viewModelScope.launch {
            var remaining = seconds
            while (remaining > 0) {
                _lockoutSec.value = remaining
                delay(1000L)
                remaining--
            }
            _lockoutSec.value = 0
            _failedAttempts.value = 0
        }
    }

    fun completeForcedPinChange(newPin: String, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            val saved = repository.updatePin(newPin)
            if (saved) {
                _gateState.value = AppGateState.Authenticated
            }
            onDone(saved)
        }
    }

    fun changeLanguage(language: AppLanguage) {
        viewModelScope.launch {
            repository.setLanguage(language)
        }
    }

    fun setBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setBiometricEnabled(enabled)
        }
    }

    fun verifyCurrentAndUpdatePin(currentPin: String, newPin: String, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            val currentOk = repository.verifyPin(currentPin)
            if (!currentOk) {
                onResult(false, "WRONG_CURRENT")
                return@launch
            }
            val updated = repository.updatePin(newPin)
            onResult(updated, if (updated) null else "INVALID_NEW")
        }
    }

    fun saveGroup(
        existingId: Long? = null,
        name: String,
        amountPerShare: Double,
        frequency: String,
        totalRounds: Int,
        startEtDate: EtDate,
        notes: String,
        onComplete: (Long) -> Unit
    ) {
        viewModelScope.launch {
            val id = repository.saveGroup(
                existingId = existingId,
                name = name,
                amountPerShare = amountPerShare,
                frequency = frequency,
                totalRounds = totalRounds,
                startEtDate = startEtDate,
                notes = notes
            )
            onComplete(id)
        }
    }

    fun registerMember(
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
    ) {
        viewModelScope.launch {
            val id = repository.registerMemberWithTickets(
                groupId = groupId,
                fullName = fullName,
                phoneNumber = phoneNumber,
                shareCount = shareCount,
                regEtDate = regEtDate,
                address = address,
                guarantorName = guarantorName,
                guarantorPhone = guarantorPhone,
                notes = notes
            )
            onComplete(id)
        }
    }

    fun recordPayment(
        groupId: Long,
        memberId: Long,
        ticketId: Long,
        amount: Double,
        method: String,
        onResult: (PaymentSaveResult) -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.recordPayment(
                groupId = groupId,
                memberId = memberId,
                ticketId = ticketId,
                amount = amount,
                method = method,
                language = uiState.value.language,
                currentEtDate = uiState.value.currentEtDate
            )
            onResult(res)
        }
    }

    fun selectWinner(
        groupId: Long,
        manualTicketId: Long? = null,
        onResult: (WinnerSaveResult) -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.selectWinner(
                groupId = groupId,
                manualTicketId = manualTicketId,
                language = uiState.value.language,
                currentEtDate = uiState.value.currentEtDate
            )
            onResult(res)
        }
    }

    fun lockSession() {
        _pinError.value = null
        _gateState.value = AppGateState.PinLoginRequired
    }
}
