package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.People
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.AppLanguage
import com.example.domain.EtDate
import com.example.domain.EthiopianCalendar
import com.example.ui.LocalAppLanguage
import com.example.ui.theme.CreamBorder
import com.example.ui.theme.CreamCard
import com.example.ui.theme.CreamSurface
import com.example.ui.theme.DarkGreen
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.GoldSoft
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.LightGreenSoft
import com.example.ui.tr

enum class MainTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    DASHBOARD("dashboard", R.string.nav_dashboard, Icons.Filled.Dashboard, Icons.Outlined.Dashboard, "nav_dashboard"),
    GROUPS("groups", R.string.nav_groups, Icons.Filled.Groups, Icons.Outlined.Groups, "nav_groups"),
    MEMBERS("members", R.string.nav_members, Icons.Filled.People, Icons.Outlined.People, "nav_members"),
    PAYMENTS("payments", R.string.nav_payments, Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_payments"),
    MORE("more", R.string.nav_more, Icons.Filled.MoreHoriz, Icons.Outlined.MoreHoriz, "nav_more")
}

@Composable
fun GojeyLogo(sizeDp: Int = 44, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(id = R.drawable.img_gojey_official_logo),
        contentDescription = tr(R.string.app_name),
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .border(1.5.dp, GoldPrimary, CircleShape)
    )
}

@Composable
fun GojeyBottomNavBar(
    currentTab: MainTab,
    onSelectTab: (MainTab) -> Unit
) {
    NavigationBar(
        containerColor = DarkGreen,
        contentColor = Color.White,
        tonalElevation = 8.dp,
        modifier = Modifier.navigationBarsPadding()
    ) {
        MainTab.entries.forEach { tab ->
            val selected = tab == currentTab
            NavigationBarItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                alwaysShowLabel = true,
                modifier = Modifier.testTag(tab.testTag),
                icon = {
                    Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = tr(tab.labelRes)
                    )
                },
                label = {
                    Text(
                        text = tr(tab.labelRes),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = DarkGreen,
                    selectedTextColor = GoldPrimary,
                    indicatorColor = GoldPrimary,
                    unselectedIconColor = Color.White.copy(alpha = 0.8f),
                    unselectedTextColor = Color.White.copy(alpha = 0.8f)
                )
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EthiopianDateInputCard(
    label: String,
    date: EtDate,
    onDateChanged: (EtDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    var dayText by remember(date) { mutableStateOf(date.day.toString()) }
    var yearText by remember(date) { mutableStateOf(date.year.toString()) }
    var selectedMonth by remember(date) { mutableStateOf(date.month) }
    var monthExpanded by remember { mutableStateOf(false) }

    val parsedDay = dayText.toIntOrNull() ?: 0
    val parsedYear = yearText.toIntOrNull() ?: 0
    val isValid = EthiopianCalendar.isValid(parsedYear, selectedMonth, parsedDay)

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CreamSurface),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.CalendarMonth,
                    contentDescription = null,
                    tint = DarkGreen,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleMedium,
                    color = InkDark
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = dayText,
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }.take(2)
                        dayText = digits
                        val d = digits.toIntOrNull() ?: return@OutlinedTextField
                        val y = yearText.toIntOrNull() ?: date.year
                        if (EthiopianCalendar.isValid(y, selectedMonth, d)) {
                            onDateChanged(EtDate(y, selectedMonth, d))
                        }
                    },
                    label = { Text(tr(R.string.et_day)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(0.26f),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = CreamCard,
                        unfocusedContainerColor = CreamCard
                    )
                )

                ExposedDropdownMenuBox(
                    expanded = monthExpanded,
                    onExpandedChange = { monthExpanded = !monthExpanded },
                    modifier = Modifier.weight(0.44f)
                ) {
                    OutlinedTextField(
                        value = "${selectedMonth.toString().padStart(2, '0')} - ${EthiopianCalendar.monthName(selectedMonth, lang)}",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(tr(R.string.et_month)) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = monthExpanded) },
                        singleLine = true,
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = CreamCard,
                            unfocusedContainerColor = CreamCard
                        )
                    )
                    ExposedDropdownMenu(
                        expanded = monthExpanded,
                        onDismissRequest = { monthExpanded = false }
                    ) {
                        (1..13).forEach { m ->
                            DropdownMenuItem(
                                text = {
                                    Text("${m.toString().padStart(2, '0')} - ${EthiopianCalendar.monthName(m, lang)}")
                                },
                                onClick = {
                                    selectedMonth = m
                                    monthExpanded = false
                                    val y = yearText.toIntOrNull() ?: date.year
                                    val maxD = EthiopianCalendar.daysInMonth(y, m)
                                    val safeDay = (dayText.toIntOrNull() ?: date.day).coerceIn(1, maxD)
                                    dayText = safeDay.toString()
                                    if (EthiopianCalendar.isValid(y, m, safeDay)) {
                                        onDateChanged(EtDate(y, m, safeDay))
                                    }
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = yearText,
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }.take(4)
                        yearText = digits
                        val y = digits.toIntOrNull() ?: return@OutlinedTextField
                        val d = dayText.toIntOrNull() ?: date.day
                        if (EthiopianCalendar.isValid(y, selectedMonth, d)) {
                            onDateChanged(EtDate(y, selectedMonth, d))
                        }
                    },
                    label = { Text(tr(R.string.et_year)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(0.30f),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = CreamCard,
                        unfocusedContainerColor = CreamCard
                    )
                )
            }
            if (!isValid) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = tr(R.string.et_date_invalid),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            } else {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    color = LightGreenSoft,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = date.formatWithMonthName(lang),
                        style = MaterialTheme.typography.labelMedium,
                        color = DarkGreen,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(containerColor, RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun SectionCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val mod = if (onClick != null) {
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    } else {
        modifier.fillMaxWidth()
    }
    Card(
        modifier = mod.border(1.dp, CreamBorder, RoundedCornerShape(18.dp)),
        colors = CardDefaults.cardColors(containerColor = CreamCard),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Box(modifier = Modifier.padding(16.dp)) {
            content()
        }
    }
}
