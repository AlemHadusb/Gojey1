package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.security.PinCrypto
import com.example.ui.components.GojeyLogo
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.CreamCard
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DangerSoft
import com.example.ui.theme.DarkGreen
import com.example.ui.theme.DeepForest
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.GoldSoft
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.tr

@Composable
fun AutoTimeBlockedScreen(
    onRecheck: () -> Unit
) {
    val context = LocalContext.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkGreen)
            .safeDrawingPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = CreamBackground),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                GojeyLogo(sizeDp = 72)
                Spacer(modifier = Modifier.height(16.dp))
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .background(DangerSoft, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.AccessTime,
                        contentDescription = null,
                        tint = DangerRed,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = tr(R.string.auto_time_blocked_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = DangerRed,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = tr(R.string.auto_time_blocked_msg),
                    style = MaterialTheme.typography.bodyLarge,
                    color = InkDark,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = {
                        val intent = Intent(Settings.ACTION_DATE_SETTINGS).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        runCatching { context.startActivity(intent) }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("open_date_settings_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldPrimary,
                        contentColor = DeepForest
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text = tr(R.string.open_date_settings),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onRecheck,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("recheck_auto_time_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(text = tr(R.string.recheck_now))
                }
            }
        }
    }
}

@Composable
fun DeviceBlockedScreen(reason: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepForest)
            .safeDrawingPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = CreamBackground),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                GojeyLogo(sizeDp = 72)
                Spacer(modifier = Modifier.height(16.dp))
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .background(DangerSoft, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = null,
                        tint = DangerRed,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = tr(R.string.device_blocked_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = DangerRed,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = tr(R.string.device_blocked_msg),
                    style = MaterialTheme.typography.bodyLarge,
                    color = InkDark,
                    textAlign = TextAlign.Center
                )
                if (reason == "CLONED_OR_TAMPERED_PACKAGE") {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = tr(R.string.device_integrity_failed),
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkMuted,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
fun PinLoginScreen(
    isDefaultPinActive: Boolean,
    biometricEnabled: Boolean,
    pinError: String?,
    lockoutSec: Int,
    onSubmitPin: (String) -> Unit,
    onBiometricSuccess: () -> Unit
) {
    val context = LocalContext.current
    var pinInput by remember { mutableStateOf("") }
    val biometricTitle = tr(R.string.use_fingerprint)
    val cancelLabel = tr(R.string.cancel_btn)
    val canUseBiometric = remember(biometricEnabled, isDefaultPinActive) {
        !isDefaultPinActive && biometricEnabled && isDeviceBiometricReady(context)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkGreen)
            .safeDrawingPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = CreamBackground),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                GojeyLogo(sizeDp = 80)
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = tr(R.string.login_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = DarkGreen,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = tr(R.string.login_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkMuted,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(20.dp))
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }.take(4)
                        pinInput = digits
                    },
                    label = { Text(tr(R.string.pin_label)) },
                    leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null, tint = DarkGreen) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    enabled = lockoutSec == 0,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pin_input")
                )
                if (lockoutSec > 0) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = tr(R.string.pin_locked_wait, lockoutSec),
                        style = MaterialTheme.typography.bodyMedium,
                        color = DangerRed
                    )
                } else if (pinError != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = tr(R.string.pin_wrong_error),
                        style = MaterialTheme.typography.bodyMedium,
                        color = DangerRed
                    )
                }
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = { onSubmitPin(pinInput) },
                    enabled = pinInput.length == 4 && lockoutSec == 0,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("unlock_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldPrimary,
                        contentColor = DeepForest
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text = tr(R.string.unlock_button),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
                if (canUseBiometric) {
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = {
                            launchBiometricPrompt(
                                context = context,
                                title = biometricTitle,
                                cancelText = cancelLabel,
                                onSuccess = onBiometricSuccess
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("biometric_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Fingerprint, contentDescription = null, tint = DarkGreen)
                            Text(text = biometricTitle, color = DarkGreen)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ForceChangePinScreen(
    onSaveNewPin: (String) -> Unit
) {
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var errorRes by remember { mutableStateOf<Int?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkGreen)
            .safeDrawingPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = CreamBackground),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .background(GoldSoft, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Security,
                        contentDescription = null,
                        tint = DarkGreen,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = tr(R.string.force_change_pin_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = DarkGreen,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = tr(R.string.force_change_pin_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkMuted,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(20.dp))
                OutlinedTextField(
                    value = newPin,
                    onValueChange = { raw ->
                        newPin = raw.filter { it.isDigit() }.take(4)
                        errorRes = null
                    },
                    label = { Text(tr(R.string.new_pin_label)) },
                    leadingIcon = { Icon(Icons.Filled.Password, contentDescription = null, tint = DarkGreen) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_pin_input")
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = { raw ->
                        confirmPin = raw.filter { it.isDigit() }.take(4)
                        errorRes = null
                    },
                    label = { Text(tr(R.string.confirm_pin_label)) },
                    leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null, tint = DarkGreen) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("confirm_pin_input")
                )
                if (errorRes != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = tr(errorRes!!),
                        style = MaterialTheme.typography.bodyMedium,
                        color = DangerRed
                    )
                }
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = {
                        when {
                            newPin.length != 4 || !newPin.all { it in '0'..'9' } ->
                                errorRes = R.string.pin_must_be_4_digits
                            newPin == PinCrypto.DEFAULT_PIN ->
                                errorRes = R.string.pin_cannot_be_default
                            newPin != confirmPin ->
                                errorRes = R.string.pin_mismatch_error
                            else -> onSaveNewPin(newPin)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("save_new_pin_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldPrimary,
                        contentColor = DeepForest
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text = tr(R.string.save_new_pin),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

private fun isDeviceBiometricReady(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
    val bm = context.getSystemService(BiometricManager::class.java) ?: return false
    return bm.canAuthenticate() == BiometricManager.BIOMETRIC_SUCCESS
}

private fun launchBiometricPrompt(
    context: Context,
    title: String,
    cancelText: String,
    onSuccess: () -> Unit
) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
    val prompt = BiometricPrompt.Builder(context)
        .setTitle(title)
        .setNegativeButton(cancelText, context.mainExecutor) { _, _ -> }
        .build()
    prompt.authenticate(
        CancellationSignal(),
        context.mainExecutor,
        object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                onSuccess()
            }
        }
    )
}
