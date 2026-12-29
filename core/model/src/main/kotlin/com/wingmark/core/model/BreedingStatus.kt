package com.wingmark.core.model

/** Статус гнездования / присутствия вида в РФ (см. DATABASE.md). */
enum class BreedingStatus {
    NESTING,
    MIGRANT,
    VAGRANT,
    EXTINCT_LOCAL,
}
