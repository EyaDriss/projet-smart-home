package com.example.maisonintelligente.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Umbrella
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.maisonintelligente.data.EtatMaison
import com.example.maisonintelligente.ui.components.CarteBlanche
import com.example.maisonintelligente.ui.components.IconBadge
import com.example.maisonintelligente.ui.components.ScreenHeader
import com.example.maisonintelligente.ui.theme.Coral
import com.example.maisonintelligente.ui.theme.RainBlue

@Composable
fun ReglagesScreen(
    etat: EtatMaison?,
    enLigne: Boolean,
    email: String,
    onRegleHumidite: (Boolean) -> Unit,
    onSeuilPluie: (Int) -> Unit,
    onSeuilHumidite: (Double) -> Unit,
    onDeconnexion: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        ScreenHeader("Réglages", "Ajuste la sensibilité de ta maison", enLigne)

        if (etat == null) {
            Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Column
        }

        // Valeurs locales des curseurs : on envoie à Firebase seulement quand on relâche.
        var seuilPluie by remember(etat.seuilPluie) { mutableFloatStateOf(etat.seuilPluie.toFloat()) }
        var seuilHum by remember(etat.seuilHumidite) { mutableFloatStateOf(etat.seuilHumidite.toFloat()) }

        Column(
            Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Seuil de pluie
            CarteBlanche(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(Icons.Rounded.Umbrella, RainBlue)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Seuil de pluie", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "Valeur du capteur sous laquelle il pleut",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            seuilPluie.toInt().toString(),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = seuilPluie,
                        onValueChange = { seuilPluie = it },
                        onValueChangeFinished = { onSeuilPluie(seuilPluie.toInt()) },
                        valueRange = 500f..4000f,
                        steps = 34
                    )
                    Text(
                        "Plus le seuil est haut, plus le capteur est sensible. " +
                            "Valeur actuelle du capteur : ${etat.pluieValeur}.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Règle d'humidité
            CarteBlanche(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(Icons.Rounded.WaterDrop, RainBlue)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Règle d'humidité", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "Anticiper la pluie",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = etat.utiliserHumidite, onCheckedChange = onRegleHumidite)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Seuil d'humidité",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            "${seuilHum.toInt()} %",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = seuilHum,
                        onValueChange = { seuilHum = it },
                        onValueChangeFinished = { onSeuilHumidite(seuilHum.toDouble()) },
                        valueRange = 40f..95f,
                        steps = 54
                    )
                    Text(
                        "Si activée, le séchoir se ferme dès que l'humidité atteint le seuil, " +
                            "avant même la pluie. Humidité actuelle : " +
                            (etat.humidite?.let { "%.0f %%".format(it) } ?: "--") + ".",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Architecture (met en valeur le projet)
            CarteBlanche(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("À propos", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Capteurs (pluie, DHT11) → ESP32 → Firebase Realtime Database → Application Dari",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Projet IoT · Maison intelligente prédictive · ISIMS Sfax",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Compte
            CarteBlanche(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("Compte", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        email,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = onDeconnexion,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, null, tint = Coral)
                        Spacer(Modifier.width(8.dp))
                        Text("Se déconnecter", color = Coral)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}
