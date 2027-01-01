package com.example.ui.auth

import android.content.Context
import android.content.SharedPreferences
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom

enum class BiometricAvailability {
    AVAILABLE,
    NONE_ENROLLED,
    UNAVAILABLE
}

data class PhoneAccountRecord(
    val fullName: String,
    val phoneE164: String,
    val nineDigits: String,
    val saltHex: String,
    val passwordHashHex: String
)

class AppPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    @Volatile
    private var cachedPhoneAccounts: List<PhoneAccountRecord>? = null

    fun isBiometricEnabled(): Boolean = prefs.getBoolean(KEY_BIOMETRIC_ENABLED, false)

    fun setBiometricEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BIOMETRIC_ENABLED, enabled).apply()
    }

    fun getBiometricAccountName(): String = prefs.getString(KEY_BIOMETRIC_NAME, "") ?: ""

    fun getBiometricAccountEmail(): String = prefs.getString(KEY_BIOMETRIC_EMAIL, "") ?: ""

    fun getLastAccountPhone(): String = prefs.getString(KEY_LAST_PHONE, "") ?: ""

    fun saveBiometricAccountInfo(name: String, email: String) {
        prefs.edit()
            .putString(KEY_BIOMETRIC_NAME, name.take(80))
            .putString(KEY_BIOMETRIC_EMAIL, email.take(120))
            .apply()
    }

    fun saveLastUserContact(name: String, email: String, phone: String = "") {
        prefs.edit()
            .apply {
                if (name.isNotBlank()) putString(KEY_BIOMETRIC_NAME, name.take(80))
                if (email.isNotBlank()) putString(KEY_BIOMETRIC_EMAIL, email.take(120))
                if (phone.isNotBlank()) putString(KEY_LAST_PHONE, phone.take(25))
            }
            .apply()
    }

    fun isUseSystemFont(): Boolean = prefs.getBoolean(KEY_USE_SYSTEM_FONT, false)

    fun setUseSystemFont(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_USE_SYSTEM_FONT, enabled).apply()
    }

    fun hasSeenWelcome(): Boolean = prefs.getBoolean(KEY_HAS_SEEN_WELCOME, false)

    fun setHasSeenWelcome(seen: Boolean) {
        prefs.edit().putBoolean(KEY_HAS_SEEN_WELCOME, seen).apply()
    }

    fun isBlackThemeEnabled(): Boolean = prefs.getBoolean(KEY_BLACK_THEME, false)

    fun setBlackThemeEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BLACK_THEME, enabled).apply()
    }

    fun normalizeNineDigits(rawPhone: String): String {
        val digits = rawPhone.filter { it.isDigit() }
        return when {
            digits.startsWith("251") && digits.length >= 12 -> digits.substring(3, 12)
            digits.startsWith("0") && digits.length >= 10 -> digits.substring(1, 10)
            else -> digits.take(9)
        }
    }

    fun isValidEthiopianNineDigits(nineDigits: String): Boolean =
        nineDigits.length == 9 && (nineDigits.startsWith("9") || nineDigits.startsWith("7"))

    fun registerPhoneAccount(
        fullName: String,
        rawNineDigits: String,
        password: String
    ): Result<PhoneAccountRecord> {
        val cleanName = fullName.trim().take(80)
        val nineDigits = normalizeNineDigits(rawNineDigits)
        if (cleanName.length < 2) {
            return Result.failure(IllegalArgumentException("Please enter your full name."))
        }
        if (!isValidEthiopianNineDigits(nineDigits)) {
            return Result.failure(
                IllegalArgumentException("Please enter 9 digits starting with 9 or 7 after +251 (e.g. 911223344 or 711223344).")
            )
        }
        if (password.length < 4) {
            return Result.failure(IllegalArgumentException("Password must be at least 4 characters."))
        }

        val accounts = loadPhoneAccounts().toMutableList()
        if (accounts.any { it.nineDigits == nineDigits }) {
            return Result.failure(
                IllegalStateException("An account with +251$nineDigits already exists. Please Log In instead.")
            )
        }

        val saltHex = generateSaltHex()
        val hashHex = hashPassword(password, saltHex)
        val record = PhoneAccountRecord(
            fullName = cleanName,
            phoneE164 = "+251$nineDigits",
            nineDigits = nineDigits,
            saltHex = saltHex,
            passwordHashHex = hashHex
        )
        accounts.add(record)
        savePhoneAccounts(accounts)
        setActiveLocalPhone(nineDigits)
        saveLastUserContact(name = cleanName, email = "", phone = record.phoneE164)
        return Result.success(record)
    }

    fun loginWithPhonePassword(
        rawNineDigits: String,
        password: String
    ): Result<PhoneAccountRecord> {
        val nineDigits = normalizeNineDigits(rawNineDigits)
        if (!isValidEthiopianNineDigits(nineDigits)) {
            return Result.failure(
                IllegalArgumentException("Please enter 9 digits starting with 9 or 7 after +251 (e.g. 911223344 or 711223344).")
            )
        }
        if (password.isEmpty()) {
            return Result.failure(IllegalArgumentException("Please enter your password."))
        }

        val accounts = loadPhoneAccounts()
        val match = accounts.firstOrNull { it.nineDigits == nineDigits }
            ?: return Result.failure(
                IllegalStateException("No account found for +251$nineDigits. Please tap Sign Up to create one.")
            )

        val attemptHash = hashPassword(password, match.saltHex)
        if (!constantTimeEquals(attemptHash, match.passwordHashHex)) {
            return Result.failure(IllegalArgumentException("Incorrect password for +251$nineDigits."))
        }

        setActiveLocalPhone(nineDigits)
        saveLastUserContact(name = match.fullName, email = "", phone = match.phoneE164)
        return Result.success(match)
    }

    fun resetPhonePassword(
        rawNineDigits: String,
        fullNameVerify: String,
        newPassword: String
    ): Result<Unit> {
        val nineDigits = normalizeNineDigits(rawNineDigits)
        val cleanName = fullNameVerify.trim()
        if (!isValidEthiopianNineDigits(nineDigits)) {
            return Result.failure(
                IllegalArgumentException("Enter 9 digits starting with 9 or 7 (Ethio Telecom or Safaricom).")
            )
        }
        if (cleanName.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter the full name used during registration."))
        }
        if (newPassword.length < 4) {
            return Result.failure(IllegalArgumentException("New password must be at least 4 characters."))
        }

        val accounts = loadPhoneAccounts().toMutableList()
        val idx = accounts.indexOfFirst { it.nineDigits == nineDigits }
        if (idx < 0) {
            return Result.failure(IllegalStateException("No registered account found for +251$nineDigits."))
        }
        val existing = accounts[idx]
        if (!existing.fullName.equals(cleanName, ignoreCase = true)) {
            return Result.failure(IllegalArgumentException("Full name does not match the registered account."))
        }
        val newSalt = generateSaltHex()
        val newHash = hashPassword(newPassword, newSalt)
        accounts[idx] = existing.copy(saltHex = newSalt, passwordHashHex = newHash)
        savePhoneAccounts(accounts)
        return Result.success(Unit)
    }

    fun getActiveLocalAccount(): PhoneAccountRecord? {
        val activeNine = prefs.getString(KEY_ACTIVE_LOCAL_PHONE, "") ?: ""
        if (activeNine.isBlank()) return null
        return loadPhoneAccounts().firstOrNull { it.nineDigits == activeNine }
    }

    fun setActiveLocalPhone(nineDigits: String) {
        prefs.edit().putString(KEY_ACTIVE_LOCAL_PHONE, nineDigits).apply()
    }

    fun clearActiveLocalAccount() {
        prefs.edit().remove(KEY_ACTIVE_LOCAL_PHONE).apply()
    }

    fun updateActiveLocalProfile(newName: String, newPhone: String): PhoneAccountRecord? {
        val activeNine = prefs.getString(KEY_ACTIVE_LOCAL_PHONE, "") ?: return null
        val accounts = loadPhoneAccounts().toMutableList()
        val idx = accounts.indexOfFirst { it.nineDigits == activeNine }
        if (idx < 0) return null
        val existing = accounts[idx]
        val updatedName = newName.trim().ifBlank { existing.fullName }.take(80)
        val updatedNine = normalizeNineDigits(newPhone).takeIf { isValidEthiopianNineDigits(it) } ?: existing.nineDigits
        val updated = existing.copy(
            fullName = updatedName,
            nineDigits = updatedNine,
            phoneE164 = "+251$updatedNine"
        )
        accounts[idx] = updated
        savePhoneAccounts(accounts)
        setActiveLocalPhone(updatedNine)
        saveLastUserContact(updatedName, "", updated.phoneE164)
        return updated
    }

    private fun loadPhoneAccounts(): List<PhoneAccountRecord> {
        cachedPhoneAccounts?.let { return it }
        val raw = prefs.getString(KEY_PHONE_ACCOUNTS_JSON, "[]") ?: "[]"
        val parsed = try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val phone = obj.optString("nineDigits", "")
                    val hash = obj.optString("passwordHashHex", "")
                    if (phone.isNotBlank() && hash.isNotBlank()) {
                        add(
                            PhoneAccountRecord(
                                fullName = obj.optString("fullName", "Wudu Guest"),
                                phoneE164 = obj.optString("phoneE164", "+251$phone"),
                                nineDigits = phone,
                                saltHex = obj.optString("saltHex", ""),
                                passwordHashHex = hash
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
        cachedPhoneAccounts = parsed
        return parsed
    }

    private fun savePhoneAccounts(accounts: List<PhoneAccountRecord>) {
        cachedPhoneAccounts = accounts.toList()
        val array = JSONArray()
        accounts.forEach { acc ->
            array.put(
                JSONObject().apply {
                    put("fullName", acc.fullName)
                    put("phoneE164", acc.phoneE164)
                    put("nineDigits", acc.nineDigits)
                    put("saltHex", acc.saltHex)
                    put("passwordHashHex", acc.passwordHashHex)
                }
            )
        }
        prefs.edit().putString(KEY_PHONE_ACCOUNTS_JSON, array.toString()).apply()
    }

    private fun generateSaltHex(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun hashPassword(password: String, saltHex: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$saltHex:$password".toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun constantTimeEquals(a: String, b: String): Boolean {
        if (a.length != b.length) return false
        var diff = 0
        for (i in a.indices) {
            diff = diff or (a[i].code xor b[i].code)
        }
        return diff == 0
    }

    companion object {
        private const val PREFS_NAME = "wudu_cafe_user_prefs"
        private const val KEY_BIOMETRIC_ENABLED = "biometric_enabled"
        private const val KEY_BIOMETRIC_NAME = "biometric_name"
        private const val KEY_BIOMETRIC_EMAIL = "biometric_email"
        private const val KEY_LAST_PHONE = "last_phone"
        private const val KEY_USE_SYSTEM_FONT = "use_system_font_v2"
        private const val KEY_PHONE_ACCOUNTS_JSON = "phone_accounts_json"
        private const val KEY_ACTIVE_LOCAL_PHONE = "active_local_phone"
        private const val KEY_HAS_SEEN_WELCOME = "has_seen_welcome_v1"
        private const val KEY_BLACK_THEME = "black_theme_enabled_v1"
    }
}

private const val ALLOWED_BIOMETRICS =
    BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK

fun checkBiometricAvailability(context: Context): BiometricAvailability {
    val manager = BiometricManager.from(context)
    return when (manager.canAuthenticate(ALLOWED_BIOMETRICS)) {
        BiometricManager.BIOMETRIC_SUCCESS -> BiometricAvailability.AVAILABLE
        BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricAvailability.NONE_ENROLLED
        else -> BiometricAvailability.UNAVAILABLE
    }
}

fun launchBiometricPrompt(
    activity: FragmentActivity,
    title: String,
    subtitle: String,
    onSuccess: () -> Unit,
    onError: (String) -> Unit
) {
    val availability = checkBiometricAvailability(activity)
    when (availability) {
        BiometricAvailability.NONE_ENROLLED -> {
            onError("No Fingerprint or Face Unlock enrolled on this phone. Enable one in Android Settings -> Security.")
            return
        }
        BiometricAvailability.UNAVAILABLE -> {
            onError("Biometric hardware is unavailable on this device.")
            return
        }
        BiometricAvailability.AVAILABLE -> Unit
    }

    val executor = ContextCompat.getMainExecutor(activity)
    val callback = object : BiometricPrompt.AuthenticationCallback() {
        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
            super.onAuthenticationSucceeded(result)
            onSuccess()
        }

        override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
            super.onAuthenticationError(errorCode, errString)
            if (errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON &&
                errorCode != BiometricPrompt.ERROR_USER_CANCELED
            ) {
                onError(errString.toString())
            } else {
                onError("Biometric verification cancelled.")
            }
        }
    }

    if (activity.isFinishing || activity.isDestroyed) {
        onError("Unable to open biometric prompt right now. Please tap Unlock again.")
        return
    }

    val promptInfo = BiometricPrompt.PromptInfo.Builder()
        .setTitle(title)
        .setSubtitle(subtitle)
        .setAllowedAuthenticators(ALLOWED_BIOMETRICS)
        .setNegativeButtonText("Cancel")
        .build()

    runCatching {
        BiometricPrompt(activity, executor, callback).authenticate(promptInfo)
    }.onFailure { err ->
        onError(err.message ?: "Biometric unlock unavailable on this device.")
    }
}
