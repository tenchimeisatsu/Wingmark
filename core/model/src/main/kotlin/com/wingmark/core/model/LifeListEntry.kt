package com.wingmark.core.model

/** Строка life list: вид из каталога + агрегаты по наблюдениям пользователя. */
data class LifeListEntry(
    val species: Species,
    val sightingCount: Int,
    val lastSeen: Long,
)
