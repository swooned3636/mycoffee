package com.mycoffee.app.data

import java.text.Normalizer
import java.time.LocalDate

/** One line of recognized text; [height] (px) lets us guess which lines are titles. */
data class OcrLine(val text: String, val height: Int)

/** What could be read from a coffee bag label. Null / empty means "not found". */
data class LabelInfo(
    val name: String? = null,
    val roaster: String? = null,
    val country: String? = null,
    val region: String? = null,
    val producer: String? = null,
    val altitudeM: Int? = null,
    val varietal: String? = null,
    val process: String? = null,
    val roastLevel: RoastLevel? = null,
    val roastDate: LocalDate? = null,
    val weightG: Double? = null,
    val flavorNotes: String? = null,
    val decaf: Boolean = false,
)

/** Heuristic parser for coffee bag labels (French and English). */
object LabelParser {

    private enum class Key { COUNTRY, REGION, PRODUCER, VARIETAL, PROCESS, ALTITUDE, FLAVOR, ROAST_DATE, WEIGHT, ROAST_LEVEL }

    /** Label keywords (normalized: lowercase, no accents) and the field they introduce. */
    private val keys = listOf(
        Key.FLAVOR to listOf("notes de degustation", "tasting notes", "notes aromatiques", "profil aromatique", "en tasse", "flavour notes", "flavor notes", "flavours", "flavors", "aromes", "notes", "cup", "profil"),
        Key.ROAST_DATE to listOf("date de torrefaction", "torrefie le", "roasted on", "roast date", "torrefaction le", "roasted"),
        Key.ROAST_LEVEL to listOf("degre de torrefaction", "niveau de torrefaction", "roast level", "torrefaction", "roast"),
        Key.VARIETAL to listOf("varietes", "variete", "varietals", "varietal", "varieties", "variety", "cultivars", "cultivar"),
        Key.PROCESS to listOf("methode de traitement", "traitement", "processing", "procede", "process"),
        Key.PRODUCER to listOf("station de lavage", "washing station", "cooperative", "producteur", "producer", "farmer", "ferme", "farm", "finca", "estate", "coop"),
        Key.REGION to listOf("region", "zone", "area", "terroir"),
        Key.ALTITUDE to listOf("altitude", "elevation"),
        Key.WEIGHT to listOf("poids net", "net weight", "poids", "net wt"),
        Key.COUNTRY to listOf("pays d'origine", "pays", "country", "origine", "origin"),
    )

    private val countries = linkedMapOf(
        "ethiopi*" to "Éthiopie", "etiopia" to "Éthiopie", "kenya" to "Kenya", "colombi*" to "Colombie",
        "bresil" to "Brésil", "brazil" to "Brésil", "brasil" to "Brésil", "guatemala" to "Guatemala",
        "honduras" to "Honduras", "costa rica" to "Costa Rica", "panama" to "Panama", "el salvador" to "Salvador",
        "salvador" to "Salvador", "nicaragua" to "Nicaragua", "mexi*" to "Mexique", "peru" to "Pérou", "perou" to "Pérou",
        "bolivi*" to "Bolivie", "ecuador" to "Équateur", "equateur" to "Équateur", "rwanda" to "Rwanda", "burundi" to "Burundi",
        "tanzani*" to "Tanzanie", "uganda" to "Ouganda", "ouganda" to "Ouganda", "yemen" to "Yémen", "indonesi*" to "Indonésie",
        "sumatra" to "Indonésie", "papua" to "Papouasie-Nouvelle-Guinée", "papouasie" to "Papouasie-Nouvelle-Guinée",
        "india" to "Inde", "inde" to "Inde", "china" to "Chine", "chine" to "Chine", "yunnan" to "Chine",
        "vietnam" to "Vietnam", "myanmar" to "Myanmar", "laos" to "Laos", "thailand" to "Thaïlande", "thailande" to "Thaïlande",
        "congo" to "RD Congo", "malawi" to "Malawi", "zambi*" to "Zambie", "jamai*" to "Jamaïque", "hawaii" to "Hawaï",
        "cuba" to "Cuba", "dominican" to "Rép. dominicaine", "dominicaine" to "Rép. dominicaine", "haiti" to "Haïti",
        "timor" to "Timor oriental", "taiwan" to "Taïwan", "philippine*" to "Philippines",
    )

