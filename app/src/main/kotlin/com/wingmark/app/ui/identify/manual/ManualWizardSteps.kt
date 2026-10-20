package com.wingmark.app.ui.identify.manual

import com.wingmark.app.domain.manual.SpeciesTraitKeys

data class TraitOption(
    val value: String,
    val labelRu: String,
)

data class ManualWizardStepDef(
    val traitKey: String,
    val title: String,
    val hint: String? = null,
    val multiSelect: Boolean,
    val options: List<TraitOption>,
)

object ManualWizardSteps {
    val all: List<ManualWizardStepDef> =
        listOf(
            ManualWizardStepDef(
                traitKey = SpeciesTraitKeys.SIZE,
                title = "Размер птицы",
                hint = "Сравните с знакомыми видами: воробей, ворона, гусь…",
                multiSelect = false,
                options =
                    listOf(
                        TraitOption("tiny", "Очень маленькая"),
                        TraitOption("sparrow", "Воробьиная"),
                        TraitOption("thrush", "Дроздовая"),
                        TraitOption("crow", "Воронья"),
                        TraitOption("goose", "Гусиная"),
                        TraitOption("eagle", "Крупная (орёл)"),
                    ),
            ),
            ManualWizardStepDef(
                traitKey = SpeciesTraitKeys.HABITAT,
                title = "Где вы видели птицу?",
                hint = "Можно выбрать несколько",
                multiSelect = true,
                options =
                    listOf(
                        TraitOption("forest", "Лес"),
                        TraitOption("wetland", "Болото / влажные места"),
                        TraitOption("water", "Вода"),
                        TraitOption("field", "Поле / луг"),
                        TraitOption("urban", "Город"),
                        TraitOption("mountain", "Горы"),
                        TraitOption("tundra", "Тундра"),
                    ),
            ),
            ManualWizardStepDef(
                traitKey = SpeciesTraitKeys.PRIMARY_COLOR,
                title = "Основной цвет оперения",
                hint = "Можно выбрать несколько",
                multiSelect = true,
                options =
                    listOf(
                        TraitOption("black", "Чёрный"),
                        TraitOption("white", "Белый"),
                        TraitOption("brown", "Коричневый"),
                        TraitOption("gray", "Серый"),
                        TraitOption("green", "Зелёный"),
                        TraitOption("blue", "Синий"),
                        TraitOption("red", "Красный"),
                        TraitOption("yellow", "Жёлтый"),
                        TraitOption("orange", "Оранжевый"),
                        TraitOption("multicolor", "Пёстрый"),
                    ),
            ),
            ManualWizardStepDef(
                traitKey = SpeciesTraitKeys.BEAK_SHAPE,
                title = "Форма клюва",
                multiSelect = false,
                options =
                    listOf(
                        TraitOption("thin", "Тонкий"),
                        TraitOption("medium", "Средний"),
                        TraitOption("hooked", "Крючковатый"),
                        TraitOption("flat", "Широкий / плоский"),
                        TraitOption("crossbill", "Крёстовый"),
                    ),
            ),
            ManualWizardStepDef(
                traitKey = SpeciesTraitKeys.LEG_COLOR,
                title = "Цвет ног",
                hint = "Необязательно",
                multiSelect = false,
                options =
                    listOf(
                        TraitOption("dark", "Тёмные"),
                        TraitOption("yellow", "Жёлтые"),
                        TraitOption("pink", "Розовые"),
                        TraitOption("green", "Зелёные"),
                    ),
            ),
            ManualWizardStepDef(
                traitKey = SpeciesTraitKeys.SEASON_HINT,
                title = "Сезон",
                hint = "Необязательно",
                multiSelect = false,
                options =
                    listOf(
                        TraitOption(SpeciesTraitKeys.SEASON_ANY, "Любое время"),
                        TraitOption("breeding", "Гнездовой"),
                        TraitOption("winter", "Зимующий / зимой"),
                        TraitOption("migration", "На пролёте"),
                    ),
            ),
        )
}
