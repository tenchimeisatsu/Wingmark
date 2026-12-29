package com.wingmark.core.birdnet

/**
 * In-memory lookup: normalized scientific name (and aliases) → catalog [CatalogSpeciesEntry.id].
 */
class CatalogSpeciesIndex private constructor(
    private val byNormalizedScientific: Map<String, String>,
    private val scientificAliases: Map<String, String>,
    private val catalogSpeciesIds: Set<String>,
) {
    fun isInRuChecklist(speciesId: String): Boolean = speciesId in catalogSpeciesIds

    fun resolveSpeciesId(
        label: String,
        scientificName: String,
    ): String? {
        val candidates =
            buildList {
                add(scientificName)
                add(label.substringBefore('_').trim())
            }
        for (raw in candidates) {
            resolveSingle(raw)?.let { return it }
        }
        return null
    }

    private fun resolveSingle(rawScientific: String): String? {
        if (rawScientific.isBlank()) return null
        val normalized = normalizeScientific(rawScientific)
        val canonical = scientificAliases[normalized] ?: normalized
        byNormalizedScientific[canonical]?.let { return it }
        val binomial = binomialOf(canonical)
        if (binomial != null && binomial != canonical) {
            byNormalizedScientific[binomial]?.let { return it }
        }
        return null
    }

    companion object {
        fun from(
            entries: List<CatalogSpeciesEntry>,
            scientificAliases: Map<String, String> = DEFAULT_SCIENTIFIC_ALIASES,
        ): CatalogSpeciesIndex {
            val map = LinkedHashMap<String, String>(entries.size * 2)
            for (entry in entries) {
                val key = normalizeScientific(entry.scientificName)
                map.putIfAbsent(key, entry.id)
                binomialOf(key)?.let { binomial ->
                    map.putIfAbsent(binomial, entry.id)
                }
            }
            val ids = entries.map { it.id }.toSet()
            return CatalogSpeciesIndex(
                byNormalizedScientific = map,
                scientificAliases = scientificAliases.mapKeys { (k, _) -> normalizeScientific(k) },
                catalogSpeciesIds = ids,
            )
        }

        internal fun normalizeScientific(name: String): String =
            name
                .trim()
                .replace(Regex("\\s+"), " ")
                .lowercase()

        internal fun binomialOf(normalized: String): String? {
            val parts = normalized.split(' ')
            if (parts.size < 2) return null
            return "${parts[0]} ${parts[1]}"
        }

        /** BirdNET / Clements names that differ from the RU checklist scientific name. */
        val DEFAULT_SCIENTIFIC_ALIASES: Map<String, String> = emptyMap()
    }
}