    private val varietals = listOf(
        "pink bourbon", "red bourbon", "yellow bourbon", "bourbon", "gesha", "geisha", "caturra", "catuai", "typica",
        "pacamara", "sl28", "sl-28", "sl 28", "sl34", "sl-34", "sl 34", "heirloom", "74110", "74112", "74158", "castillo",
        "maragogype", "mundo novo", "sidra", "wush wush", "ruiru 11", "batian", "parainema", "catimor", "sarchimor",
        "laurina", "eugenioides", "obata", "arara", "java", "villa sarchi", "tabi", "kurume", "landrace",
    )

    /** Checked in order: the most specific processes first. */
    private val processes = listOf(
        "maceration carbonique" to "Macération carbonique", "carbonic" to "Macération carbonique",
        "anaerob*" to "Anaérobie", "double fermentation" to "Double fermentation", "thermal shock" to "Choc thermique",
        "black honey" to "Black honey", "red honey" to "Red honey", "yellow honey" to "Yellow honey", "honey" to "Honey",
        "miel" to "Honey", "semi-lave" to "Semi-lavé", "semi-wash" to "Semi-lavé", "wet hulled" to "Wet hulled",
        "giling basah" to "Wet hulled", "natural" to "Nature", "nature" to "Nature", "naturel" to "Nature",
        "washed" to "Lavé", "lave" to "Lavé", "fully washed" to "Lavé",
    )

    private val months = mapOf(
        "janv" to 1, "jan" to 1, "fevr" to 2, "fev" to 2, "feb" to 2, "mars" to 3, "mar" to 3, "avr" to 4, "apr" to 4,
        "mai" to 5, "may" to 5, "juin" to 6, "jun" to 6, "juil" to 7, "jul" to 7, "aout" to 8, "aug" to 8,
        "sept" to 9, "sep" to 9, "oct" to 10, "nov" to 11, "dec" to 12,
    )

