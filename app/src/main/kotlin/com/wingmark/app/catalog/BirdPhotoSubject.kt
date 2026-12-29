package com.wingmark.app.catalog

/**
 * Кадр годится для справочника, только если на нём эта птица, а не растение,
 * насекомое, другое животное или случайный обрезок.
 */
object BirdPhotoSubject {
    private val unsuitable =
        listOf(
            " map",
            "maps",
            "карта",
            "range map",
            "distribution map",
            "locator",
            "diagram",
            "схем",
            "illustration",
            "drawing",
            "рисунок",
            "stamp",
            "coin",
            "skeleton",
            "skull",
            "museum",
            "mounted specimen",
            "taxiderm",
            " plants",
            "plantae",
            "flora",
            "fallen fruit",
            " pears",
            "растени",
            "insecta",
            " insects",
            "butterfly",
            "moth ",
            "beetle",
            "dragonfly",
            "насеком",
            "бабочк",
            "mammalia",
            " mammals",
            "squirrel",
            "млекопита",
            "frog",
            "snake",
            "lizard",
            "лягуш",
            "ящериц",
            "bird feeder",
            "birdfeeder",
            "кормушк",
        )

    private val binomial = Regex("""\b([A-Z][a-z]{2,})\s+([a-z]{3,})\b""")
    private val binomialStopWords = setOf("of", "the", "and", "from", "with", "for")

    fun isUnsuitable(label: String): Boolean {
        val key = " ${label.lowercase()} "
        return unsuitable.any { key.contains(it) }
    }

    fun depictsSpecies(
        label: String,
        scientificName: String,
        commonNameRu: String? = null,
        acceptedName: String? = null,
    ): Boolean {
        if (isUnsuitable(label)) return false
        val names = speciesNames(scientificName, acceptedName, commonNameRu)
        if (names.isEmpty()) return false
        val blob = normalize(label)
        if (names.none { blob.contains(normalize(it)) }) return false
        return !mentionsOtherBinomial(label, names)
    }

    fun matchesINaturalistTaxon(
        taxonName: String?,
        taxonRank: String?,
        iconicTaxonName: String?,
        taxonId: Int,
        ancestorIds: List<Int>,
        expectedTaxonId: Int,
        scientificName: String,
        acceptedName: String,
    ): Boolean {
        if (!iconicTaxonName.equals("Aves", ignoreCase = true)) return false
        val rank = taxonRank?.trim()?.lowercase().orEmpty()
        if (rank.isNotEmpty() && rank != "species" && rank != "subspecies") return false
        if (taxonId > 0 && (taxonId == expectedTaxonId || ancestorIds.contains(expectedTaxonId))) {
            return true
        }
        val name = taxonName?.trim().orEmpty()
        if (name.isEmpty()) return false
        return namesEqual(name, scientificName) ||
            namesEqual(name, acceptedName) ||
            name.startsWith("$acceptedName ", ignoreCase = true) ||
            name.startsWith("$scientificName ", ignoreCase = true)
    }

    fun hasUsableFrame(
        width: Int,
        height: Int,
        minLongSide: Int,
        minShortSide: Int = MIN_SHORT_SIDE,
    ): Boolean {
        if (width <= 0 || height <= 0) return false
        val longSide = maxOf(width, height)
        val shortSide = minOf(width, height)
        if (longSide < minLongSide || shortSide < minShortSide) return false
        return longSide.toDouble() / shortSide.toDouble() <= MAX_ASPECT_RATIO
    }

    fun isStillPhotoMime(mime: String): Boolean {
        val value = mime.trim().lowercase()
        return value == "image/jpeg" || value == "image/jpg" || value == "image/png" || value == "image/webp"
    }

    internal fun speciesNames(
        scientificName: String,
        acceptedName: String?,
        commonNameRu: String?,
    ): List<String> =
        listOfNotNull(
            scientificName.trim().takeIf { it.isNotEmpty() },
            acceptedName?.trim()?.takeIf { it.isNotEmpty() },
            commonNameRu?.trim()?.takeIf { it.length >= 3 },
            *speciesSynonyms(scientificName).toTypedArray(),
        ).distinct()

    private fun mentionsOtherBinomial(
        label: String,
        allowedNames: List<String>,
    ): Boolean {
        val allowed = allowedNames.map { normalize(it) }.toSet()
        return binomial.findAll(label).any { match ->
            val genus = match.groupValues[1]
            val epithet = match.groupValues[2]
            if (epithet in binomialStopWords) return@any false
            val candidate = normalize("$genus $epithet")
            candidate !in allowed && allowed.none { it.startsWith("$candidate ") || candidate.startsWith("$it ") }
        }
    }

    internal fun speciesSynonyms(scientificName: String): List<String> {
        val name = scientificName.trim()
        val synonym =
            when (name.lowercase()) {
                "leucogeranus leucogeranus" -> "Grus leucogeranus"
                "grus leucogeranus" -> "Leucogeranus leucogeranus"
                "ketupa blakistoni" -> "Bubo blakistoni"
                "bubo blakistoni" -> "Ketupa blakistoni"
                "sylvia nisoria" -> "Curruca nisoria"
                "curruca nisoria" -> "Sylvia nisoria"
                else -> null
            }
        return listOfNotNull(synonym)
    }

    private fun namesEqual(
        left: String,
        right: String,
    ): Boolean = left.trim().equals(right.trim(), ignoreCase = true)

    private fun normalize(value: String): String =
        value.lowercase().replace('_', ' ').replace(Regex("\\s+"), " ").trim()

    const val MIN_SHORT_SIDE = 720
    const val MAX_ASPECT_RATIO = 2.2
}
