package com.example.maisonintelligente.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Umbrella
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.maisonintelligente.data.EtatMaison
import com.example.maisonintelligente.ui.components.CarteBlanche
import com.example.maisonintelligente.ui.components.HouseIllustration
import com.example.maisonintelligente.ui.components.IconBadge
import com.example.maisonintelligente.ui.components.MetricCard
import com.example.maisonintelligente.ui.components.ScreenHeader
import com.example.maisonintelligente.ui.components.StatusTile
import com.example.maisonintelligente.ui.theme.Amber
import com.example.maisonintelligente.ui.theme.Coral
import com.example.maisonintelligente.ui.theme.Mint
import com.example.maisonintelligente.ui.theme.RainBlue
import com.example.maisonintelligente.ui.theme.Teal
import com.example.maisonintelligente.ui.theme.Violet

@Composable
fun HomeScreen(etat: EtatMaison?, enLigne: Boolean, modifier: Modifier = Modifier) {
    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        ScreenHeader("Ma maison", "Vue d'ensemble en temps réel", enLigne)

        if (etat == null) {
            Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Spacer(Modifier.height(12.dp))
                    Text("Connexion à la maquette…", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            return@Column
        }

        Column(
            Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!enLigne) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Coral.copy(alpha = 0.12f))
                        .padding(14.dp)
                ) {
                    Text(
                        "L'ESP32 ne répond pas. Vérifie son alimentation et le Wi-Fi 2,4 GHz. " +
                            "Les valeurs affichées sont les dernières reçues.",
                        color = Coral,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            HouseIllustration(
                toitFerme = etat.toitFerme,
                pluie = etat.pluieDetectee,
                lampeAllumee = etat.led
            )

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricCard(
                    icone = Icons.Rounded.Thermostat,
                    titre = "Température",
                    valeur = etat.temperature?.let { "%.1f".format(it) } ?: "--",
                    unite = "°C",
                    couleur = Coral,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    icone = Icons.Rounded.WaterDrop,
                    titre = "Humidité",
                    valeur = etat.humidite?.let { "%.0f".format(it) } ?: "--",
                    unite = "%",
                    couleur = RainBlue,
                    modifier = Modifier.weight(1f)
                )
            }

            // Carte pluie
            val intensite = ((4095 - etat.pluieValeur) / 4095f).coerceIn(0f, 1f)
            CarteBlanche(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(Icons.Rounded.Umbrella, if (etat.pluieDetectee) RainBlue else Mint)
                        Column(Modifier.padding(start = 12.dp)) {
                            Text(
                                "Capteur de pluie",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                if (etat.pluieDetectee) "Pluie détectée" else "Temps sec",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    LinearProgressIndicator(
                        progress = { intensite },
                        color = RainBlue,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Valeur brute : ${etat.pluieValeur} / 4095 (seuil ${etat.seuilPluie})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                "États",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 4.dp)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatusTile(
                    Icons.Rounded.Checkroom, "Séchoir",
                    if (etat.toitFerme) "Fermé" else "Ouvert",
                    etat.toitFerme, Teal, Modifier.weight(1f)
                )
                StatusTile(
                    Icons.Rounded.Lightbulb, "Lampe",
                    if (etat.led) "Allumée" else "Éteinte",
                    etat.led, Amber, Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatusTile(
                    Icons.Rounded.Air, "Ventilateur",
                    if (etat.ventilateur) "En marche" else "Arrêté",
                    etat.ventilateur, RainBlue, Modifier.weight(1f)
                )
                StatusTile(
                    if (etat.modeAuto) Icons.Rounded.AutoMode else Icons.Rounded.TouchApp,
                    "Mode",
                    if (etat.modeAuto) "Automatique" else "Manuel",
                    true, Violet, Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}