    fun parse(lines: List<OcrLine>, today: LocalDate = LocalDate.now()): LabelInfo {
        val clean = lines.map { it.copy(text = it.text.trim()) }.filter { it.text.isNotEmpty() }
        val norm = clean.map { normalize(it.text) }
        val all = norm.joinToString("\n")

        // 1. "Key: value" pairs (value on the same line, or on the next one).
        val found = mutableMapOf<Key, String>()
        val consumed = mutableSetOf<Int>()
        norm.forEachIndexed { i, line ->
            val (key, end) = keyAt(line) ?: return@forEachIndexed
            if (key in found) return@forEachIndexed
            var value = clean[i].text.drop(end).trim(*SEPARATORS).trim()
            // "Pays · Région · Altitude", "Producteur / ferme": a header made of labels, the value is below.
            if (isOnlyLabels(normalize(value)) && i + 1 < clean.size && keyAt(norm[i + 1]) == null) {
                value = clean[i + 1].text
                consumed += i + 1
            } else if (isOnlyLabels(normalize(value))) {
                value = ""
            }
            if (value.isNotEmpty()) {
                found[key] = value
                consumed += i
            }
        }

        // 2. Keyword / pattern detection over the whole text.
        val country = found[Key.COUNTRY]?.let { v -> countryIn(normalize(v)) ?: v.takeIf { it.split(' ').size <= 3 } }
            ?: countryIn(all)
        val process = found[Key.PROCESS]?.let { v -> processIn(normalize(v)) ?: v } ?: processIn(all)
        val varietal = found[Key.VARIETAL] ?: varietalsIn(all)
        val altitude = altitudeIn(found[Key.ALTITUDE]?.let(::normalize) ?: all)
            ?: found[Key.ALTITUDE]?.let { Regex("\\d{3,4}").find(it)?.value?.toInt() }
        val weight = weightIn(found[Key.WEIGHT]?.let(::normalize) ?: all)
        val roastDate = found[Key.ROAST_DATE]?.let { datesIn(normalize(it)).firstOrNull() }
            ?: datesIn(all).filter { !it.isAfter(today) }.maxOrNull()
        val roastLevel = roastLevelIn(found[Key.ROAST_LEVEL]?.let(::normalize) ?: all)
        val decaf = listOf("decaf", "decafeine", "sans cafeine", "swiss water").any { it in all }

        // 3. Name and roaster: the tallest lines that are not label fields or numbers.
        val titles = clean.indices
            .filter { it !in consumed }
            .filter { i -> clean[i].text.count(Char::isLetter) >= 3 && clean[i].text.length <= 40 }
            .filter { i -> keyAt(norm[i]) == null }
            .filter { i -> countryIn(norm[i]) == null || norm[i].split(' ').size > 2 }
            .sortedByDescending { clean[it].height }
            .map { titleCase(clean[it].text) }
            .distinct()

        return LabelInfo(
            name = titles.getOrNull(0),
            roaster = titles.getOrNull(1),
            country = country,
            region = found[Key.REGION],
            producer = found[Key.PRODUCER],
            altitudeM = altitude,
            varietal = varietal,
            process = process,
            roastLevel = roastLevel,
            roastDate = roastDate,
            weightG = weight,
            flavorNotes = found[Key.FLAVOR],
            decaf = decaf,
        )
    }

    private val SEPARATORS = charArrayOf(' ', ':', '-', '–', '—', '.', '|', '/', '·', '•', ',')

    /** The label key a (normalized) line starts with, and where it ends; spaces inside words are ignored (OCR splits). */
    private fun keyAt(line: String): Pair<Key, Int>? {
        for ((key, words) in keys) for (w in words) keyEnd(line, w)?.let { return key to it }
        return null
    }

    private fun keyEnd(line: String, word: String): Int? {
        val target = word.filter { it != ' ' }
        var i = 0
        var j = 0
        while (j < target.length) {
            if (i >= line.length) return null
            val c = line[i]
            if (c == ' ') { i++; continue }
            if (c != target[j]) return null
            i++
            j++
        }
        return if (i < line.length && line[i].isLetter()) null else i
    }

    /** True when [text] holds nothing but label words and separators (e.g. "region · altitude"). */
    private fun isOnlyLabels(text: String): Boolean {
        var rest = " $text "
        keys.flatMap { it.second }.sortedByDescending { it.length }.forEach { w ->
            rest = rest.replace(Regex("(?<![a-z])" + Regex.escape(w) + "(?![a-z])"), " ")
        }
        return rest.count(Char::isLetterOrDigit) < 2
    }

