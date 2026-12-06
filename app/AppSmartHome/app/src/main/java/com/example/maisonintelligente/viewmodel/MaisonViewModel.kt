package com.example.maisonintelligente.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.maisonintelligente.data.EtatMaison
import com.example.maisonintelligente.data.MaisonRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MaisonViewModel : ViewModel() {

    private val repo = MaisonRepository()

    private val _etat = MutableStateFlow<EtatMaison?>(null)
    val etat: StateFlow<EtatMaison?> = _etat

    private val _info = MutableStateFlow<String?>(null)
    val info: StateFlow<String?> = _info

    // « En ligne » = le dernierSignal de l'ESP32 a changé il y a moins de 15 s.
    // On compare avec l'heure de RÉCEPTION sur le téléphone (pas de souci d'horloge décalée).
    private var dernierSignalVu = 0L
    private val _heureDernierSignal = MutableStateFlow(0L)
    private val _maintenant = MutableStateFlow(System.currentTimeMillis())

    val enLigne: StateFlow<Boolean> =
        combine(_heureDernierSignal, _maintenant) { recu, now ->
            recu > 0 && now - recu < 15_000
        }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    init {
        viewModelScope.launch {
            repo.etatFlow()
                .catch { _info.value = "Erreur Firebase : ${it.message}" }
                .collect { e ->
                    _etat.value = e
                    if (e.dernierSignal != dernierSignalVu) {
                        dernierSignalVu = e.dernierSignal
                        _heureDernierSignal.value = System.currentTimeMillis()
                    }
                }
        }
        viewModelScope.launch {
            while (true) {
                _maintenant.value = System.currentTimeMillis()
                delay(2000)
            }
        }
    }

    // ---------- Commandes (écrites dans /maison/commandes) ----------
    fun setLed(on: Boolean) =
        envoyer("led", on, if (on) "Lampe allumée" else "Lampe éteinte")

    fun setVentilateur(on: Boolean) =
        envoyer("ventilateur", on, if (on) "Ventilateur en marche" else "Ventilateur arrêté")

    /** true = fermer le séchoir (toit), false = l'ouvrir. L'ESP32 passe alors en mode manuel. */
    fun setToit(ferme: Boolean) =
        envoyer("toit", ferme, if (ferme) "Fermeture du séchoir…" else "Ouverture du séchoir…")

    fun setModeAuto(auto: Boolean) =
        envoyer("modeAuto", auto, if (auto) "Mode automatique activé" else "Mode manuel activé")

    fun setRegleHumidite(on: Boolean) =
        envoyer("utiliserHumidite", on, if (on) "Règle d'humidité activée" else "Règle d'humidité désactivée")

    fun setSeuilPluie(valeur: Int) =
        envoyer("seuilPluie", valeur, "Seuil de pluie : $valeur")

    fun setSeuilHumidite(valeur: Double) =
        envoyer("seuilHumidite", valeur, "Seuil d'humidité : ${valeur.toInt()} %")

    fun effacerInfo() {
        _info.value = null
    }

    private fun envoyer(cle: String, valeur: Any, message: String) {
        repo.envoyer(cle, valeur)
            .addOnSuccessListener { _info.value = message }
            .addOnFailureListener { _info.value = "Échec de l'envoi : ${it.message}" }
    }
}
