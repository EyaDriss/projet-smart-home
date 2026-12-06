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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.maisonintelligente.data.EtatMaison
import com.example.maisonintelligente.ui.components.CarteBlanche
import com.example.maisonintelligente.ui.components.ChoicePair
import com.example.maisonintelligente.ui.components.IconBadge
import com.example.maisonintelligente.ui.components.ScreenHeader
import com.example.maisonintelligente.ui.theme.Amber
import com.example.maisonintelligente.ui.theme.RainBlue
import com.example.maisonintelligente.ui.theme.Teal
import com.example.maisonintelligente.ui.theme.Violet

@Composable
fun CommandesScreen(
    etat: EtatMaison?,
    enLigne: Boolean,
    onLed: (Boolean) -> Unit,
    onVentilateur: (Boolean) -> Unit,
    onToit: (Boolean) -> Unit,
    onMode: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        ScreenHeader("Commandes", "Pilote ta maison à distance", enLigne)

        if (etat == null) {
            Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Column
        }

        Column(
            Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Lampe
            InterrupteurCard(
                icone = Icons.Rounded.Lightbulb,
                couleur = Amber,
                titre = "Lampe",
                sousTitre = if (etat.led) "Allumée" else "Éteinte",
                actif = etat.led,
                onChange = onLed
            )
            // Ventilateur
            InterrupteurCard(
                icone = Icons.Rounded.Air,
                couleur = RainBlue,
                titre = "Ventilateur",
                sousTitre = if (etat.ventilateur) "En marche" else "Arrêté",
                actif = etat.ventilateur,
                onChange = onVentilateur
            )

            // Séchoir à linge (= toit)
            CarteBlanche(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(Icons.Rounded.Checkroom, Teal)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Séchoir à linge", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                if (etat.toitFerme) "Toit fermé : linge protégé" else "Toit ouvert : linge à l'air libre",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    ChoicePair(
                        options = listOf("Ouvrir", "Fermer"),
                        selected = if (etat.toitFerme) 1 else 0,
                        onSelect = { onToit(it == 1) }
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Commander le séchoir passe la maison en mode manuel.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Mode auto / manuel
            CarteBlanche(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(Icons.Rounded.AutoMode, Violet)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Mode de fonctionnement", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                if (etat.modeAuto) "Le capteur de pluie décide du toit" else "Le capteur de pluie est ignoré",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    ChoicePair(
                        options = listOf("Automatique", "Manuel"),
                        selected = if (etat.modeAuto) 0 else 1,
                        onSelect = { onMode(it == 0) }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun InterrupteurCard(
    icone: androidx.compose.ui.graphics.vector.ImageVector,
    couleur: androidx.compose.ui.graphics.Color,
    titre: String,
    sousTitre: String,
    actif: Boolean,
    onChange: (Boolean) -> Unit
) {
    CarteBlanche(Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconBadge(icone, couleur)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(titre, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    sousTitre,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = actif, onCheckedChange = onChange)
        }
    }
}
