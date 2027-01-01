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
            "distribution",
            "locator",
            "diagram",
            "схем",
            "stamp",
            "coin",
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

    private val nonLive =
        listOf(
            "illustration",
            "illustrated",
            "drawing",
            "painting",
            "painted",
            "artwork",
            "lithograph",
            "engraving",
            "etching",
            "watercolor",
            "watercolour",
            "рисунок",
            "акварел",
            "литограф",
            "гравюр",
            "keulemans",
            "audubon",
            "john gould",
            "thorburn",
            "joseph smit",
            "fuertes",
            "museum",
            "musée",
            "muséum",
            "musee",
            "specimen",
            "taxiderm",
            "stuffed",
            "mounted specimen",
            "bird skin",
            "study skin",
            "skeleton",
            "skull",
            "музей",
            "тушка",
            "чучел",
            "экспонат",
            " naturalis",
            "rmnh",
            "academy of natural sciences",
            "ulaval",
            "in art",
            "pd-art",
            "works by",
            "fig.",
            "n. sp.",
            "jsjgeology",
            "unlinked-taxon-photo",
            "oldphoto",
            "pre-war",
        )

    fun mentionsOtherSpecies(
        label: String,
        scientificName: String,
        acceptedName: String? = null,
        commonNameRu: String? = null,
        englishCommonName: String? = null,
    ): Boolean {
        val names = speciesNames(scientificName, acceptedName, commonNameRu, englishCommonName)
        if (names.isEmpty()) return false
        return mentionsOtherBinomial(label, names)
    }

    private val weakCover =
        listOf(
            "distant",
            "from afar",
            "in the distance",
            "far away",
            "издали",
            "вдалеке",
            "далеко",
            "habitat",
            "landscape",
            "panorama",
            "местообитан",
            "ландшафт",
            "survey",
            "record shot",
            "poor light",
            "blurry",
            "out of focus",
            "chick",
            "chicks",
            "nestling",
            "fledgling",
            "juvenile",
            "immature",
            "птенц",
            " nest",
            "nests",
            "nesting",
            "гнезд",
            " dead",
            "carcass",
            "roadkill",
            "труп",
            "сбит",
            "feather",
            "перья",
            " track",
            "molt",
            "silhouette",
            "силуэт",
        )

    private val strongCover =
        listOf(
            "close-up",
            "closeup",
            "close up",
            "portrait",
            "adult",
            "male",
            "female",
            "perched",
            "крупн",
            "самец",
            "самка",
        )

    private val binomial = Regex("""\b([A-Z][a-z]{2,})\s+([a-z]{3,})\b""")
    private val binomialStopWords = setOf("of", "the", "and", "from", "with", "for")

    fun isUnsuitable(label: String): Boolean {
        val key = " ${label.lowercase()} "
        return unsuitable.any { key.contains(it) }
    }

    fun isWeakCover(label: String): Boolean {
        if (isUnsuitable(label) || EggPhotoHint.matches(label) || isNonLiveDepiction(label)) return true
        val key = " ${label.lowercase()} "
        return weakCover.any { key.contains(it) }
    }

    fun isNonLiveDepiction(
        label: String,
        author: String = "",
    ): Boolean {
        val key = " ${label.lowercase()} ${author.lowercase()} "
        return nonLive.any { key.contains(it) }
    }

    fun depictsSpecies(
        label: String,
        scientificName: String,
        commonNameRu: String? = null,
        acceptedName: String? = null,
        englishCommonName: String? = null,
    ): Boolean {
        if (isUnsuitable(label)) return false
        val names = speciesNames(scientificName, acceptedName, commonNameRu, englishCommonName)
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

    fun coverScore(photo: SpeciesPhoto): Int {
        var score = 0
        if (photo.sourceName.contains("Wikimedia", ignoreCase = true)) score += 40
        if (photo.label.contains("taxon-photo", ignoreCase = true)) score += 35
        if (photo.label.contains("quality image", ignoreCase = true) ||
            photo.label.contains("featured picture", ignoreCase = true) ||
            photo.label.contains("valued image", ignoreCase = true)
        ) {
            score += 30
        }
        if (photo.label.contains("adult", ignoreCase = true)) score += 12
        val key = photo.label.lowercase()
        if (strongCover.any { key.contains(it) }) score += 10
        if (isWeakCover(photo.label)) score -= 80
        val longSide = maxOf(photo.width, photo.height)
        if (longSide >= 2000) score += 8
        else if (longSide >= 1600) score += 4
        return score
    }

    internal fun speciesNames(
        scientificName: String,
        acceptedName: String?,
        commonNameRu: String?,
        englishCommonName: String? = null,
    ): List<String> =
        listOfNotNull(
            scientificName.trim().takeIf { it.isNotEmpty() },
            acceptedName?.trim()?.takeIf { it.isNotEmpty() },
            commonNameRu?.trim()?.takeIf { it.length >= 3 },
            englishCommonName?.trim()?.takeIf { it.length >= 3 },
            *lookupNames(scientificName).toTypedArray(),
        ).distinct()

    internal fun lookupNames(scientificName: String): List<String> {
        val name = scientificName.trim()
        if (name.isEmpty()) return emptyList()
        return (listOf(name) + speciesSynonyms(name)).distinct()
    }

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
        val name = scientificName.trim().lowercase()
        val synonyms =
            when (name) {
                "leucogeranus leucogeranus" -> listOf("Grus leucogeranus")
                "grus leucogeranus" -> listOf("Leucogeranus leucogeranus")
                "ketupa blakistoni" -> listOf("Bubo blakistoni")
                "bubo blakistoni" -> listOf("Ketupa blakistoni")
                "sylvia nisoria" -> listOf("Curruca nisoria")
                "curruca nisoria" -> listOf("Sylvia nisoria")
                "onychoprion aleutica" -> listOf("Onychoprion aleuticus", "Sterna aleutica")
                "onychoprion aleuticus" -> listOf("Sterna aleutica", "Onychoprion aleutica")
                "sterna aleutica" -> listOf("Onychoprion aleuticus")
                "poecile montana" -> listOf("Poecile montanus")
                "poecile montanus" -> listOf("Poecile montana")
                "troglodytes pacificus" -> listOf("Nannus pacificus")
                "nannus pacificus" -> listOf("Troglodytes pacificus")
                "acanthis cabaret" -> listOf("Acanthis flammea cabaret")
                "acanthis flammea cabaret" -> listOf("Acanthis cabaret")
                "urile perspicillatus" -> listOf("Phalacrocorax perspicillatus")
                "phalacrocorax perspicillatus" -> listOf("Urile perspicillatus")
                "coturnicops exquisitus" -> listOf("Porzana exquisita")
                "porzana exquisita" -> listOf("Coturnicops exquisitus")
                "pinguinus impennis" -> listOf("Alca impennis")
                "alca impennis" -> listOf("Pinguinus impennis")
                "helopsaltes fasciolatus" -> listOf("Locustella fasciolata")
                "locustella fasciolata" -> listOf("Helopsaltes fasciolatus")
                else -> emptyList()
            }
        return synonyms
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
