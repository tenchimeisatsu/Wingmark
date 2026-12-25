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
                hint = "С воробья, дрозда, вороны, гуся",
                multiSelect = false,
                options =
                    listOf(
                        TraitOption("tiny", "Мельче воробья"),
                        TraitOption("sparrow", "С воробья"),
                        TraitOption("thrush", "С дрозда"),
                        TraitOption("crow", "С вороны"),
                        TraitOption("goose", "С гуся"),
                        TraitOption("eagle", "С орла"),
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
                        TraitOption("wetland", "Болото, сырой луг"),
                        TraitOption("water", "Вода"),
                        TraitOption("field", "Поле, луг"),
                        TraitOption("urban", "Город"),
                    ),
            ),
            ManualWizardStepDef(
                traitKey = SpeciesTraitKeys.PRIMARY_COLOR,
                title = "Заметный цвет",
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
                    ),
            ),
            ManualWizardStepDef(
                traitKey = SpeciesTraitKeys.BEAK_SHAPE,
                title = "Форма клюва",
                multiSelect = false,
                options =
                    listOf(
                        TraitOption("thin", "Тонкий"),
                        TraitOption("medium", "Обычный, без особенностей"),
                        TraitOption("hooked", "Крючковатый"),
                        TraitOption("flat", "Широкий, как у утки"),
                        TraitOption("crossbill", "Перекрещенный, как у клеста"),
                    ),
            ),
        )

    fun available(valuesByKey: (String) -> Set<String>): List<ManualWizardStepDef> =
        all.mapNotNull { step ->
            val present = valuesByKey(step.traitKey)
            val options = step.options.filter { it.value in present }
            if (options.isEmpty()) {
                null
            } else {
                step.copy(options = options)
            }
        }
}
