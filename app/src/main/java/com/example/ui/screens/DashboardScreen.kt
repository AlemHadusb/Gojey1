package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.EqubCalculations
import com.example.domain.EtDate
import com.example.ui.GojeyUiState
import com.example.ui.components.GojeyLogo
import com.example.ui.components.SectionCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.CreamCard
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DangerSoft
import com.example.ui.theme.DarkGreen
import com.example.ui.theme.DarkGreenContainer
import com.example.ui.theme.DeepForest
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.GoldSoft
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.LightGreen
import com.example.ui.theme.LightGreenSoft
import com.example.ui.tr

@Composable
fun DashboardScreen(
    uiState: GojeyUiState,
    onOpenSettings: () -> Unit,
    onQuickAddMember: () -> Unit,
    onQuickRecordPayment: () -> Unit,
    onViewAllPayments: () -> Unit
) {
    val stats = uiState.dashboardStats
    val groupsById = uiState.groups.associateBy { it.id }
    val membersById = uiState.members.associateBy { it.id }
    val recentPayments = uiState.payments.take(3)
    val currency = tr(R.string.currency_birr)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBackground),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            // Dark Green Header with Official Logo, Ethiopian Date & Time, Active Round, Settings Icon
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        DarkGreen,
                        RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 18.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            GojeyLogo(sizeDp = 50)
                            Column {
                                Text(
                                    text = tr(R.string.app_name),
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${uiState.currentEtDate.formatNumeric()} • ${uiState.currentEtTime}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = GoldPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("dashboard_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Settings,
                                contentDescription = tr(R.string.menu_settings),
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(
                            text = tr(R.string.active_round_badge, stats.activeRound),
                            containerColor = DarkGreenContainer,
                            contentColor = GoldPrimary
                        )
                        Text(
                            text = uiState.currentEtDate.formatWithMonthName(uiState.language),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(16.dp))
            // 5 Key Stat Cards
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DashboardStatCard(
                        title = tr(R.string.stat_total_groups),
                        value = stats.totalGroups.toString(),
                        icon = Icons.Filled.Groups,
                        iconTint = DarkGreen,
                        iconBg = LightGreenSoft,
                        modifier = Modifier.weight(1f)
                    )
                    DashboardStatCard(
                        title = tr(R.string.stat_total_members),
                        value = stats.totalMembers.toString(),
                        icon = Icons.Filled.People,
                        iconTint = DarkGreen,
                        iconBg = LightGreenSoft,
                        modifier = Modifier.weight(1f)
                    )
                }

                DashboardStatCard(
                    title = tr(R.string.stat_total_tickets),
                    value = stats.totalTickets.toString(),
                    icon = Icons.Filled.ConfirmationNumber,
                    iconTint = DarkGreen,
                    iconBg = GoldSoft,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DashboardStatCard(
                        title = tr(R.string.stat_total_collected),
                        value = "${EqubCalculations.formatMoney(stats.totalCollected)} $currency",
                        icon = Icons.Filled.AccountBalanceWallet,
                        iconTint = LightGreen,
                        iconBg = LightGreenSoft,
                        valueColor = DarkGreen,
                        modifier = Modifier.weight(1f)
                    )
                    DashboardStatCard(
                        title = tr(R.string.stat_total_outstanding),
                        value = "${EqubCalculations.formatMoney(stats.totalOutstanding)} $currency",
                        icon = Icons.Filled.WarningAmber,
                        iconTint = DangerRed,
                        iconBg = DangerSoft,
                        valueColor = if (stats.totalOutstanding > 0) DangerRed else DarkGreen,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(16.dp))
            // 2 Large Quick Action Buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onQuickAddMember,
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .testTag("quick_add_member_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DarkGreen,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.PersonAdd,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = tr(R.string.quick_add_member),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Button(
                    onClick = onQuickRecordPayment,
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .testTag("quick_record_payment_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldPrimary,
                        contentColor = DeepForest
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Payments,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = tr(R.string.quick_record_payment),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(20.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tr(R.string.recent_activity),
                    style = MaterialTheme.typography.titleLarge,
                    color = InkDark
                )
                TextButton(
                    onClick = onViewAllPayments,
                    modifier = Modifier.testTag("dashboard_view_all_button")
                ) {
                    Text(
                        text = tr(R.string.view_all),
                        color = DarkGreen,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (recentPayments.isEmpty()) {
                    SectionCard {
                        Text(
                            text = tr(R.string.no_recent_payments),
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkMuted
                        )
                    }
                } else {
                    recentPayments.forEach { payment ->
                        val memberName = membersById[payment.memberId]?.fullName ?: "-"
                        val groupName = groupsById[payment.groupId]?.name ?: "-"
                        val etDateStr = EtDate(payment.etYear, payment.etMonth, payment.etDay).formatNumeric()
                        SectionCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = memberName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = InkDark,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "$groupName • $etDateStr",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = InkMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "${EqubCalculations.formatMoney(payment.amount)} $currency",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = DarkGreen
                                    )
                                    StatusPill(
                                        text = payment.method,
                                        containerColor = LightGreenSoft,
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

@Composable
private fun DashboardStatCard(
    title: String,
    value: String,
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    valueColor: Color = InkDark,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = CreamCard),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(iconBg, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = InkMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
