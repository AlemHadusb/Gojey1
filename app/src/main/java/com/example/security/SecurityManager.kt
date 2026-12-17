package com.example.security

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

data class DeviceIntegrityResult(
    val isTrusted: Boolean,
    val currentDeviceId: String,
    val deviceBindToken: String,
    val reason: String = ""
)

interface SystemGuard {
    fun isAutoTimeEnabled(context: Context): Boolean
    fun verifyDeviceAndIntegrity(
        context: Context,
        boundDeviceId: String,
        storedBindToken: String
    ): DeviceIntegrityResult
}

object DefaultSystemGuard : SystemGuard {
    private val ALLOWED_PACKAGES = setOf(
        "com.aistudio.gojeyequb.gtmwkp",
        "com.example" // Unit/Robolectric test context
    )

    override fun isAutoTimeEnabled(context: Context): Boolean {
        return try {
            val autoTime = Settings.Global.getInt(context.contentResolver, Settings.Global.AUTO_TIME, 0)
            val autoZone = Settings.Global.getInt(context.contentResolver, Settings.Global.AUTO_TIME_ZONE, 0)
            autoTime == 1 && autoZone == 1
        } catch (_: Exception) {
            false
        }
    }

    @SuppressLint("HardwareIds")
    fun readAndroidId(context: Context): String {
        val raw = try {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
        } catch (_: Exception) {
            null
        }
        return if (raw.isNullOrBlank()) "EMULATOR_LOCAL_DEVICE" else raw
    }

    @Suppress("DEPRECATION")
    fun computeSigningCertHash(context: Context): String {
        return try {
            val pm = context.packageManager
            val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
                info.signingInfo?.apkContentsSigners ?: emptyArray()
            } else {
                val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
                info.signatures ?: emptyArray()
            }
            if (signatures.isEmpty()) return "NO_SIGNER"
            val md = MessageDigest.getInstance("SHA-256")
            signatures.forEach { md.update(it.toByteArray()) }
            md.digest().joinToString("") { "%02x".format(it) }
        } catch (_: Exception) {
            "TEST_SIGNER"
        }
    }

    fun buildBindToken(deviceId: String, certHash: String, packageName: String): String {
        val input = "$deviceId|$certHash|$packageName|GOJEY_EQUB_LOCK_V1"
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun isClonedEnvironment(context: Context): Boolean {
        val pkg = context.packageName
        if (pkg !in ALLOWED_PACKAGES) return true
        val filesPath = context.filesDir?.absolutePath.orEmpty()
        // Detect dual-app / parallel space / virtual cloner containers
        val suspiciousMarkers = listOf("parallel", "virtual", "dualapp", "clone", "xender", "lbe")
        val lowerPath = filesPath.lowercase()
        if (suspiciousMarkers.any { lowerPath.contains(it) }) return true
        return false
    }

    override fun verifyDeviceAndIntegrity(
        context: Context,
        boundDeviceId: String,
        storedBindToken: String
    ): DeviceIntegrityResult {
        val currentId = readAndroidId(context)
        val certHash = computeSigningCertHash(context)
        val expectedToken = buildBindToken(currentId, certHash, context.packageName)

        if (isClonedEnvironment(context)) {
            return DeviceIntegrityResult(
                isTrusted = false,
                currentDeviceId = currentId,
                deviceBindToken = expectedToken,
                reason = "CLONED_OR_TAMPERED_PACKAGE"
            )
        }

        // First activation: not yet bound -> will bind on initial setup
        if (boundDeviceId.isBlank() || storedBindToken.isBlank()) {
            return DeviceIntegrityResult(
                isTrusted = true,
                currentDeviceId = currentId,
                deviceBindToken = expectedToken
            )
        }

        // Verify device ANDROID_ID and bind token match (blocks Xender/copied DB/APK on another device)
        val deviceMatches = boundDeviceId == currentId
        val tokenMatches = MessageDigest.isEqual(
            storedBindToken.toByteArray(Charsets.UTF_8),
            expectedToken.toByteArray(Charsets.UTF_8)
        )
        return if (deviceMatches && tokenMatches) {
            DeviceIntegrityResult(
                isTrusted = true,
                currentDeviceId = currentId,
                deviceBindToken = expectedToken
            )
        } else {
            DeviceIntegrityResult(
                isTrusted = false,
                currentDeviceId = currentId,
                deviceBindToken = expectedToken,
                reason = "DEVICE_MISMATCH"
            )
        }
    }
}

object PinCrypto {
    const val DEFAULT_PIN = "4400"
    private const val ITERATIONS = 10_000
    private const val KEY_LENGTH_BITS = 256

    fun generateSaltHex(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hashPin(pin: String, saltHex: String): String {
        val salt = saltHex.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
        return try {
            val spec = PBEKeySpec(pin.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            factory.generateSecret(spec).encoded.joinToString("") { "%02x".format(it) }
        } catch (_: Exception) {
            val md = MessageDigest.getInstance("SHA-256")
            md.update(salt)
            md.update(pin.toByteArray(Charsets.UTF_8))
            md.digest().joinToString("") { "%02x".format(it) }
        }
    }

    fun verifyPin(pin: String, saltHex: String, expectedHashHex: String): Boolean {
        if (saltHex.isBlank() || expectedHashHex.isBlank()) return false
        val actual = hashPin(pin, saltHex)
        return MessageDigest.isEqual(
            actual.toByteArray(Charsets.UTF_8),
            expectedHashHex.toByteArray(Charsets.UTF_8)
        )
    }

    fun isValidNewPin(pin: String): Boolean =
        pin.length == 4 && pin.all { it in '0'..'9' } && pin != DEFAULT_PIN
}
