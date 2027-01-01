package com.wingmark.app.domain.catalog

import com.wingmark.core.model.BreedingStatus

/**
 * Фильтры справочника по полям каталога и признакам traits.
 * Внутри группы — ИЛИ, между группами — И.
 */
data class CatalogBrowseFilter(
    val sizes: Set<String> = emptySet(),
    val habitats: Set<String> = emptySet(),
    val colors: Set<String> = emptySet(),
    val beaks: Set<String> = emptySet(),
    val breedingStatuses: Set<BreedingStatus> = emptySet(),
    val families: Set<String> = emptySet(),
) {
    val isActive: Boolean
        get() =
            sizes.isNotEmpty() ||
                habitats.isNotEmpty() ||
                colors.isNotEmpty() ||
                beaks.isNotEmpty() ||
                breedingStatuses.isNotEmpty() ||
                families.isNotEmpty()

    val activeGroupCount: Int
        get() =
            listOf(
                sizes,
                habitats,
                colors,
                beaks,
                breedingStatuses,
                families,
            ).count { it.isNotEmpty() }

    fun toggleSize(value: String): CatalogBrowseFilter = copy(sizes = sizes.toggle(value))

    fun toggleHabitat(value: String): CatalogBrowseFilter = copy(habitats = habitats.toggle(value))

    fun toggleColor(value: String): CatalogBrowseFilter = copy(colors = colors.toggle(value))

    fun toggleBeak(value: String): CatalogBrowseFilter = copy(beaks = beaks.toggle(value))

    fun toggleBreedingStatus(value: BreedingStatus): CatalogBrowseFilter =
        copy(breedingStatuses = breedingStatuses.toggle(value))

    fun toggleFamily(value: String): CatalogBrowseFilter = copy(families = families.toggle(value))
}

private fun <T> Set<T>.toggle(value: T): Set<T> =
    if (value in this) {
        this - value
    } else {
        this + value
    }
