package com.mycoffee.app.data

import kotlin.math.abs

const val DOSE_TOLERANCE_G = 0.3
const val YIELD_TOLERANCE_G = 2.0

/**
 * The one thing to change on the next shot, or null when nothing stands out. Dose and yield come first:
 * a shot time only means something at the target recipe. Taste is used once the time is right.
 */
fun Brew.dialInAdvice(bean: Bean?): String? {
    if (waterG != null) return null // old filter brew
    if (rating >= 8) return "Très bon shot : garde ces réglages."

    val targetDose = bean?.targetDoseG
    val targetYield = bean?.targetYieldG
    if (targetDose != null && doseG != null && abs(doseG - targetDose) > DOSE_TOLERANCE_G) {
        return "Dose à ${doseG.fmt()} g : reviens à ${targetDose.fmt()} g avant de toucher à la mouture."
    }
    if (targetYield != null && yieldG != null && abs(yieldG - targetYield) > YIELD_TOLERANCE_G) {
        return "Rendement à ${yieldG.fmt()} g : arrête le shot à ${targetYield.fmt()} g avant de toucher à la mouture."
    }

    val min = bean?.targetTimeMinSec
    val max = bean?.targetTimeMaxSec
    if (timeSec != null && min != null && timeSec < min) return "Trop rapide ($timeSec s) : mouds plus fin."
    if (timeSec != null && max != null && timeSec > max) return "Trop lent ($timeSec s) : mouds plus gros."

    val timeOnTarget = timeSec != null && (min != null || max != null)
    return when {
        acidity >= 4 && acidity - bitterness >= 2 ->
            "Trop acide, sous-extrait : " + if (timeOnTarget) "allonge de 2 à 4 g ou monte de 1 °C." else "mouds plus fin."
        bitterness >= 4 && bitterness - acidity >= 2 ->
            "Trop amer, sur-extrait : " + if (timeOnTarget) "raccourcis de 2 à 4 g ou baisse de 1 °C." else "mouds plus gros."
        else -> null
    }
}
