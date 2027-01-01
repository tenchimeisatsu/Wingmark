package com.wingmark.app.catalog

import com.wingmark.app.domain.manual.SpeciesTraitKeys
import com.wingmark.core.model.BreedingStatus
import com.wingmark.core.model.Species

/** Подписи признаков каталога для карточки вида. */
object SpeciesTraitLabels {
    fun size(values: Set<String>): String? =
        values.mapNotNull { SIZE[it] }.distinct().joinToString(", ").ifBlank { null }

    fun beak(values: Set<String>): String? =
        values.mapNotNull { BEAK[it] }.distinct().joinToString(", ").ifBlank { null }

    fun habitat(values: Set<String>): String? =
        values.mapNotNull { HABITAT[it] }.distinct().joinToString(", ").ifBlank { null }

    fun colors(values: Set<String>): String? =
        values.mapNotNull { COLOR[it] }.distinct().joinToString(", ").ifBlank { null }

    fun breedingStatus(species: Species): String = breedingStatus(species.breedingStatus)

    fun breedingStatus(status: BreedingStatus): String =
        when (status) {
            BreedingStatus.NESTING -> "Гнездится в России"
            BreedingStatus.MIGRANT -> "Пролётный вид"
            BreedingStatus.VAGRANT -> "Залётный вид"
            BreedingStatus.EXTINCT_LOCAL -> "Локально исчезнувший"
        }

    fun sizeLabel(value: String): String? = SIZE[value]

    fun beakLabel(value: String): String? = BEAK[value]

    fun habitatLabel(value: String): String? = HABITAT[value]

    fun colorLabel(value: String): String? = COLOR[value]

    fun values(
        traits: Map<String, Set<String>>,
        key: String,
    ): Set<String> = traits[key].orEmpty()

    val SIZE_ORDER = listOf("tiny", "sparrow", "thrush", "crow", "goose", "eagle")
    val HABITAT_ORDER =
        listOf("forest", "wetland", "water", "field", "urban", "mountain", "tundra", "coast")
    val COLOR_ORDER =
        listOf(
            "black",
            "white",
            "brown",
            "gray",
            "green",
            "blue",
            "red",
            "yellow",
            "orange",
            "pink",
            "multicolor",
        )
    val BEAK_ORDER = listOf("thin", "medium", "thick", "long", "hooked", "flat", "crossbill")

    private val SIZE =
        mapOf(
            "tiny" to "Мельче воробья",
            "sparrow" to "С воробья",
            "thrush" to "С дрозда",
            "crow" to "С ворону",
            "goose" to "С гуся",
            "eagle" to "Крупнее гуся",
        )

    private val BEAK =
        mapOf(
            "thin" to "Тонкий, как у синицы",
            "medium" to "Обычный, без особенностей",
            "hooked" to "Крючковатый, как у хищника",
            "flat" to "Широкий, как у утки",
            "crossbill" to "Перекрещённый, как у клёста",
            "long" to "Длинный, как у цапли",
            "thick" to "Толстый, как у снегиря",
        )

    private val HABITAT =
        mapOf(
            "forest" to "Лес и опушка",
            "wetland" to "Болото и сырой луг",
            "water" to "Река и озеро",
            "field" to "Поле и луг",
            "urban" to "Город и парк",
            "mountain" to "Горы",
            "tundra" to "Тундра",
            "coast" to "Побережье",
        )

    private val COLOR =
        mapOf(
            "black" to "Чёрный",
            "white" to "Белый",
            "brown" to "Коричневый или бурый",
            "gray" to "Серый",
            "green" to "Зелёный",
            "blue" to "Синий или голубой",
            "red" to "Красный",
            "yellow" to "Жёлтый",
            "orange" to "Оранжевый или рыжий",
            "pink" to "Розовый",
            "multicolor" to "Пёстрый, несколько цветов",
        )

    val SIZE_KEY = SpeciesTraitKeys.SIZE
    val HABITAT_KEY = SpeciesTraitKeys.HABITAT
    val COLOR_KEY = SpeciesTraitKeys.PRIMARY_COLOR
    val BEAK_KEY = SpeciesTraitKeys.BEAK_SHAPE
}
