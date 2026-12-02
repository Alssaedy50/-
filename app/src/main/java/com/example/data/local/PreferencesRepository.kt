package com.example.data.local

import android.content.Context
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppThemeId
import com.example.data.model.SecurityPreferences
import com.example.data.model.ThemePreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

private val Context.appDataStore: DataStore<Preferences> by preferencesDataStore(name = "almataan_prefs")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_ID = stringPreferencesKey("theme_id")
        val CUSTOM_SEED_COLOR = longPreferencesKey("custom_seed_color")
        val CUSTOM_IS_DARK = booleanPreferencesKey("custom_is_dark")
        val LOCK_ENABLED = booleanPreferencesKey("lock_enabled")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val PASSWORD_SALT = stringPreferencesKey("password_salt")
        val PASSWORD_HASH = stringPreferencesKey("password_hash")
    }

    val themePreferences: Flow<ThemePreferences> = context.appDataStore.data.map { prefs ->
        ThemePreferences(
            themeId = AppThemeId.fromString(prefs[Keys.THEME_ID]),
            customSeedColorArgb = prefs[Keys.CUSTOM_SEED_COLOR] ?: 0xFF3A86FF,
            customIsDark = prefs[Keys.CUSTOM_IS_DARK] ?: true
        )
    }

    val securityPreferences: Flow<SecurityPreferences> = context.appDataStore.data.map { prefs ->
        val hasHash = !prefs[Keys.PASSWORD_HASH].isNullOrBlank() &&
            !prefs[Keys.PASSWORD_SALT].isNullOrBlank()
        SecurityPreferences(
            lockEnabled = (prefs[Keys.LOCK_ENABLED] ?: false) && hasHash,
            biometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: false,
            hasPassword = hasHash
        )
    }

    suspend fun setThemeId(themeId: AppThemeId) {
        context.appDataStore.edit { it[Keys.THEME_ID] = themeId.name }
    }

    suspend fun setCustomSeedColor(argb: Long) {
        context.appDataStore.edit {
            it[Keys.CUSTOM_SEED_COLOR] = argb
            it[Keys.THEME_ID] = AppThemeId.CUSTOM.name
        }
    }

    suspend fun setCustomIsDark(isDark: Boolean) {
        context.appDataStore.edit {
            it[Keys.CUSTOM_IS_DARK] = isDark
            it[Keys.THEME_ID] = AppThemeId.CUSTOM.name
        }
    }

    suspend fun setPasswordAndEnableLock(rawPassword: String, enableBiometric: Boolean) {
        val (saltB64, hashB64) = withContext(Dispatchers.Default) {
            PasswordHasher.hashPassword(rawPassword)
        }
        context.appDataStore.edit { prefs ->
            prefs[Keys.PASSWORD_SALT] = saltB64
            prefs[Keys.PASSWORD_HASH] = hashB64
            prefs[Keys.LOCK_ENABLED] = true
            prefs[Keys.BIOMETRIC_ENABLED] = enableBiometric
        }
    }

    suspend fun setLockEnabled(enabled: Boolean) {
        context.appDataStore.edit { prefs ->
            prefs[Keys.LOCK_ENABLED] = enabled
        }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.appDataStore.edit { prefs ->
            prefs[Keys.BIOMETRIC_ENABLED] = enabled
        }
    }

    suspend fun clearPasswordAndDisableLock() {
        context.appDataStore.edit { prefs ->
            prefs[Keys.LOCK_ENABLED] = false
            prefs[Keys.BIOMETRIC_ENABLED] = false
            prefs.remove(Keys.PASSWORD_SALT)
            prefs.remove(Keys.PASSWORD_HASH)
        }
    }

    suspend fun verifyPassword(rawPassword: String): Boolean {
        val prefs = context.appDataStore.data.first()
        val saltB64 = prefs[Keys.PASSWORD_SALT] ?: return false
        val hashB64 = prefs[Keys.PASSWORD_HASH] ?: return false
        return withContext(Dispatchers.Default) {
            PasswordHasher.verifyPassword(rawPassword, saltB64, hashB64)
        }
    }

    suspend fun isLockEnabledNow(): Boolean {
        return securityPreferences.first().lockEnabled
    }
}

object PasswordHasher {
    private const val ITERATIONS = 120_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16

    fun hashPassword(password: String): Pair<String, String> {
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)
        val derived = derive(password, salt)
        return Pair(
            Base64.encodeToString(salt, Base64.NO_WRAP),
            Base64.encodeToString(derived, Base64.NO_WRAP)
        )
    }

    fun verifyPassword(password: String, saltB64: String, expectedHashB64: String): Boolean {
        return try {
            val salt = Base64.decode(saltB64, Base64.NO_WRAP)
            val expectedHash = Base64.decode(expectedHashB64, Base64.NO_WRAP)
            val actualHash = derive(password, salt)
            MessageDigest.isEqual(actualHash, expectedHash)
        } catch (_: Exception) {
            false
        }
    }

    private fun derive(password: String, salt: ByteArray): ByteArray {
        val chars = password.toCharArray()
        val spec = PBEKeySpec(chars, salt, ITERATIONS, KEY_LENGTH_BITS)
        return try {
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            factory.generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
            chars.fill('\u0000')
        }
    }
}
