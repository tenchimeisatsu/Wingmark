package com.wingmark.app.catalog

fun familyLabelRu(familyRu: String): String =
    when (familyRu) {
        "Цистиколы" -> "Цистиколовые"
        "Усатые" -> "Усатые синицы"
        "Тундряные" -> "Подорожниковые"
        "Колибри" -> "Колибриевые"
        "Яканы" -> "Якановые"
        else -> familyRu
    }
