package com.example.data.model

enum class AppThemeId(val labelAr: String) {
    NIGHT("ليلي"),
    PAPER("ورقي"),
    EMERALD("زمردي"),
    CUSTOM("مخصص");

    companion object {
        fun fromString(value: String?): AppThemeId {
            return entries.firstOrNull { it.name == value } ?: NIGHT
        }
    }
}

data class ThemePreferences(
    val themeId: AppThemeId = AppThemeId.NIGHT,
    val customSeedColorArgb: Long = 0xFF3A86FF,
    val customIsDark: Boolean = true
)

data class SecurityPreferences(
    val lockEnabled: Boolean = false,
    val biometricEnabled: Boolean = false,
    val hasPassword: Boolean = false
)
