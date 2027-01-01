package com.wingmark.core.database

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.wingmark.core.database.dao.SightingDao
import com.wingmark.core.database.dao.SightingPhotoDao
import com.wingmark.core.database.dao.SpeciesDao
import com.wingmark.core.database.dao.SpeciesTraitDao
import com.wingmark.core.database.dao.WeatherSnapshotDao
import com.wingmark.core.database.entity.SightingEntity
import com.wingmark.core.database.entity.SightingPhotoEntity
import com.wingmark.core.database.entity.SpeciesEntity
import com.wingmark.core.database.entity.SpeciesFtsEntity
import com.wingmark.core.database.entity.SpeciesTraitEntity
import com.wingmark.core.database.entity.WeatherSnapshotEntity

@Database(
    entities = [
        SpeciesEntity::class,
        SpeciesFtsEntity::class,
        SpeciesTraitEntity::class,
        SightingEntity::class,
        SightingPhotoEntity::class,
        WeatherSnapshotEntity::class,
    ],
    version = 3,
    exportSchema = true,
    autoMigrations = [
        AutoMigration(
            from = 1,
            to = 2,
            spec = RebuildSpeciesFtsAutoMigration::class,
        ),
        AutoMigration(
            from = 2,
            to = 3,
        ),
    ],
)
@TypeConverters(WingmarkTypeConverters::class)
abstract class WingmarkDatabase : RoomDatabase() {
    abstract fun speciesDao(): SpeciesDao

    abstract fun speciesTraitDao(): SpeciesTraitDao

    abstract fun sightingDao(): SightingDao

    abstract fun sightingPhotoDao(): SightingPhotoDao

    abstract fun weatherSnapshotDao(): WeatherSnapshotDao

    companion object {
        const val DB_NAME = "wingmark.db"
    }
}
