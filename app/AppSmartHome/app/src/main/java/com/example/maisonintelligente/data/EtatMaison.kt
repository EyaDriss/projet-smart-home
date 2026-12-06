package com.example.maisonintelligente.data

import com.google.firebase.database.DataSnapshot

/** Miroir de /maison/etat (écrit par l'ESP32). */
data class EtatMaison(
    val temperature: Double? = null,
    val humidite: Double? = null,
    val pluieValeur: Int = 4095,
    val pluieDetectee: Boolean = false,
    val toitFerme: Boolean = false,
    val led: Boolean = false,
    val ventilateur: Boolean = false,
    val modeAuto: Boolean = true,
    val utiliserHumidite: Boolean = false,
    val seuilPluie: Int = 2500,
    val seuilHumidite: Double = 80.0,
    val dernierSignal: Long = 0L
)

// Firebase renvoie Long ou Double selon la valeur : on lit en Any? puis on convertit.
private fun DataSnapshot.nombre(cle: String): Number? = child(cle).value as? Number
private fun DataSnapshot.booleen(cle: String, defaut: Boolean): Boolean =
    child(cle).value as? Boolean ?: defaut

fun DataSnapshot.versEtat(): EtatMaison = EtatMaison(
    temperature = nombre("temperature")?.toDouble(),
    humidite = nombre("humidite")?.toDouble(),
    pluieValeur = nombre("pluieValeur")?.toInt() ?: 4095,
    pluieDetectee = booleen("pluieDetectee", false),
    toitFerme = booleen("toitFerme", false),
    led = booleen("led", false),
    ventilateur = booleen("ventilateur", false),
    modeAuto = booleen("modeAuto", true),
    utiliserHumidite = booleen("utiliserHumidite", false),
    seuilPluie = nombre("seuilPluie")?.toInt() ?: 2500,
    seuilHumidite = nombre("seuilHumidite")?.toDouble() ?: 80.0,
    dernierSignal = nombre("dernierSignal")?.toLong() ?: 0L
)
