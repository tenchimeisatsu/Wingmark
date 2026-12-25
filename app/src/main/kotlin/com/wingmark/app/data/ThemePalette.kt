package com.wingmark.app.data

enum class ThemePalette {
    FIELD,
    DAWN,
    NORTH,
    INK,
    ;

    internal val storageValue: String
        get() = name.lowercase()

    val titleRu: String
        get() =
            when (this) {
                FIELD -> "Полевой журнал"
                DAWN -> "Рассвет"
                NORTH -> "Север"
                INK -> "Тушь"
            }

    val subtitleRu: String
        get() =
            when (this) {
                FIELD -> "Тёплая бумага и хвоя"
                DAWN -> "Песок и терракота"
                NORTH -> "Холодный сланец и бирюза"
                INK -> "Графит и янтарь"
            }

    companion object {
        fun fromStorage(value: String?): ThemePalette =
            entries.firstOrNull { it.storageValue == value } ?: FIELD
    }
}
