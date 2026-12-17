package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.AppGateState
import com.example.ui.GojeyViewModel
import com.example.ui.LocalAppLanguage
import com.example.ui.LocalAppResources
import com.example.ui.components.GojeyBottomNavBar
import com.example.ui.components.MainTab
import com.example.ui.localizedResources
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AutoTimeBlockedScreen
import com.example.ui.screens.BackupRestoreScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DeviceBlockedScreen
import com.example.ui.screens.ForceChangePinScreen
import com.example.ui.screens.GroupsScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.MembersScreen
import com.example.ui.screens.MoreMenuScreen
import com.example.ui.screens.MoreSubRoute
import com.example.ui.screens.PaymentFlowScreen
import com.example.ui.screens.PinLoginScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WinnerSelectionScreen
import com.example.ui.theme.DarkGreen
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.GojeyEqubTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GojeyEqubTheme {
                GojeyEqubRootApp()
            }
        }
    }
}

@Composable
fun GojeyEqubRootApp(
    viewModel: GojeyViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Re-check Automatic Date & Time and integrity whenever user returns from Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onResumeCheck()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val localizedRes = remember(uiState.language, context) {
        context.localizedResources(uiState.language)
    }

    CompositionLocalProvider(
        LocalAppResources provides localizedRes,
        LocalAppLanguage provides uiState.language
    ) {
        when (val gate = uiState.gateState) {
            AppGateState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(DarkGreen),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = GoldPrimary)
                }
            }

            is AppGateState.DeviceBlocked -> {
                DeviceBlockedScreen(reason = gate.reason)
            }

            AppGateState.AutoTimeBlocked -> {
                AutoTimeBlockedScreen(onRecheck = { viewModel.onResumeCheck() })
            }

            AppGateState.PinLoginRequired -> {
                PinLoginScreen(
                    isDefaultPinActive = uiState.securityConfig?.isDefaultPin ?: true,
                    biometricEnabled = uiState.securityConfig?.biometricEnabled ?: false,
                    pinError = uiState.pinError,
                    lockoutSec = uiState.pinLockoutRemainingSec,
                    onSubmitPin = { viewModel.submitPin(it) },
                    onBiometricSuccess = { viewModel.unlockWithBiometric() }
                )
            }

            AppGateState.ForceChangeDefaultPin -> {
                ForceChangePinScreen(
                    onSaveNewPin = { newPin ->
                        viewModel.completeForcedPinChange(newPin) {}
                    }
                )
            }

            AppGateState.Authenticated -> {
                var currentTab by remember { mutableStateOf(MainTab.DASHBOARD) }
                var moreSubRoute by remember { mutableStateOf(MoreSubRoute.MENU) }
                var quickAddMemberPending by remember { mutableStateOf(false) }

                Scaffold(
                    bottomBar = {
                        GojeyBottomNavBar(
                            currentTab = currentTab,
                            onSelectTab = { tab ->
                                currentTab = tab
                                if (tab == MainTab.MORE) {
                                    moreSubRoute = MoreSubRoute.MENU
                                }
                            }
                        )
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = innerPadding.calculateBottomPadding())
                    ) {
                        when (currentTab) {
                            MainTab.DASHBOARD -> DashboardScreen(
                                uiState = uiState,
                                onOpenSettings = {
                                    currentTab = MainTab.MORE
                                    moreSubRoute = MoreSubRoute.SETTINGS
                                },
                                onQuickAddMember = {
                                    quickAddMemberPending = true
                                    currentTab = MainTab.MEMBERS
                                },
                                onQuickRecordPayment = {
                                    currentTab = MainTab.PAYMENTS
                                },
                                onViewAllPayments = {
                                    currentTab = MainTab.MORE
                                    moreSubRoute = MoreSubRoute.HISTORY
                                }
                            )

                            MainTab.GROUPS -> GroupsScreen(
                                uiState = uiState,
                                onSaveGroup = { existingId, name, amount, freq, rounds, startDate, notes, onComplete ->
                                    viewModel.saveGroup(existingId, name, amount, freq, rounds, startDate, notes, onComplete)
                                }
                            )

                            MainTab.MEMBERS -> MembersScreen(
                                uiState = uiState,
                                openAddImmediately = quickAddMemberPending,
                                onConsumeQuickAdd = { quickAddMemberPending = false },
                                onRegisterMember = { gid, name, phone, shares, regDate, addr, gName, gPhone, notes, onComplete ->
                                    viewModel.registerMember(gid, name, phone, shares, regDate, addr, gName, gPhone, notes, onComplete)
                                }
                            )

                            MainTab.PAYMENTS -> PaymentFlowScreen(
                                uiState = uiState,
                                onRecordPayment = { gid, mid, tid, amt, method, onRes ->
                                    viewModel.recordPayment(gid, mid, tid, amt, method, onRes)
                                }
                            )

                            MainTab.MORE -> when (moreSubRoute) {
                                MoreSubRoute.MENU -> MoreMenuScreen(
                                    onNavigate = { moreSubRoute = it }
                                )

                                MoreSubRoute.WINNER -> WinnerSelectionScreen(
                                    uiState = uiState,
                                    onBack = { moreSubRoute = MoreSubRoute.MENU },
                                    onConfirmWinner = { gid, manualTid, onRes ->
                                        viewModel.selectWinner(gid, manualTid, onRes)
                                    }
                                )

                                MoreSubRoute.HISTORY -> HistoryScreen(
                                    uiState = uiState,
                                    onBack = { moreSubRoute = MoreSubRoute.MENU }
                                )

                                MoreSubRoute.REPORTS -> ReportsScreen(
                                    uiState = uiState,
                                    onBack = { moreSubRoute = MoreSubRoute.MENU }
                                )

                                MoreSubRoute.SETTINGS -> SettingsScreen(
                                    uiState = uiState,
                                    onBack = { moreSubRoute = MoreSubRoute.MENU },
                                    onSelectLanguage = { viewModel.changeLanguage(it) },
                                    onToggleBiometric = { viewModel.setBiometricEnabled(it) },
                                    onChangePin = { cur, newP, onRes ->
                                        viewModel.verifyCurrentAndUpdatePin(cur, newP, onRes)
                                    }
                                )

                                MoreSubRoute.BACKUP -> BackupRestoreScreen(
                                    uiState = uiState,
                                    repository = viewModel.repository,
                                    onBack = { moreSubRoute = MoreSubRoute.MENU }
                                )

                                MoreSubRoute.ABOUT -> AboutScreen(
                                    onBack = { moreSubRoute = MoreSubRoute.MENU }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
