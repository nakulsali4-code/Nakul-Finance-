package com.example.data

import android.content.Context
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

private val Context.appLockDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "app_lock_prefs"
)

enum class AppThemeMode(val labelGu: String) {
    SYSTEM("સિસ્ટમ"),
    LIGHT("લાઇટ"),
    DARK("ડાર્ક");

    companion object {
        fun fromRaw(raw: String?): AppThemeMode =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

enum class AppColorPalette(val labelGu: String) {
    VIBRANT("રંગબેરંગી"),
    OCEAN("શાહી વાદળી"),
    SUNSET("સૂર્યાસ્ત"),
    EMERALD("પન્ના લીલો");

    companion object {
        fun fromRaw(raw: String?): AppColorPalette =
            entries.firstOrNull { it.name == raw } ?: VIBRANT
    }
}

data class AppLockConfig(
    val isLockEnabled: Boolean = false,
    val hasPassword: Boolean = false,
    val biometricEnabled: Boolean = true,
    val setupSkipped: Boolean = false,
    val greetingName: String = DEFAULT_GREETING_NAME,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val colorPalette: AppColorPalette = AppColorPalette.VIBRANT,
    val notificationsEnabled: Boolean = true,
    val wallpaperPath: String = "",
    val wallpaperVersion: Long = 0L,
    val wallpaperDimAlpha: Float = DEFAULT_WALLPAPER_DIM,
    val customIconPath: String = "",
    val customIconVersion: Long = 0L,
    val isLoaded: Boolean = false
) {
    val hasWallpaper: Boolean
        get() = wallpaperPath.isNotBlank()

    val hasCustomIcon: Boolean
        get() = customIconPath.isNotBlank()

    companion object {
        const val DEFAULT_GREETING_NAME = "Mr. Nakul"
        const val DEFAULT_WALLPAPER_DIM = 0.76f
    }
}

class AppLockManager(private val context: Context) {

    private object Keys {
        val PASSWORD_HASH = stringPreferencesKey("password_hash")
        val PASSWORD_SALT = stringPreferencesKey("password_salt")
        val LOCK_ENABLED = booleanPreferencesKey("lock_enabled")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val SETUP_SKIPPED = booleanPreferencesKey("setup_skipped")
        val GREETING_NAME = stringPreferencesKey("greeting_name")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val COLOR_PALETTE = stringPreferencesKey("color_palette")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val WALLPAPER_PATH = stringPreferencesKey("wallpaper_path")
        val WALLPAPER_VERSION = longPreferencesKey("wallpaper_version")
        val WALLPAPER_DIM_ALPHA = floatPreferencesKey("wallpaper_dim_alpha")
        val CUSTOM_ICON_PATH = stringPreferencesKey("custom_icon_path")
        val CUSTOM_ICON_VERSION = longPreferencesKey("custom_icon_version")
    }

    val configFlow: Flow<AppLockConfig> = context.appLockDataStore.data.map { prefs ->
        val hash = prefs[Keys.PASSWORD_HASH].orEmpty()
        val salt = prefs[Keys.PASSWORD_SALT].orEmpty()
        val hasPassword = hash.isNotBlank() && salt.isNotBlank()
        val rawName = prefs[Keys.GREETING_NAME]?.trim().orEmpty()
        AppLockConfig(
            isLockEnabled = hasPassword && (prefs[Keys.LOCK_ENABLED] ?: false),
            hasPassword = hasPassword,
            biometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: true,
            setupSkipped = prefs[Keys.SETUP_SKIPPED] ?: false,
            greetingName = rawName.ifBlank { AppLockConfig.DEFAULT_GREETING_NAME },
            themeMode = AppThemeMode.fromRaw(prefs[Keys.THEME_MODE]),
            colorPalette = AppColorPalette.fromRaw(prefs[Keys.COLOR_PALETTE]),
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            wallpaperPath = prefs[Keys.WALLPAPER_PATH].orEmpty(),
            wallpaperVersion = prefs[Keys.WALLPAPER_VERSION] ?: 0L,
            wallpaperDimAlpha = (prefs[Keys.WALLPAPER_DIM_ALPHA]
                ?: AppLockConfig.DEFAULT_WALLPAPER_DIM).coerceIn(0.25f, 0.85f),
            customIconPath = prefs[Keys.CUSTOM_ICON_PATH].orEmpty(),
            customIconVersion = prefs[Keys.CUSTOM_ICON_VERSION] ?: 0L,
            isLoaded = true
        )
    }

    suspend fun setPassword(newPassword: String) {
        val clean = newPassword.trim()
        require(clean.length >= MIN_PASSWORD_LENGTH) {
            "Password must be at least $MIN_PASSWORD_LENGTH characters"
        }
        val (saltB64, hashB64) = withContext(Dispatchers.Default) {
            val salt = ByteArray(SALT_BYTES).also { SecureRandom().nextBytes(it) }
            val hash = deriveHash(clean, salt)
            Base64.encodeToString(salt, Base64.NO_WRAP) to
                Base64.encodeToString(hash, Base64.NO_WRAP)
        }
        context.appLockDataStore.edit { prefs ->
            prefs[Keys.PASSWORD_SALT] = saltB64
            prefs[Keys.PASSWORD_HASH] = hashB64
            prefs[Keys.LOCK_ENABLED] = true
            prefs[Keys.SETUP_SKIPPED] = true
        }
    }

    suspend fun verifyPassword(attempt: String): Boolean {
        val prefs = context.appLockDataStore.data.first()
        val saltB64 = prefs[Keys.PASSWORD_SALT].orEmpty()
        val storedHashB64 = prefs[Keys.PASSWORD_HASH].orEmpty()
        if (saltB64.isBlank() || storedHashB64.isBlank()) return false

        return withContext(Dispatchers.Default) {
            try {
                val salt = Base64.decode(saltB64, Base64.NO_WRAP)
                val storedHash = Base64.decode(storedHashB64, Base64.NO_WRAP)
                val computedHash = deriveHash(attempt.trim(), salt)
                MessageDigest.isEqual(computedHash, storedHash)
            } catch (_: Exception) {
                false
            }
        }
    }

    suspend fun disablePassword() {
        context.appLockDataStore.edit { prefs ->
            prefs.remove(Keys.PASSWORD_HASH)
            prefs.remove(Keys.PASSWORD_SALT)
            prefs[Keys.LOCK_ENABLED] = false
            prefs[Keys.SETUP_SKIPPED] = true
        }
    }

    suspend fun markSetupSkipped() {
        context.appLockDataStore.edit { prefs ->
            prefs[Keys.SETUP_SKIPPED] = true
        }
    }

    suspend fun updateGreetingName(name: String) {
        val cleaned = name.trim().ifBlank { AppLockConfig.DEFAULT_GREETING_NAME }
        context.appLockDataStore.edit { prefs ->
            prefs[Keys.GREETING_NAME] = cleaned
        }
    }

    suspend fun updateThemeMode(mode: AppThemeMode) {
        context.appLockDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun updateNotificationsEnabled(enabled: Boolean) {
        context.appLockDataStore.edit { prefs ->
            prefs[Keys.NOTIFICATIONS_ENABLED] = enabled
        }
    }

    suspend fun updateBiometricEnabled(enabled: Boolean) {
        context.appLockDataStore.edit { prefs ->
            prefs[Keys.BIOMETRIC_ENABLED] = enabled
        }
    }

    suspend fun updateColorPalette(palette: AppColorPalette) {
        context.appLockDataStore.edit { prefs ->
            prefs[Keys.COLOR_PALETTE] = palette.name
        }
    }

    suspend fun updateWallpaper(path: String, version: Long) {
        context.appLockDataStore.edit { prefs ->
            prefs[Keys.WALLPAPER_PATH] = path
            prefs[Keys.WALLPAPER_VERSION] = version
        }
    }

    suspend fun clearWallpaper() {
        context.appLockDataStore.edit { prefs ->
            prefs.remove(Keys.WALLPAPER_PATH)
            prefs.remove(Keys.WALLPAPER_VERSION)
        }
    }

    suspend fun updateWallpaperDim(alpha: Float) {
        context.appLockDataStore.edit { prefs ->
            prefs[Keys.WALLPAPER_DIM_ALPHA] = alpha.coerceIn(0.25f, 0.85f)
        }
    }

    suspend fun updateCustomIcon(path: String, version: Long) {
        context.appLockDataStore.edit { prefs ->
            prefs[Keys.CUSTOM_ICON_PATH] = path
            prefs[Keys.CUSTOM_ICON_VERSION] = version
        }
    }

    suspend fun clearCustomIcon() {
        context.appLockDataStore.edit { prefs ->
            prefs.remove(Keys.CUSTOM_ICON_PATH)
            prefs.remove(Keys.CUSTOM_ICON_VERSION)
        }
    }

    private fun deriveHash(password: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
        return try {
            val factory = SecretKeyFactory.getInstance(PBKDF2_ALGORITHM)
            factory.generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    companion object {
        const val MIN_PASSWORD_LENGTH = 4
        private const val PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256"
        private const val ITERATIONS = 120_000
        private const val KEY_LENGTH_BITS = 256
        private const val SALT_BYTES = 16
    }
}
