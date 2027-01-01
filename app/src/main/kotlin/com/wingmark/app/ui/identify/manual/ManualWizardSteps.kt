package com.wingmark.app.ui.identify.manual

import com.wingmark.app.domain.manual.SpeciesTraitKeys

data class TraitOption(
    val value: String,
    val labelRu: String,
)

enum class ManualWizardStepKind {
    INTRO,
    TRAIT,
    REVIEW,
}

data class ManualWizardStepDef(
    val traitKey: String,
    val title: String,
    val hint: String? = null,
    val multiSelect: Boolean,
    val options: List<TraitOption>,
    val kind: ManualWizardStepKind = ManualWizardStepKind.TRAIT,
)

object ManualWizardSteps {
    val intro =
        ManualWizardStepDef(
            traitKey = "intro",
            title = "Как пользоваться подбором",
            hint = "Отмечайте только то, что видно. Если сомневаетесь — пропустите шаг.",
            multiSelect = false,
            options = emptyList(),
            kind = ManualWizardStepKind.INTRO,
        )

    val review =
        ManualWizardStepDef(
            traitKey = "review",
            title = "Проверьте выбранное",
            hint = "Можно вернуться и поправить признак.",
            multiSelect = false,
            options = emptyList(),
            kind = ManualWizardStepKind.REVIEW,
        )

    val traits: List<ManualWizardStepDef> =
        listOf(
            ManualWizardStepDef(
                traitKey = SpeciesTraitKeys.SIZE,
                title = "Насколько крупная птица?",
                hint = "Сравните со знакомыми птицами: воробьём, дроздом, вороной или гусем.",
                multiSelect = false,
                options =
                    listOf(
                        TraitOption("tiny", "Мельче воробья — королёк, крапивник"),
                        TraitOption("sparrow", "С воробья — синица, воробей"),
                        TraitOption("thrush", "С дрозда — скворец, дрозд"),
                        TraitOption("crow", "С ворону — галка, ворона"),
                        TraitOption("goose", "С гуся — утка, чайка"),
                        TraitOption("eagle", "Крупнее гуся — цапля, хищник"),
                    ),
            ),
            ManualWizardStepDef(
                traitKey = SpeciesTraitKeys.HABITAT,
                title = "Где вы её встретили?",
                hint = "Можно выбрать несколько мест.",
                multiSelect = true,
                options =
                    listOf(
                        TraitOption("forest", "Лес и опушка"),
                        TraitOption("wetland", "Болото и сырой луг"),
                        TraitOption("water", "Река, озеро, берег"),
                        TraitOption("field", "Поле и луг"),
                        TraitOption("urban", "Город и парк"),
                        TraitOption("mountain", "Горы"),
                        TraitOption("tundra", "Тундра"),
                        TraitOption("coast", "Побережье"),
                    ),
            ),
            ManualWizardStepDef(
                traitKey = SpeciesTraitKeys.PRIMARY_COLOR,
                title = "Какой цвет бросается в глаза?",
                hint = "Смотрите на самый заметный цвет издалека. Можно выбрать несколько.",
                multiSelect = true,
                options =
                    listOf(
                        TraitOption("black", "Чёрный"),
                        TraitOption("white", "Белый"),
                        TraitOption("brown", "Коричневый или бурый"),
                        TraitOption("gray", "Серый"),
                        TraitOption("green", "Зелёный"),
                        TraitOption("blue", "Синий или голубой"),
                        TraitOption("red", "Красный"),
                        TraitOption("yellow", "Жёлтый"),
                        TraitOption("orange", "Оранжевый или рыжий"),
                        TraitOption("pink", "Розовый"),
                        TraitOption("multicolor", "Пёстрый, несколько цветов"),
                    ),
            ),
            ManualWizardStepDef(
                traitKey = SpeciesTraitKeys.BEAK_SHAPE,
                title = "Какой клюв?",
                hint = "Форма клюва часто важнее цвета.",
                multiSelect = false,
                options =
                    listOf(
                        TraitOption("thin", "Тонкий, как у синицы"),
                        TraitOption("medium", "Обычный, без особенностей"),
                        TraitOption("thick", "Толстый, как у снегиря"),
                        TraitOption("long", "Длинный, как у цапли"),
                        TraitOption("hooked", "Крючковатый, как у хищника"),
                        TraitOption("flat", "Широкий, как у утки"),
                        TraitOption("crossbill", "Перекрещённый, как у клёста"),
                    ),
            ),
            ManualWizardStepDef(
                traitKey = SpeciesTraitKeys.LEG_COLOR,
                title = "Какого цвета ноги?",
                hint = "Если ноги не видно — пропустите шаг.",
                multiSelect = false,
                options =
                    listOf(
                        TraitOption("dark", "Тёмные"),
                        TraitOption("yellow", "Жёлтые"),
                        TraitOption("pink", "Розовые или красные"),
                        TraitOption("green", "Зелёные"),
                    ),
            ),
        )

    val all: List<ManualWizardStepDef> = listOf(intro) + traits + listOf(review)

    fun available(valuesByKey: (String) -> Set<String>): List<ManualWizardStepDef> {
        val filtered =
            traits.mapNotNull { step ->
                val present = valuesByKey(step.traitKey)
                val options = step.options.filter { it.value in present }
                if (options.isEmpty()) {
                    null
                } else {
                    step.copy(options = options)
                }
            }
        return listOf(intro) + filtered.ifEmpty { traits } + listOf(review)
    }
}
