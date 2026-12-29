package com.wingmark.core.backup

/** Политика слияния при импорте `.wingmark.zip`. */
enum class BackupImportMode {
    /** Добавить новые; при совпадении `sighting.id` — пропустить. */
    MERGE_SKIP_CONFLICTS,

    /** Добавить новые; при совпадении `sighting.id` — перезаписать. */
    MERGE_OVERWRITE_CONFLICTS,

    /** Удалить все локальные наблюдения и импортировать архив. */
    REPLACE_ALL,
}
