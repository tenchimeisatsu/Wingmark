package com.wingmark.app.data

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
    ;

    internal val storageValue: String
        get() = name.lowercase()

    companion object {
        fun fromStorage(value: String?): ThemeMode =
            when (value) {
                LIGHT.storageValue -> LIGHT
                DARK.storageValue -> DARK
                else -> SYSTEM
            }
    }
}
