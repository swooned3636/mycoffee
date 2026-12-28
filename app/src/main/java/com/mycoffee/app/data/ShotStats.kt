package com.mycoffee.app.data

import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId

/** Grams of coffee brewed in each of the last [months] months, oldest first; months without a shot are 0. */
fun List<Brew>.monthlyUsage(
    months: Int = 6,
    now: YearMonth = YearMonth.now(),
    zone: ZoneId = ZoneId.systemDefault(),
): List<Pair<YearMonth, Double>> {
    val used = groupBy { YearMonth.from(Instant.ofEpochMilli(it.dateTime).atZone(zone)) }
        .mapValues { (_, shots) -> shots.sumOf { it.doseG ?: 0.0 } }
    return (months - 1 downTo 0).map { now.minusMonths(it.toLong()) }.map { it to (used[it] ?: 0.0) }
}

/** (setting, rating) of every rated shot whose grind setting is a plain number. */
fun List<Brew>.grindVsRating(): List<Pair<Double, Int>> =
    filter { it.rating > 0 }.mapNotNull { b -> b.grindSetting.toDoubleLenient()?.let { it to b.rating } }