    fun normalize(s: String): String =
        Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "")

    /** Whole-word match; a trailing '*' marks a stem ("ethiopi*" matches Ethiopia, Éthiopie…). */
    private fun containsWord(text: String, word: String): Boolean {
        val stem = word.endsWith('*')
        val core = Regex.escape(word.removeSuffix("*"))
        val pattern = "(?<![a-z0-9])$core" + if (stem) "" else "(?![a-z0-9])"
        return Regex(pattern).containsMatchIn(text)
    }

    private fun countryIn(text: String) = countries.entries.firstOrNull { containsWord(text, it.key) }?.value

    private fun processIn(text: String) = processes.firstOrNull { containsWord(text, it.first) }?.second

    private fun varietalsIn(text: String): String? {
        val hits = mutableListOf<String>()
        varietals.forEach { v ->
            if (containsWord(text, v) && hits.none { normalize(it).contains(v) }) hits += pretty(v)
        }
        return hits.distinctBy { it.lowercase().replace("-", "").replace(" ", "") }.joinToString(", ").ifEmpty { null }
    }

    private fun pretty(v: String) = when (v) {
        "sl28", "sl-28", "sl 28" -> "SL-28"
        "sl34", "sl-34", "sl 34" -> "SL-34"
        "geisha" -> "Gesha"
        "catuai" -> "Catuaí"
        else -> v.split(' ').joinToString(" ") { w -> w.replaceFirstChar { it.titlecase() } }
    }

    /** "1 900 m", "1800-2000 masl", "1.750 msnm" → first value. */
    private fun altitudeIn(text: String): Int? {
        val m = Regex("(\\d[\\d .,]{2,5})\\s*(?:(?:-|–|a|to)\\s*\\d[\\d .,]{2,5}\\s*)?(m\\b|masl|mamsl|msnm|metres|meters|m\\.)").find(text)
            ?: return null
        return m.groupValues[1].filter(Char::isDigit).toIntOrNull()?.takeIf { it in 300..3500 }
    }

    private fun weightIn(text: String): Double? {
        Regex("(\\d+(?:[.,]\\d+)?)\\s?kg\\b").find(text)?.let { return it.groupValues[1].replace(',', '.').toDouble() * 1000 }
        return Regex("(?<![\\d.,])(\\d{2,4})\\s?(?:g|gr|gramm?es?)\\b").find(text)?.groupValues?.get(1)?.toDouble()
            ?.takeIf { it in 50.0..5000.0 }
    }

    private fun datesIn(text: String): List<LocalDate> {
        val out = mutableListOf<LocalDate>()
        Regex("\\b(\\d{1,2})[./-](\\d{1,2})[./-](\\d{2,4})\\b").findAll(text).forEach { m ->
            val (d, mo, y) = m.destructured
            date(y.toInt(), mo.toInt(), d.toInt())?.let(out::add)
        }
        Regex("\\b(\\d{4})-(\\d{2})-(\\d{2})\\b").findAll(text).forEach { m ->
            val (y, mo, d) = m.destructured
            date(y.toInt(), mo.toInt(), d.toInt())?.let(out::add)
        }
        Regex("\\b(\\d{1,2})(?:er)?\\s+([a-z]{3,9})\\.?\\s+(\\d{4})\\b").findAll(text).forEach { m ->
            val (d, name, y) = m.destructured
            val month = months.entries.firstOrNull { name.startsWith(it.key) }?.value ?: return@forEach
            date(y.toInt(), month, d.toInt())?.let(out::add)
        }
        return out
    }

    private fun date(y: Int, m: Int, d: Int): LocalDate? {
        val year = if (y < 100) 2000 + y else y
        return runCatching { LocalDate.of(year, m, d) }.getOrNull()
    }

    private fun roastLevelIn(text: String): RoastLevel? = when {
        Regex("medium[- ]?light|clair[- ]?moyen|blonde").containsMatchIn(text) -> RoastLevel.MEDIUM_LIGHT
        Regex("medium[- ]?dark|moyen[- ]?fonce").containsMatchIn(text) -> RoastLevel.MEDIUM_DARK
        Regex("light roast|torrefaction claire|torrefaction legere|\\bclaire?\\b|\\blight\\b").containsMatchIn(text) -> RoastLevel.LIGHT
        Regex("dark roast|torrefaction foncee|\\bfoncee?\\b|\\bdark\\b").containsMatchIn(text) -> RoastLevel.DARK
        Regex("medium roast|torrefaction moyenne|\\bmedium\\b|\\bmoyenne?\\b").containsMatchIn(text) -> RoastLevel.MEDIUM
        else -> null
    }

    /** "ROCKET BEAN" → "Rocket Bean"; mixed-case text is kept as is. */
    private fun titleCase(s: String): String =
        if (s.any(Char::isLowerCase)) s
        else s.lowercase().split(' ').joinToString(" ") { w -> w.replaceFirstChar { it.titlecase() } }
}
