package com.wingmark.app.catalog

/** Яйцо по подписи, имени файла или адресу. В галерее такие кадры можно оставить. */
object EggPhotoHint {
    private val eggWord =
        Regex(
            """(?:^|[^a-zа-яё])(?:eggs?|яйц[а-яё]*|яиц)(?:$|[^a-zа-яё])""",
        )

    fun matches(vararg texts: String?): Boolean =
        texts.any { text ->
            val value = text?.trim()?.lowercase().orEmpty()
            value.isNotEmpty() && eggWord.containsMatchIn(value)
        }

    fun observationLooksLikeEgg(observation: org.json.JSONObject): Boolean {
        if (matches(observation.optString("species_guess"), observation.optString("description"))) {
            return true
        }
        val tags = observation.optJSONArray("tags")
        if (tags != null) {
            for (index in 0 until tags.length()) {
                if (matches(tags.optString(index))) return true
            }
        }
        val annotations = observation.optJSONArray("annotations") ?: return false
        for (index in 0 until annotations.length()) {
            val annotation = annotations.optJSONObject(index) ?: continue
            val valueId = annotation.optInt("controlled_value_id", 0)
            // iNaturalist: Life Stage = Egg (7), Evidence of Presence = Egg (30).
            if (valueId == 7 || valueId == 30) return true
        }
        return false
    }

    fun observationCoverHints(observation: org.json.JSONObject): List<String> {
        val hints = ArrayList<String>()
        if (observationLooksLikeEgg(observation)) hints.add("egg")
        val annotations = observation.optJSONArray("annotations")
        if (annotations != null) {
            for (index in 0 until annotations.length()) {
                val annotation = annotations.optJSONObject(index) ?: continue
                when (annotation.optInt("controlled_value_id", 0)) {
                    2 -> hints.add("adult")
                    8 -> hints.add("juvenile")
                    19 -> hints.add("dead")
                    23 -> hints.add("feather")
                    26 -> hints.add("track")
                    27 -> hints.add("dead")
                    28 -> hints.add("molt")
                    35 -> hints.add("nest")
                }
            }
        }
        val description = observation.optString("description")
        if (description.isNotBlank()) hints.add(description)
        return hints
    }
}
