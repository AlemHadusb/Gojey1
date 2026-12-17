package com.example.domain

import com.example.data.db.EqubGroupEntity
import com.example.data.db.MemberEntity
import com.example.data.db.PaymentEntity
import com.example.data.db.TicketEntity
import kotlin.math.ceil
import kotlin.math.max

data class TicketFinancialStatus(
    val ticket: TicketEntity,
    val member: MemberEntity,
    val group: EqubGroupEntity,
    val totalPaid: Double,
    val expectedPeriods: Int,
    val paidPeriods: Int,
    val unpaidPeriods: Int,
    val owedAmount: Double,
    val remainingTotalObligation: Double,
    val isCurrentRoundPaid: Boolean
)

data class MemberFinancialSummary(
    val member: MemberEntity,
    val group: EqubGroupEntity,
    val ticketStatuses: List<TicketFinancialStatus>,
    val totalPaid: Double,
    val totalUnpaidPeriods: Int,
    val totalOwedAmount: Double
)

data class GroupSummary(
    val group: EqubGroupEntity,
    val memberCount: Int,
    val ticketCount: Int,
    val totalCollected: Double,
    val totalOutstanding: Double
)

data class GroupRoundCollectionStatus(
    val group: EqubGroupEntity,
    val currentRound: Int,
    val totalTickets: Int,
    val collectedTicketsCount: Int,
    val unpaidTickets: List<TicketFinancialStatus>,
    val eligibleTickets: List<TicketFinancialStatus>,
    val isRoundFullyCollected: Boolean,
    val roundPotAmount: Double
)

object EqubCalculations {

    fun parseFrequency(raw: String): EqubFrequency = when (raw.uppercase()) {
        "WEEKLY" -> EqubFrequency.WEEKLY
        "MONTHLY" -> EqubFrequency.MONTHLY
        else -> EqubFrequency.DAILY
    }

    fun calculateTicketStatus(
        ticket: TicketEntity,
        member: MemberEntity,
        group: EqubGroupEntity,
        paymentsForTicket: List<PaymentEntity>,
        currentEtDate: EtDate
    ): TicketFinancialStatus {
        val frequency = parseFrequency(group.frequency)
        val regDate = EtDate(member.regEtYear, member.regEtMonth, member.regEtDay)
        val expectedPeriods = EthiopianCalendar.elapsedPeriods(
            currentDate = currentEtDate,
            startDate = regDate,
            frequency = frequency,
            maxRounds = group.totalRounds
        )
        val totalPaid = paymentsForTicket.sumOf { it.amount }
        val shareAmount = group.amountPerShare.coerceAtLeast(0.01)
        val expectedAmount = expectedPeriods * shareAmount
        val owedAmount = max(0.0, expectedAmount - totalPaid)
        val paidPeriods = (totalPaid / shareAmount).toInt()
        val unpaidPeriods = if (owedAmount <= 0.009) 0 else ceil(owedAmount / shareAmount).toInt()

        val totalCycleObligation = group.totalRounds * shareAmount
        val remainingTotalObligation = max(0.0, totalCycleObligation - totalPaid)

        // Current round is paid if cumulative paid covers up to currentRound * amountPerShare
        val requiredForCurrentRound = group.currentRound * shareAmount
        val isCurrentRoundPaid = totalPaid + 0.009 >= requiredForCurrentRound

        return TicketFinancialStatus(
            ticket = ticket,
            member = member,
            group = group,
            totalPaid = totalPaid,
            expectedPeriods = expectedPeriods,
            paidPeriods = paidPeriods,
            unpaidPeriods = unpaidPeriods,
            owedAmount = owedAmount,
            remainingTotalObligation = remainingTotalObligation,
            isCurrentRoundPaid = isCurrentRoundPaid
        )
    }

    fun calculateMemberSummary(
        member: MemberEntity,
        group: EqubGroupEntity,
        tickets: List<TicketEntity>,
        paymentsByTicket: Map<Long, List<PaymentEntity>>,
        currentEtDate: EtDate
    ): MemberFinancialSummary {
        val statuses = tickets.map { ticket ->
            calculateTicketStatus(
                ticket = ticket,
                member = member,
                group = group,
                paymentsForTicket = paymentsByTicket[ticket.id].orEmpty(),
                currentEtDate = currentEtDate
            )
        }
        return MemberFinancialSummary(
            member = member,
            group = group,
            ticketStatuses = statuses,
            totalPaid = statuses.sumOf { it.totalPaid },
            totalUnpaidPeriods = statuses.sumOf { it.unpaidPeriods },
            totalOwedAmount = statuses.sumOf { it.owedAmount }
        )
    }

    fun calculateRoundCollectionStatus(
        group: EqubGroupEntity,
        membersById: Map<Long, MemberEntity>,
        groupTickets: List<TicketEntity>,
        paymentsByTicket: Map<Long, List<PaymentEntity>>,
        currentEtDate: EtDate
    ): GroupRoundCollectionStatus {
        val statuses = groupTickets.mapNotNull { ticket ->
            val member = membersById[ticket.memberId] ?: return@mapNotNull null
            calculateTicketStatus(
                ticket = ticket,
                member = member,
                group = group,
                paymentsForTicket = paymentsByTicket[ticket.id].orEmpty(),
                currentEtDate = currentEtDate
            )
        }
        val unpaid = statuses.filter { !it.isCurrentRoundPaid }
        val collectedCount = statuses.size - unpaid.size
        val eligible = statuses.filter { !it.ticket.hasWon }
        val isFullyCollected = statuses.isNotEmpty() && unpaid.isEmpty()

        return GroupRoundCollectionStatus(
            group = group,
            currentRound = group.currentRound,
            totalTickets = statuses.size,
            collectedTicketsCount = collectedCount,
            unpaidTickets = unpaid,
            eligibleTickets = eligible,
            isRoundFullyCollected = isFullyCollected,
            roundPotAmount = statuses.size * group.amountPerShare
        )
    }

    fun formatMoney(amount: Double): String {
        val rounded = if (amount % 1.0 == 0.0) amount.toLong().toString() else "%.2f".format(amount)
        // Add clean thousands separator
        val parts = rounded.split(".")
        val intPart = parts[0].reversed().chunked(3).joinToString(",").reversed()
        return if (parts.size == 2) "$intPart.${parts[1]}" else intPart
    }
}
