package com.wingmark.app.data

enum class ThemePalette {
    FIELD,
    DAWN,
    NORTH,
    INK,
    CAPPUCCINO,
    BERRY,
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
                CAPPUCCINO -> "Капучино"
                BERRY -> "Ягода"
            }

    val subtitleRu: String
        get() =
            when (this) {
                FIELD -> "Тёплая бумага и хвоя"
                DAWN -> "Песок и терракота"
                NORTH -> "Холодный сланец и бирюза"
                INK -> "Графит и янтарь"
                CAPPUCCINO -> "Кофе, сливки и карамель"
                BERRY -> "Черника и тёплая бумага"
            }

    companion object {
        fun fromStorage(value: String?): ThemePalette =
            entries.firstOrNull { it.storageValue == value } ?: FIELD
    }
}
