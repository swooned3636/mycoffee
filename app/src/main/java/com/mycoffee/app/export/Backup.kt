package com.mycoffee.app.export

import androidx.room.withTransaction
import com.mycoffee.app.data.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import android.content.Context
import java.io.File
import java.io.InputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import java.io.OutputStream
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Serializable
data class Backup(
    val version: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val beans: List<Bean>,
    val equipment: List<Equipment>,
    val methods: List<BrewMethod>,
    val brews: List<Brew>,
)

private val json = Json {
    prettyPrint = true
    ignoreUnknownKeys = true
    encodeDefaults = true
}

private const val DATA_ENTRY = "data.json"
private const val PHOTO_DIR = "photos/"

/** Zip with data.json and every referenced photo. */
suspend fun exportBackup(context: Context, db: AppDatabase, out: OutputStream) {
    val backup = Backup(
        beans = db.beanDao().getAll(),
        equipment = db.equipmentDao().getAll(),
        methods = db.methodDao().getAll(),
        brews = db.brewDao().getAll(),
    )
    ZipOutputStream(out).use { zip ->
        zip.putNextEntry(ZipEntry(DATA_ENTRY))
        zip.write(json.encodeToString(Backup.serializer(), backup).toByteArray())
        zip.closeEntry()
        val photos = (backup.beans.flatMap { it.photos } + backup.brews.flatMap { it.photos }).toSet()
        photos.map { Photos.file(context, it) }.filter { it.exists() }.forEach { file ->
            zip.putNextEntry(ZipEntry(PHOTO_DIR + file.name))
            file.inputStream().use { it.copyTo(zip) }
            zip.closeEntry()
        }
    }
}

/**
 * Replaces all data with the backup content: a zip from [exportBackup], or a plain JSON from older versions.
 * Throws if the file is not a valid backup.
 */
suspend fun restoreBackup(context: Context, db: AppDatabase, input: InputStream): Backup {
    val bytes = input.readBytes()
    val isZip = bytes.size > 2 && bytes[0] == 'P'.code.toByte() && bytes[1] == 'K'.code.toByte()
    var data: String? = if (isZip) null else bytes.decodeToString()
    if (isZip) {
        ZipInputStream(bytes.inputStream()).use { zip ->
            generateSequence { zip.nextEntry }.forEach { entry ->
                when {
                    entry.name == DATA_ENTRY -> data = zip.readBytes().decodeToString()
                    entry.name.startsWith(PHOTO_DIR) && !entry.isDirectory -> {
                        val name = File(entry.name).name // no path traversal
                        Photos.file(context, name).outputStream().use { zip.copyTo(it) }
                    }
                }
            }
        }
    }
    val backup = json.decodeFromString(Backup.serializer(), data ?: error("data.json manquant"))
    db.withTransaction {
        db.brewDao().deleteAll()
        db.beanDao().deleteAll()
        db.equipmentDao().deleteAll()
        db.methodDao().deleteAll()
        db.methodDao().insertAllRaw(backup.methods)
        db.beanDao().insertAllRaw(backup.beans)
        db.equipmentDao().insertAllRaw(backup.equipment)
        db.brewDao().insertAllRaw(backup.brews)
    }
    return backup
}

/** Brews as a semicolon-separated CSV with a UTF-8 BOM, so Excel (FR) opens it directly. */
suspend fun exportCsv(db: AppDatabase, out: OutputStream) {
    val beans = db.beanDao().getAll().associateBy { it.id }
    val dateFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
    val header = listOf(
        "Date", "Café", "Torréfacteur", "Pays", "Process", "Méthode", "Moulin", "Réglage", "Machine", "Panier", "Profil d'eau",
        "Dose (g)", "Eau (g)", "Rendement (g)", "Température (°C)", "Pression (bar)", "Profil de pression", "Temps (s)", "Préinfusion (s)", "TDS (%)", "Ratio", "Extraction (%)",
        "Arôme", "Douceur", "Acidité", "Amertume", "Corps", "Crema", "Note /10", "Notes",
    )
    val rows = db.brewDao().allWithNames().map { item ->
        val b = item.brew
        val bean = b.beanId?.let(beans::get)
        listOf(
            Instant.ofEpochMilli(b.dateTime).atZone(ZoneId.systemDefault()).format(dateFmt),
            item.beanName, item.roaster, bean?.country, bean?.process, item.methodName,
            item.grinderName, b.grindSetting, item.brewerName, item.basketName, item.waterName,
            b.doseG?.csv(), b.waterG?.csv(), b.yieldG?.csv(), b.tempC?.csv(), b.pressureBar?.csv(), b.pressureProfile, b.timeSec?.toString(), b.preinfusionSec?.toString(), b.tds?.csv(2),
            b.ratio()?.csv(2), b.extractionYield()?.csv(2),
            b.aroma.toString(), b.sweetness.toString(), b.acidity.toString(), b.bitterness.toString(), b.body.toString(), b.crema.toString(),
            b.rating.toString(), b.notes,
        )
    }
    val text = (listOf(header) + rows).joinToString("\r\n") { row -> row.joinToString(";") { escape(it) } }
    out.write("﻿$text\r\n".toByteArray())
}

/** French Excel expects a decimal comma. */
private fun Double.csv(decimals: Int = 1) = fmt(decimals).replace('.', ',')

private fun escape(value: String?): String {
    val v = value.orEmpty()
    return if (v.any { it == ';' || it == '"' || it == '\n' || it == '\r' }) "\"" + v.replace("\"", "\"\"") + "\"" else v
}
