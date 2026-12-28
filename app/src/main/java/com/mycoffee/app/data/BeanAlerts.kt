package com.mycoffee.app.data

import java.time.LocalDate

private const val REST_DAYS = 7L
private const val STALE_DAYS = 45L
private const val LOW_STOCK_SHOTS = 3
private const val USUAL_DOSE_G = 18.0

/** Freshness and stock warnings for an open bag, given the [usedG] grams already brewed. */
fun Bean.alerts(usedG: Double, today: LocalDate = LocalDate.now()): List<String> {
    if (archived || wishlist) return emptyList()
    val left = weightG?.minus(usedG)
    if (left != null && left <= 0) return listOf("Sac vide : à archiver")
    val dose = targetDoseG?.takeIf { it > 0 } ?: USUAL_DOSE_G
    return listOfNotNull(
        roastDate?.let {
            when {
                today < it.plusDays(REST_DAYS) -> "Trop frais : attends le ${it.plusDays(REST_DAYS).format()}"
                today > it.plusDays(STALE_DAYS) -> "À finir vite : torréfié le ${it.format()}"
                else -> null
            }
        },
        left?.takeIf { it < LOW_STOCK_SHOTS * dose }?.let { "Stock bas : ${it.fmt(0)} g" },
    )
}
