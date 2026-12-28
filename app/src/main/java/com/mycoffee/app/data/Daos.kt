package com.mycoffee.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface BeanDao {
    @Query("SELECT * FROM beans")
    suspend fun getAll(): List<Bean>

    @Insert
    suspend fun insertAllRaw(items: List<Bean>)

    @Query("DELETE FROM beans")
    suspend fun deleteAll()

    @Query("SELECT * FROM beans ORDER BY archived, name COLLATE NOCASE")
    fun observeAll(): Flow<List<Bean>>

    @Query("SELECT * FROM beans WHERE id = :id")
    suspend fun get(id: Long): Bean?

    @Upsert
    suspend fun upsert(bean: Bean): Long

    @Delete
    suspend fun delete(bean: Bean)
}

@Dao
interface EquipmentDao {
    @Query("SELECT * FROM equipment")
    suspend fun getAll(): List<Equipment>

    @Insert
    suspend fun insertAllRaw(items: List<Equipment>)

    @Query("DELETE FROM equipment")
    suspend fun deleteAll()

    @Query("SELECT * FROM equipment ORDER BY type, brand COLLATE NOCASE, name COLLATE NOCASE")
    fun observeAll(): Flow<List<Equipment>>

    @Query("SELECT * FROM equipment WHERE id = :id")
    suspend fun get(id: Long): Equipment?

    @Query("SELECT * FROM equipment WHERE isDefault = 1")
    suspend fun defaults(): List<Equipment>

    /** Clears the default flag for the given equipment types (one slot). */
    @Query("UPDATE equipment SET isDefault = 0 WHERE type IN (:types)")
    suspend fun clearDefaults(types: List<EquipmentType>)

    @Upsert
    suspend fun upsert(equipment: Equipment): Long

    @Delete
    suspend fun delete(equipment: Equipment)
}

@Dao
interface MethodDao {
    @Query("SELECT * FROM methods")
    suspend fun getAll(): List<BrewMethod>

    @Insert
    suspend fun insertAllRaw(items: List<BrewMethod>)

    @Query("DELETE FROM methods")
    suspend fun deleteAll()

    @Query("SELECT * FROM methods ORDER BY category, name COLLATE NOCASE")
    fun observeAll(): Flow<List<BrewMethod>>

    @Query("SELECT COUNT(*) FROM methods")
    suspend fun count(): Int

    @Insert
    suspend fun insertAll(methods: List<BrewMethod>)

    @Upsert
    suspend fun upsert(method: BrewMethod): Long

    @Delete
    suspend fun delete(method: BrewMethod)
}

private const val BREW_WITH_NAMES = """
    SELECT brews.*, beans.name AS beanName, beans.roaster AS roaster, methods.name AS methodName,
           TRIM(grinder.brand || ' ' || grinder.name) AS grinderName,
           TRIM(brewer.brand || ' ' || brewer.name) AS brewerName,
           TRIM(basket.brand || ' ' || basket.name) AS basketName,
           TRIM(water.brand || ' ' || water.name) AS waterName
    FROM brews
    LEFT JOIN beans ON beans.id = brews.beanId
    LEFT JOIN methods ON methods.id = brews.methodId
    LEFT JOIN equipment AS grinder ON grinder.id = brews.grinderId
    LEFT JOIN equipment AS brewer ON brewer.id = brews.brewerId
    LEFT JOIN equipment AS basket ON basket.id = brews.basketId
    LEFT JOIN equipment AS water ON water.id = brews.waterId
"""

@Dao
interface BrewDao {
    @Query("SELECT * FROM brews")
    suspend fun getAll(): List<Brew>

    @Insert
    suspend fun insertAllRaw(items: List<Brew>)

    @Query("DELETE FROM brews")
    suspend fun deleteAll()

    @Query("$BREW_WITH_NAMES ORDER BY brews.dateTime DESC")
    suspend fun allWithNames(): List<BrewWithNames>

    @Query("$BREW_WITH_NAMES ORDER BY brews.dateTime DESC")
    fun observeAll(): Flow<List<BrewWithNames>>

    @Query("$BREW_WITH_NAMES WHERE brews.id = :id")
    fun observeWithNames(id: Long): Flow<BrewWithNames?>

    @Query("SELECT * FROM brews WHERE id = :id")
    suspend fun get(id: Long): Brew?

    @Query("SELECT * FROM brews ORDER BY dateTime DESC LIMIT 1")
    suspend fun latest(): Brew?

    @Query("SELECT beanId, COALESCE(SUM(doseG), 0) AS used FROM brews WHERE beanId IS NOT NULL GROUP BY beanId")
    fun observeUsage(): Flow<List<BeanUsage>>

    @Upsert
    suspend fun upsert(brew: Brew): Long

    @Delete
    suspend fun delete(brew: Brew)
}
