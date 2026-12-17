package com.example.data

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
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
import com.example.security.DefaultSystemGuard
import com.example.security.DeviceIntegrityResult
import com.example.security.PinCrypto
import com.example.security.SystemGuard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.security.SecureRandom

sealed class PaymentSaveResult {
    data class Success(
        val payment: PaymentEntity,
        val remainingDebt: Double,
        val remainingUnpaidPeriods: Int
    ) : PaymentSaveResult()

    data object DuplicateDetected : PaymentSaveResult()
    data class Overpayment(val maxRemaining: Double) : PaymentSaveResult()
    data class Error(val message: String) : PaymentSaveResult()
}

sealed class WinnerSaveResult {
    data class Success(val winner: WinnerEntity) : WinnerSaveResult()
    data class RoundLocked(val collected: Int, val total: Int) : WinnerSaveResult()
    data object NoEligibleTickets : WinnerSaveResult()
    data class Error(val message: String) : WinnerSaveResult()
}

class EqubRepository(
    private val context: Context,
    private val db: GojeyDatabase,
    private val systemGuard: SystemGuard = DefaultSystemGuard
) {
    val groupsFlow: Flow<List<EqubGroupEntity>> = db.groupDao().observeAll()
    val membersFlow: Flow<List<MemberEntity>> = db.memberDao().observeAll()
    val ticketsFlow: Flow<List<TicketEntity>> = db.ticketDao().observeAll()
    val paymentsFlow: Flow<List<PaymentEntity>> = db.paymentDao().observeAll()
    val winnersFlow: Flow<List<WinnerEntity>> = db.winnerDao().observeAll()
    val securityConfigFlow: Flow<SecurityConfigEntity?> = db.securityConfigDao().observeConfig()
    val auditLogsFlow: Flow<List<AuditLogEntity>> = db.auditLogDao().observeRecent()

    fun isAutoTimeEnabled(): Boolean = systemGuard.isAutoTimeEnabled(context)

    suspend fun initializeAndVerifySecurity(): Pair<SecurityConfigEntity, DeviceIntegrityResult> =
        withContext(Dispatchers.IO) {
            var config = db.securityConfigDao().getConfigOnce()
            if (config == null) {
                val salt = PinCrypto.generateSaltHex()
                val hash = PinCrypto.hashPin(PinCrypto.DEFAULT_PIN, salt)
                val initialIntegrity = systemGuard.verifyDeviceAndIntegrity(context, "", "")
                config = SecurityConfigEntity(
                    id = 1,
                    pinSalt = salt,
                    pinHash = hash,
                    isDefaultPin = true,
                    biometricEnabled = false,
                    boundDeviceId = if (initialIntegrity.isTrusted) initialIntegrity.currentDeviceId else "",
                    deviceBindToken = if (initialIntegrity.isTrusted) initialIntegrity.deviceBindToken else "",
                    preferredLanguage = AppLanguage.TIGRINYA.code
                )
                db.securityConfigDao().upsert(config)
                recordAuditInternal("INIT_SECURITY", "Initialized default PIN hash and bound device")
                return@withContext config to initialIntegrity
            }

            val integrity = systemGuard.verifyDeviceAndIntegrity(
                context = context,
                boundDeviceId = config.boundDeviceId,
                storedBindToken = config.deviceBindToken
            )
            // Bind if legacy row lacked device ID and integrity is trusted
            if (integrity.isTrusted && config.boundDeviceId.isBlank()) {
                config = config.copy(
                    boundDeviceId = integrity.currentDeviceId,
                    deviceBindToken = integrity.deviceBindToken,
                    updatedAtMillis = System.currentTimeMillis()
                )
                db.securityConfigDao().upsert(config)
            }
            config to integrity
        }

    suspend fun verifyPin(pin: String): Boolean = withContext(Dispatchers.IO) {
        val config = db.securityConfigDao().getConfigOnce() ?: return@withContext false
        val ok = PinCrypto.verifyPin(pin, config.pinSalt, config.pinHash)
        recordAuditInternal(
            if (ok) "LOGIN_SUCCESS" else "LOGIN_FAILED",
            if (ok) "PIN login verified" else "Failed PIN attempt"
        )
        ok
    }

    suspend fun updatePin(newPin: String): Boolean = withContext(Dispatchers.IO) {
        if (!PinCrypto.isValidNewPin(newPin)) return@withContext false
        val config = db.securityConfigDao().getConfigOnce() ?: return@withContext false
        val salt = PinCrypto.generateSaltHex()
        val hash = PinCrypto.hashPin(newPin, salt)
        db.securityConfigDao().upsert(
            config.copy(
                pinSalt = salt,
                pinHash = hash,
                isDefaultPin = false,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
        recordAuditInternal("PIN_CHANGED", "User updated 4-digit security PIN")
        true
    }

    suspend fun setLanguage(language: AppLanguage) = withContext(Dispatchers.IO) {
        val config = db.securityConfigDao().getConfigOnce() ?: return@withContext
        db.securityConfigDao().upsert(
            config.copy(
                preferredLanguage = language.code,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
        recordAuditInternal("LANGUAGE_CHANGED", "Language switched to ${language.code}")
    }

    suspend fun setBiometricEnabled(enabled: Boolean) = withContext(Dispatchers.IO) {
        val config = db.securityConfigDao().getConfigOnce() ?: return@withContext
        db.securityConfigDao().upsert(
            config.copy(
                biometricEnabled = enabled,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
        recordAuditInternal("BIOMETRIC_SETTING", "Biometric unlock set to $enabled")
    }

    suspend fun saveGroup(
        existingId: Long? = null,
        name: String,
        amountPerShare: Double,
        frequency: String,
        totalRounds: Int,
        startEtDate: EtDate,
        notes: String
    ): Long = withContext(Dispatchers.IO) {
        val id = db.withTransaction {
            if (existingId == null || existingId == 0L) {
                val entity = EqubGroupEntity(
                    name = name.trim(),
                    amountPerShare = amountPerShare,
                    frequency = frequency,
                    totalRounds = totalRounds,
                    currentRound = 1,
                    startEtYear = startEtDate.year,
                    startEtMonth = startEtDate.month,
                    startEtDay = startEtDate.day,
                    startJdn = startEtDate.toJdn(),
                    status = "ACTIVE",
                    notes = notes.trim()
                )
                val newId = db.groupDao().insert(entity)
                recordAuditInternal("CREATE_GROUP", "Created group '${name.trim()}' ($amountPerShare x $totalRounds)")
                newId
            } else {
                val current = db.groupDao().getById(existingId) ?: return@withTransaction existingId
                db.groupDao().update(
                    current.copy(
                        name = name.trim(),
                        amountPerShare = amountPerShare,
                        frequency = frequency,
                        totalRounds = totalRounds,
                        startEtYear = startEtDate.year,
                        startEtMonth = startEtDate.month,
                        startEtDay = startEtDate.day,
                        startJdn = startEtDate.toJdn(),
                        notes = notes.trim()
                    )
                )
                recordAuditInternal("UPDATE_GROUP", "Updated group '${name.trim()}'")
                existingId
            }
        }
        id
    }

    suspend fun registerMemberWithTickets(
        groupId: Long,
        fullName: String,
        phoneNumber: String,
        shareCount: Int,
        regEtDate: EtDate,
        address: String,
        guarantorName: String,
        guarantorPhone: String,
        notes: String
    ): Long = withContext(Dispatchers.IO) {
        db.withTransaction {
            val member = MemberEntity(
                groupId = groupId,
                fullName = fullName.trim(),
                phoneNumber = phoneNumber.trim(),
                shareCount = shareCount,
                regEtYear = regEtDate.year,
                regEtMonth = regEtDate.month,
                regEtDay = regEtDate.day,
                regJdn = regEtDate.toJdn(),
                address = address.trim(),
                guarantorName = guarantorName.trim(),
                guarantorPhone = guarantorPhone.trim(),
                notes = notes.trim()
            )
            val memberId = db.memberDao().insert(member)

            val existingNumbers = db.ticketDao().getTicketNumbersInGroup(groupId).toHashSet()
            var nextSeq = existingNumbers.size + 1
            val tickets = mutableListOf<TicketEntity>()
            for (shareIdx in 1..shareCount) {
                var candidate: String
                do {
                    candidate = "T-${nextSeq.toString().padStart(3, '0')}"
                    nextSeq++
                } while (candidate in existingNumbers)
                existingNumbers.add(candidate)
                tickets.add(
                    TicketEntity(
                        groupId = groupId,
                        memberId = memberId,
                        ticketNumber = candidate,
                        shareIndex = shareIdx
                    )
                )
            }
            db.ticketDao().insertAll(tickets)
            recordAuditInternal(
                "REGISTER_MEMBER",
                "Registered '${fullName.trim()}' with $shareCount ticket(s) in group #$groupId"
            )
            memberId
        }
    }

    suspend fun recordPayment(
        groupId: Long,
        memberId: Long,
        ticketId: Long,
        amount: Double,
        method: String,
        language: AppLanguage,
        currentEtDate: EtDate = EthiopianCalendar.today()
    ): PaymentSaveResult = withContext(Dispatchers.IO) {
        if (amount <= 0.0) return@withContext PaymentSaveResult.Error("Invalid amount")
        db.withTransaction {
            val group = db.groupDao().getById(groupId)
                ?: return@withTransaction PaymentSaveResult.Error("Group not found")
            val member = db.memberDao().getById(memberId)
                ?: return@withTransaction PaymentSaveResult.Error("Member not found")
            val ticket = db.ticketDao().getById(ticketId)
                ?: return@withTransaction PaymentSaveResult.Error("Ticket not found")

            val now = System.currentTimeMillis()
            // Prevent accidental duplicate identical payment within 60 seconds
            val recentDup = db.paymentDao().findRecentDuplicate(
                ticketId = ticketId,
                amount = amount,
                sinceMillis = now - 60_000L
            )
            if (recentDup != null) {
                return@withTransaction PaymentSaveResult.DuplicateDetected
            }

            val existingPayments = db.paymentDao().getByTicketOnce(ticketId)
            val beforeStatus = EqubCalculations.calculateTicketStatus(
                ticket = ticket,
                member = member,
                group = group,
                paymentsForTicket = existingPayments,
                currentEtDate = currentEtDate
            )
            if (amount > beforeStatus.remainingTotalObligation + 0.01) {
                return@withTransaction PaymentSaveResult.Overpayment(beforeStatus.remainingTotalObligation)
            }

            val receiptNum = "GE-${currentEtDate.year}${currentEtDate.month.toString().padStart(2, '0')}" +
                "${currentEtDate.day.toString().padStart(2, '0')}-${(now % 100_000L).toString().padStart(5, '0')}"
            val etTime = EthiopianCalendar.formatEthiopianTime(now, language)

            val payment = PaymentEntity(
                receiptNumber = receiptNum,
                groupId = groupId,
                memberId = memberId,
                ticketId = ticketId,
                roundNumber = group.currentRound,
                amount = amount,
                method = method,
                etYear = currentEtDate.year,
                etMonth = currentEtDate.month,
                etDay = currentEtDate.day,
                etTimeFormatted = etTime,
                jdn = currentEtDate.toJdn(),
                recordedAtMillis = now
            )
            val insertedId = db.paymentDao().insert(payment)
            val savedPayment = payment.copy(id = insertedId)

            val afterStatus = EqubCalculations.calculateTicketStatus(
                ticket = ticket,
                member = member,
                group = group,
                paymentsForTicket = existingPayments + savedPayment,
                currentEtDate = currentEtDate
            )
            recordAuditInternal(
                "RECORD_PAYMENT",
                "Receipt $receiptNum: ${member.fullName} (${ticket.ticketNumber}) paid $amount via $method"
            )
            PaymentSaveResult.Success(
                payment = savedPayment,
                remainingDebt = afterStatus.owedAmount,
                remainingUnpaidPeriods = afterStatus.unpaidPeriods
            )
        }
    }

    suspend fun selectWinner(
        groupId: Long,
        manualTicketId: Long? = null,
        language: AppLanguage,
        currentEtDate: EtDate = EthiopianCalendar.today()
    ): WinnerSaveResult = withContext(Dispatchers.IO) {
        db.withTransaction {
            val group = db.groupDao().getById(groupId)
                ?: return@withTransaction WinnerSaveResult.Error("Group not found")
            val existingWinner = db.winnerDao().getByGroupAndRound(groupId, group.currentRound)
            if (existingWinner != null) {
                return@withTransaction WinnerSaveResult.Error("Round ${group.currentRound} already has a winner")
            }

            val groupTickets = db.ticketDao().getByGroupOnce(groupId)
            val allMembers = db.memberDao().getAllOnce().associateBy { it.id }
            val allPayments = db.paymentDao().getAllOnce().groupBy { it.ticketId }

            val collectionStatus = EqubCalculations.calculateRoundCollectionStatus(
                group = group,
                membersById = allMembers,
                groupTickets = groupTickets,
                paymentsByTicket = allPayments,
                currentEtDate = currentEtDate
            )

            // MANDATORY FULL COLLECTION RULE: 100% of tickets in round must be paid!
            if (!collectionStatus.isRoundFullyCollected) {
                return@withTransaction WinnerSaveResult.RoundLocked(
                    collected = collectionStatus.collectedTicketsCount,
                    total = collectionStatus.totalTickets
                )
            }

            val eligible = collectionStatus.eligibleTickets
            if (eligible.isEmpty()) {
                return@withTransaction WinnerSaveResult.NoEligibleTickets
            }

            val chosenStatus = if (manualTicketId != null) {
                eligible.firstOrNull { it.ticket.id == manualTicketId }
                    ?: return@withTransaction WinnerSaveResult.NoEligibleTickets
            } else {
                val idx = SecureRandom().nextInt(eligible.size)
                eligible[idx]
            }

            val now = System.currentTimeMillis()
            val etTime = EthiopianCalendar.formatEthiopianTime(now, language)
            val selectionMethod = if (manualTicketId != null) "MANUAL" else "RANDOM"

            val winner = WinnerEntity(
                groupId = groupId,
                memberId = chosenStatus.member.id,
                ticketId = chosenStatus.ticket.id,
                roundNumber = group.currentRound,
                payoutAmount = collectionStatus.roundPotAmount,
                selectionMethod = selectionMethod,
                etYear = currentEtDate.year,
                etMonth = currentEtDate.month,
                etDay = currentEtDate.day,
                etTimeFormatted = etTime,
                jdn = currentEtDate.toJdn(),
                recordedAtMillis = now
            )
            val winnerId = db.winnerDao().insert(winner)
            db.ticketDao().update(
                chosenStatus.ticket.copy(
                    hasWon = true,
                    wonRound = group.currentRound
                )
            )
            val nextRound = group.currentRound + 1
            val nextStatus = if (group.currentRound >= group.totalRounds) "COMPLETED" else group.status
            db.groupDao().update(
                group.copy(
                    currentRound = if (nextStatus == "COMPLETED") group.currentRound else nextRound,
                    status = nextStatus
                )
            )
            recordAuditInternal(
                "SELECT_WINNER",
                "Round ${group.currentRound} ($selectionMethod): ${chosenStatus.member.fullName} (${chosenStatus.ticket.ticketNumber}) won ${collectionStatus.roundPotAmount}"
            )
            WinnerSaveResult.Success(winner.copy(id = winnerId))
        }
    }

    suspend fun exportBackupToUri(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        try {
            val payload = buildBackupJsonString()
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(payload.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: return@withContext false
            recordAuditInternal("BACKUP_EXPORT", "Exported full offline backup")
            true
        } catch (_: Exception) {
            false
        }
    }

    suspend fun restoreBackupFromUri(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        try {
            val raw = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)
                ?.use { it.readText() } ?: return@withContext false
            restoreBackupJsonString(raw)
        } catch (_: Exception) {
            false
        }
    }

    suspend fun buildBackupJsonString(): String = withContext(Dispatchers.IO) {
        val groups = db.groupDao().getAllOnce()
        val members = db.memberDao().getAllOnce()
        val tickets = db.ticketDao().getAllOnce()
        val payments = db.paymentDao().getAllOnce()
        val winners = db.winnerDao().getAllOnce()
        val auditLogs = db.auditLogDao().getAllOnce()

        val dataObj = JSONObject().apply {
            put("schemaVersion", 1)
            put("exportedAtMillis", System.currentTimeMillis())
            put("groups", JSONArray().apply {
                groups.forEach { g ->
                    put(JSONObject().apply {
                        put("id", g.id)
                        put("name", g.name)
                        put("amountPerShare", g.amountPerShare)
                        put("frequency", g.frequency)
                        put("totalRounds", g.totalRounds)
                        put("currentRound", g.currentRound)
                        put("startEtYear", g.startEtYear)
                        put("startEtMonth", g.startEtMonth)
                        put("startEtDay", g.startEtDay)
                        put("startJdn", g.startJdn)
                        put("status", g.status)
                        put("notes", g.notes)
                        put("createdAtMillis", g.createdAtMillis)
                    })
                }
            })
            put("members", JSONArray().apply {
                members.forEach { m ->
                    put(JSONObject().apply {
                        put("id", m.id)
                        put("groupId", m.groupId)
                        put("fullName", m.fullName)
                        put("phoneNumber", m.phoneNumber)
                        put("shareCount", m.shareCount)
                        put("regEtYear", m.regEtYear)
                        put("regEtMonth", m.regEtMonth)
                        put("regEtDay", m.regEtDay)
                        put("regJdn", m.regJdn)
                        put("address", m.address)
                        put("guarantorName", m.guarantorName)
                        put("guarantorPhone", m.guarantorPhone)
                        put("notes", m.notes)
                        put("isActive", m.isActive)
                        put("createdAtMillis", m.createdAtMillis)
                    })
                }
            })
            put("tickets", JSONArray().apply {
                tickets.forEach { t ->
                    put(JSONObject().apply {
                        put("id", t.id)
                        put("groupId", t.groupId)
                        put("memberId", t.memberId)
                        put("ticketNumber", t.ticketNumber)
                        put("shareIndex", t.shareIndex)
                        put("hasWon", t.hasWon)
                        if (t.wonRound != null) put("wonRound", t.wonRound) else put("wonRound", JSONObject.NULL)
                        put("createdAtMillis", t.createdAtMillis)
                    })
                }
            })
            put("payments", JSONArray().apply {
                payments.forEach { p ->
                    put(JSONObject().apply {
                        put("id", p.id)
                        put("receiptNumber", p.receiptNumber)
                        put("groupId", p.groupId)
                        put("memberId", p.memberId)
                        put("ticketId", p.ticketId)
                        put("roundNumber", p.roundNumber)
                        put("amount", p.amount)
                        put("method", p.method)
                        put("etYear", p.etYear)
                        put("etMonth", p.etMonth)
                        put("etDay", p.etDay)
                        put("etTimeFormatted", p.etTimeFormatted)
                        put("jdn", p.jdn)
                        put("recordedAtMillis", p.recordedAtMillis)
                        put("notes", p.notes)
                    })
                }
            })
            put("winners", JSONArray().apply {
                winners.forEach { w ->
                    put(JSONObject().apply {
                        put("id", w.id)
                        put("groupId", w.groupId)
                        put("memberId", w.memberId)
                        put("ticketId", w.ticketId)
                        put("roundNumber", w.roundNumber)
                        put("payoutAmount", w.payoutAmount)
                        put("selectionMethod", w.selectionMethod)
                        put("etYear", w.etYear)
                        put("etMonth", w.etMonth)
                        put("etDay", w.etDay)
                        put("etTimeFormatted", w.etTimeFormatted)
                        put("jdn", w.jdn)
                        put("recordedAtMillis", w.recordedAtMillis)
                    })
                }
            })
            put("auditLogs", JSONArray().apply {
                auditLogs.forEach { a ->
                    put(JSONObject().apply {
                        put("id", a.id)
                        put("action", a.action)
                        put("details", a.details)
                        put("etDateFormatted", a.etDateFormatted)
                        put("etTimeFormatted", a.etTimeFormatted)
                        put("timestampMillis", a.timestampMillis)
                    })
                }
            })
        }

        val dataString = dataObj.toString()
        val checksum = sha256Hex(dataString)
        JSONObject().apply {
            put("app", "GOJEY_EQUB_BACKUP")
            put("version", 1)
            put("checksum", checksum)
            put("payload", dataObj)
        }.toString(2)
    }

    suspend fun restoreBackupJsonString(rawJson: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val root = JSONObject(rawJson)
            if (root.optString("app") != "GOJEY_EQUB_BACKUP") return@withContext false
            val payload = root.optJSONObject("payload") ?: return@withContext false
            val expectedChecksum = root.optString("checksum")
            val actualChecksum = sha256Hex(payload.toString())
            if (expectedChecksum.isBlank() || expectedChecksum != actualChecksum) {
                return@withContext false
            }

            // 1. Create automatic local safety backup before restoring
            val safetyDir = File(context.filesDir, "safety_backups").apply { mkdirs() }
            val safetyFile = File(safetyDir, "pre_restore_${System.currentTimeMillis()}.json")
            safetyFile.writeText(buildBackupJsonString(), Charsets.UTF_8)

            // 2. Parse all entities before modifying DB
            val groups = parseGroups(payload.getJSONArray("groups"))
            val members = parseMembers(payload.getJSONArray("members"))
            val tickets = parseTickets(payload.getJSONArray("tickets"))
            val payments = parsePayments(payload.getJSONArray("payments"))
            val winners = parseWinners(payload.getJSONArray("winners"))
            val logs = parseAuditLogs(payload.optJSONArray("auditLogs") ?: JSONArray())

            // 3. Apply atomically in a Room transaction
            db.withTransaction {
                db.winnerDao().deleteAll()
                db.paymentDao().deleteAll()
                db.ticketDao().deleteAll()
                db.memberDao().deleteAll()
                db.groupDao().deleteAll()
                db.auditLogDao().deleteAll()

                db.groupDao().insertAll(groups)
                db.memberDao().insertAll(members)
                db.ticketDao().insertAll(tickets)
                db.paymentDao().insertAll(payments)
                db.winnerDao().insertAll(winners)
                db.auditLogDao().insertAll(logs)
            }
            recordAuditInternal("BACKUP_RESTORE", "Restored ${groups.size} groups, ${members.size} members, ${payments.size} payments")
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun parseGroups(arr: JSONArray): List<EqubGroupEntity> = (0 until arr.length()).map { i ->
        val o = arr.getJSONObject(i)
        EqubGroupEntity(
            id = o.getLong("id"),
            name = o.getString("name"),
            amountPerShare = o.getDouble("amountPerShare"),
            frequency = o.getString("frequency"),
            totalRounds = o.getInt("totalRounds"),
            currentRound = o.getInt("currentRound"),
            startEtYear = o.getInt("startEtYear"),
            startEtMonth = o.getInt("startEtMonth"),
            startEtDay = o.getInt("startEtDay"),
            startJdn = o.getLong("startJdn"),
            status = o.getString("status"),
            notes = o.optString("notes", ""),
            createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis())
        )
    }

    private fun parseMembers(arr: JSONArray): List<MemberEntity> = (0 until arr.length()).map { i ->
        val o = arr.getJSONObject(i)
        MemberEntity(
            id = o.getLong("id"),
            groupId = o.getLong("groupId"),
            fullName = o.getString("fullName"),
            phoneNumber = o.getString("phoneNumber"),
            shareCount = o.getInt("shareCount"),
            regEtYear = o.getInt("regEtYear"),
            regEtMonth = o.getInt("regEtMonth"),
            regEtDay = o.getInt("regEtDay"),
            regJdn = o.getLong("regJdn"),
            address = o.optString("address", ""),
            guarantorName = o.optString("guarantorName", ""),
            guarantorPhone = o.optString("guarantorPhone", ""),
            notes = o.optString("notes", ""),
            isActive = o.optBoolean("isActive", true),
            createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis())
        )
    }

    private fun parseTickets(arr: JSONArray): List<TicketEntity> = (0 until arr.length()).map { i ->
        val o = arr.getJSONObject(i)
        TicketEntity(
            id = o.getLong("id"),
            groupId = o.getLong("groupId"),
            memberId = o.getLong("memberId"),
            ticketNumber = o.getString("ticketNumber"),
            shareIndex = o.getInt("shareIndex"),
            hasWon = o.optBoolean("hasWon", false),
            wonRound = if (o.isNull("wonRound")) null else o.getInt("wonRound"),
            createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis())
        )
    }

    private fun parsePayments(arr: JSONArray): List<PaymentEntity> = (0 until arr.length()).map { i ->
        val o = arr.getJSONObject(i)
        PaymentEntity(
            id = o.getLong("id"),
            receiptNumber = o.getString("receiptNumber"),
            groupId = o.getLong("groupId"),
            memberId = o.getLong("memberId"),
            ticketId = o.getLong("ticketId"),
            roundNumber = o.getInt("roundNumber"),
            amount = o.getDouble("amount"),
            method = o.getString("method"),
            etYear = o.getInt("etYear"),
            etMonth = o.getInt("etMonth"),
            etDay = o.getInt("etDay"),
            etTimeFormatted = o.getString("etTimeFormatted"),
            jdn = o.getLong("jdn"),
            recordedAtMillis = o.optLong("recordedAtMillis", System.currentTimeMillis()),
            notes = o.optString("notes", "")
        )
    }

    private fun parseWinners(arr: JSONArray): List<WinnerEntity> = (0 until arr.length()).map { i ->
        val o = arr.getJSONObject(i)
        WinnerEntity(
            id = o.getLong("id"),
            groupId = o.getLong("groupId"),
            memberId = o.getLong("memberId"),
            ticketId = o.getLong("ticketId"),
            roundNumber = o.getInt("roundNumber"),
            payoutAmount = o.getDouble("payoutAmount"),
            selectionMethod = o.getString("selectionMethod"),
            etYear = o.getInt("etYear"),
            etMonth = o.getInt("etMonth"),
            etDay = o.getInt("etDay"),
            etTimeFormatted = o.getString("etTimeFormatted"),
            jdn = o.getLong("jdn"),
            recordedAtMillis = o.optLong("recordedAtMillis", System.currentTimeMillis())
        )
    }

    private fun parseAuditLogs(arr: JSONArray): List<AuditLogEntity> = (0 until arr.length()).map { i ->
        val o = arr.getJSONObject(i)
        AuditLogEntity(
            id = o.getLong("id"),
            action = o.getString("action"),
            details = o.getString("details"),
            etDateFormatted = o.getString("etDateFormatted"),
            etTimeFormatted = o.getString("etTimeFormatted"),
            timestampMillis = o.optLong("timestampMillis", System.currentTimeMillis())
        )
    }

    private suspend fun recordAuditInternal(action: String, details: String) {
        val now = System.currentTimeMillis()
        val etDate = EthiopianCalendar.fromMillis(now)
        val etTime = EthiopianCalendar.formatEthiopianTime(now, AppLanguage.ENGLISH)
        db.auditLogDao().insert(
            AuditLogEntity(
                action = action,
                details = details,
                etDateFormatted = etDate.formatNumeric(),
                etTimeFormatted = etTime,
                timestampMillis = now
            )
        )
    }

    private fun sha256Hex(input: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(input.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
}
