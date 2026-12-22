package com.mycoffee.app.data

/** Averages over the shots pulled with one pressure profile; null when no shot has the value. */
data class ProfileStats(
    val shots: Int,
    val rating: Double?,
    val doseG: Double?,
    val yieldG: Double?,
    val ratio: Double?,
    val timeSec: Double?,
    val extraction: Double?,
    /** One average per tasting axis, or null when no shot was tasted. */
    val tasting: List<Double>?,
)

/** [tasting] gives a shot's scores; all zeros means "not tasted" and is left out, like a zero rating. */
fun List<Brew>.profileStats(tasting: (Brew) -> List<Int>): ProfileStats {
    fun avg(value: (Brew) -> Number?): Double? =
        mapNotNull { value(it)?.toDouble() }.takeIf { it.isNotEmpty() }?.average()
    val tasted = map(tasting).filter { scores -> scores.any { it > 0 } }
    return ProfileStats(
        shots = size,
        rating = avg { b -> b.rating.takeIf { it > 0 } },
        doseG = avg { it.doseG },
        yieldG = avg { it.yieldG },
        ratio = avg { it.ratio() },
        timeSec = avg { it.timeSec },
        extraction = avg { it.extractionYield() },
        tasting = tasted.firstOrNull()?.indices?.map { axis -> tasted.map { it[axis] }.average() },
    )
}
