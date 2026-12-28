package com.mycoffee.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.room.withTransaction
import androidx.sqlite.db.SupportSQLiteDatabase
import java.time.LocalDate

/** Saves [equipment]; a default replaces the previous default of its slot. */
suspend fun AppDatabase.saveEquipment(equipment: Equipment) = withTransaction {
    if (equipment.isDefault) equipmentDao().clearDefaults(equipment.slot.types)
    equipmentDao().upsert(equipment)
}

class Converters {
    @TypeConverter
    fun fromDate(date: LocalDate?): Long? = date?.toEpochDay()

    @TypeConverter
    fun toDate(value: Long?): LocalDate? = value?.let(LocalDate::ofEpochDay)

    @TypeConverter
    fun fromNames(names: List<String>): String = names.joinToString("|")

    @TypeConverter
    fun toNames(value: String): List<String> = if (value.isEmpty()) emptyList() else value.split("|")
}

@Database(
    entities = [Bean::class, Equipment::class, BrewMethod::class, Brew::class],
    version = 6,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun beanDao(): BeanDao
    abstract fun equipmentDao(): EquipmentDao
    abstract fun methodDao(): MethodDao
    abstract fun brewDao(): BrewDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE equipment ADD COLUMN isDefault INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE equipment ADD COLUMN defaultTempC REAL")
                db.execSQL("ALTER TABLE equipment ADD COLUMN defaultPressureBar REAL")
                db.execSQL("ALTER TABLE brews ADD COLUMN pressureBar REAL")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE beans ADD COLUMN photos TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE brews ADD COLUMN photos TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                listOf("targetDoseG REAL", "targetYieldG REAL", "targetTimeMinSec INTEGER", "targetTimeMaxSec INTEGER", "targetTempC REAL")
                    .forEach { db.execSQL("ALTER TABLE beans ADD COLUMN $it") }
                listOf(
                    "basketId INTEGER", "preinfusionSec INTEGER",
                    "pressureProfile TEXT NOT NULL DEFAULT ''", "crema INTEGER NOT NULL DEFAULT 0",
                ).forEach { db.execSQL("ALTER TABLE brews ADD COLUMN $it") }
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE beans ADD COLUMN wishlist INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE equipment ADD COLUMN waterGh REAL")
                db.execSQL("ALTER TABLE equipment ADD COLUMN waterKh REAL")
                db.execSQL("ALTER TABLE brews ADD COLUMN waterId INTEGER")
            }
        }

        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "mycoffee.db")
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                .build()
    }
}
