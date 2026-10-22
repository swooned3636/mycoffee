package com.mycoffee.app.data

import com.mycoffee.app.data.MethodCategory.COLD
import com.mycoffee.app.data.MethodCategory.ESPRESSO
import com.mycoffee.app.data.MethodCategory.IMMERSION
import com.mycoffee.app.data.MethodCategory.OTHER
import com.mycoffee.app.data.MethodCategory.POUR_OVER
import com.mycoffee.app.data.MethodCategory.PRESSURE

/** Methods inserted on first launch. Ratio = output / dose. */
val defaultMethods = listOf(
    BrewMethod(name = "Espresso", category = ESPRESSO, defaultRatio = 2.0),
    BrewMethod(name = "Ristretto", category = ESPRESSO, defaultRatio = 1.5),
    BrewMethod(name = "Lungo", category = ESPRESSO, defaultRatio = 3.0),
    BrewMethod(name = "Hario V60", category = POUR_OVER, defaultRatio = 16.0),
    BrewMethod(name = "Kalita Wave", category = POUR_OVER, defaultRatio = 16.0),
    BrewMethod(name = "Chemex", category = POUR_OVER, defaultRatio = 16.0),
    BrewMethod(name = "Origami", category = POUR_OVER, defaultRatio = 16.0),
    BrewMethod(name = "Melitta", category = POUR_OVER, defaultRatio = 16.0),
    BrewMethod(name = "April Brewer", category = POUR_OVER, defaultRatio = 16.0),
    BrewMethod(name = "Orea", category = POUR_OVER, defaultRatio = 16.0),
    BrewMethod(name = "Woodneck", category = POUR_OVER, defaultRatio = 15.0),
    BrewMethod(name = "Batch brew", category = POUR_OVER, defaultRatio = 16.5),
    BrewMethod(name = "Clever Dripper", category = IMMERSION, defaultRatio = 16.0),
    BrewMethod(name = "Hario Switch", category = IMMERSION, defaultRatio = 16.0),
    BrewMethod(name = "French Press", category = IMMERSION, defaultRatio = 15.0),
    BrewMethod(name = "Siphon", category = IMMERSION, defaultRatio = 15.0),
    BrewMethod(name = "Café turc / Ibrik", category = IMMERSION, defaultRatio = 10.0),
    BrewMethod(name = "AeroPress", category = PRESSURE, defaultRatio = 15.0),
    BrewMethod(name = "Moka", category = PRESSURE, defaultRatio = 7.0),
    BrewMethod(name = "Cold brew", category = COLD, defaultRatio = 8.0),
    BrewMethod(name = "Japanese iced", category = COLD, defaultRatio = 15.0),
    BrewMethod(name = "Cupping", category = OTHER, defaultRatio = 18.0),
)
