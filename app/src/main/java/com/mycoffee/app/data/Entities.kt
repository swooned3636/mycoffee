package com.mycoffee.app.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import java.time.LocalDate

/** ISO date (yyyy-MM-dd) in backups. */
object LocalDateSerializer : KSerializer<LocalDate> {
    override val descriptor = PrimitiveSerialDescriptor("LocalDate", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: LocalDate) = encoder.encodeString(value.toString())
    override fun deserialize(decoder: Decoder): LocalDate = LocalDate.parse(decoder.decodeString())
}

enum class RoastLevel(val label: String) {
    LIGHT("Clair"),
    MEDIUM_LIGHT("Medium-clair"),
    MEDIUM("Medium"),
    MEDIUM_DARK("Medium-foncé"),
    DARK("Foncé"),
}

enum class EquipmentType(val label: String) {
    GRINDER("Moulin"),
    ESPRESSO_MACHINE("Machine espresso"),
    BREWER("Brewer / cafetière"),
    PORTAFILTER("Panier / porte-filtre"),
    FILTER("Filtre"),
    SCALE("Balance"),
    KETTLE("Bouilloire"),
    WATER("Eau"),
    OTHER("Autre"),
}

enum class MethodCategory(val label: String) {
    ESPRESSO("Espresso"),
    POUR_OVER("Filtre / pour over"),
    IMMERSION("Immersion"),
    PRESSURE("Pression"),
    COLD("Cold brew"),
    OTHER("Autre"),
}

@Serializable
@Entity(tableName = "beans")
data class Bean(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val roaster: String = "",
    val country: String = "",
    val region: String = "",
    val producer: String = "",
    val altitudeM: Int? = null,
    val varietal: String = "",
    val process: String = "",
    val roastLevel: RoastLevel? = null,
    @Serializable(with = LocalDateSerializer::class) val roastDate: LocalDate? = null,
    val weightG: Double? = null,
    val price: Double? = null,
    val decaf: Boolean = false,
    val flavorNotes: String = "",
    val notes: String = "",
    val archived: Boolean = false,
    /** File names in the app's photos folder. */
    val photos: List<String> = emptyList(),
    /** Target espresso recipe for this coffee. */
    val targetDoseG: Double? = null,
    val targetYieldG: Double? = null,
    val targetTimeMinSec: Int? = null,
    val targetTimeMaxSec: Int? = null,
    val targetTempC: Double? = null,
    /** On the "to try" list: not bought yet, so kept out of the stock and of the shot form. */
    val wishlist: Boolean = false,
)

@Serializable
@Entity(tableName = "equipment")
data class Equipment(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: EquipmentType,
    val name: String,
    val brand: String = "",
    val notes: String = "",
    /** Preselected in new brews; one per slot (grinder / machine-brewer). */
    val isDefault: Boolean = false,
    /** Filled into a brew when this machine / brewer is chosen. */
    val defaultTempC: Double? = null,
    val defaultPressureBar: Double? = null,
    /** Water profiles only: general and carbonate hardness, in mg/L CaCO₃. */
    val waterGh: Double? = null,
    val waterKh: Double? = null,
)

/** Equipment slots of a shot; each slot has at most one default. */
enum class EquipmentSlot(val types: List<EquipmentType>) {
    GRINDER(listOf(EquipmentType.GRINDER)),
    BASKET(listOf(EquipmentType.PORTAFILTER)),
    WATER(listOf(EquipmentType.WATER)),
    MACHINE(EquipmentType.entries - EquipmentType.GRINDER - EquipmentType.PORTAFILTER - EquipmentType.WATER),
}

val Equipment.slot: EquipmentSlot get() = EquipmentSlot.entries.first { type in it.types }

val Equipment.displayName: String get() = listOf(brand, name).filter { it.isNotBlank() }.joinToString(" ")

@Serializable
@Entity(tableName = "methods")
data class BrewMethod(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: MethodCategory,
    val isCustom: Boolean = false,
    val defaultRatio: Double? = null,
)

@Serializable
@Entity(
    tableName = "brews",
    foreignKeys = [
        ForeignKey(entity = Bean::class, parentColumns = ["id"], childColumns = ["beanId"], onDelete = ForeignKey.SET_NULL),
        ForeignKey(entity = BrewMethod::class, parentColumns = ["id"], childColumns = ["methodId"], onDelete = ForeignKey.SET_NULL),
        ForeignKey(entity = Equipment::class, parentColumns = ["id"], childColumns = ["grinderId"], onDelete = ForeignKey.SET_NULL),
        ForeignKey(entity = Equipment::class, parentColumns = ["id"], childColumns = ["brewerId"], onDelete = ForeignKey.SET_NULL),
    ],
    indices = [Index("beanId"), Index("methodId"), Index("grinderId"), Index("brewerId")],
)
data class Brew(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateTime: Long = System.currentTimeMillis(),
    val beanId: Long? = null,
    val methodId: Long? = null,
    val grinderId: Long? = null,
    val brewerId: Long? = null,
    val grindSetting: String = "",
    val doseG: Double? = null,
    val waterG: Double? = null,
    val yieldG: Double? = null,
    val tempC: Double? = null,
    val pressureBar: Double? = null,
    val timeSec: Int? = null,
    val tds: Double? = null,
    val aroma: Int = 0,
    val sweetness: Int = 0,
    val acidity: Int = 0,
    val bitterness: Int = 0,
    val body: Int = 0,
    val rating: Int = 0,
    val notes: String = "",
    val photos: List<String> = emptyList(),
    // Espresso
    val basketId: Long? = null,
    val preinfusionSec: Int? = null,
    val pressureProfile: String = "",
    val crema: Int = 0,
    /** Water profile (an [Equipment] of type WATER). */
    val waterId: Long? = null,
)

/** Brew joined with the display names of its related rows. */
data class BrewWithNames(
    @Embedded val brew: Brew,
    val beanName: String?,
    val roaster: String?,
    val methodName: String?,
    val grinderName: String?,
    val brewerName: String?,
    val basketName: String?,
    val waterName: String?,
) {
    fun matches(query: String): Boolean =
        listOfNotNull(beanName, roaster, methodName, grinderName, brewerName, basketName, waterName, brew.notes, brew.pressureProfile)
            .any { it.contains(query, ignoreCase = true) }
}

data class BeanUsage(val beanId: Long, val used: Double)
