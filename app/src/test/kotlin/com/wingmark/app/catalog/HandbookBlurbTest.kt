package com.wingmark.app.catalog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HandbookBlurbTest {
    @Test
    fun catalogTemplates_areHiddenForEverySizeWording() {
        assertNull(
            handbookBlurb(
                "Авдотка (Burhinus oedicnemus) — Авдотковые. Гнездится в России. " +
                    "Птица размером с ворону. Держится: болота, водоёмы и поля. " +
                    "Основная окраска серая. Клюв: средний.",
            ),
        )
        assertNull(
            handbookBlurb(
                "Большая синица (Parus major) — Синицевые. Гнездится в России. " +
                    "Птица очень мелкая. Держится: лес и города и посёлки. " +
                    "Основная окраска зелёная и жёлтая. Клюв: тонкий.",
            ),
        )
        assertNull(
            handbookBlurb(
                "Беркут (Aquila chrysaetos) — Ястребиные. Гнездится в России. " +
                    "Птица крупная, с орла. Держится: лес и поля. " +
                    "Основная окраска бурая. Клюв: крючковатый.",
            ),
        )
        assertNull(
            handbookBlurb(
                "Рыжая овсянка (Emberiza rutila) — Овсянковые. Гнездится в России. " +
                    "Птица размером с воробья. Держится: поля и лес. Клюв: тонкий.",
            ),
        )
    }

    @Test
    fun usefulShortText_isKept() {
        val text = "Мелкая синица с чёрной шапочкой и жёлтым брюшком."
        assertEquals(text, handbookBlurb(text))
    }

    @Test
    fun blankText_isHidden() {
        assertNull(handbookBlurb("   "))
    }
}
