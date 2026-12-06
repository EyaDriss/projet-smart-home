package com.example.maisonintelligente.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.maisonintelligente.ui.theme.Fond
import com.example.maisonintelligente.viewmodel.MaisonViewModel

private data class Onglet(val titre: String, val icone: ImageVector)

@Composable
fun MainScreen(email: String, uid: String, onDeconnexion: () -> Unit) {
    val vm: MaisonViewModel = viewModel(key = "maison_$uid")
    val etat by vm.etat.collectAsState()
    val enLigne by vm.enLigne.collectAsState()
    val info by vm.info.collectAsState()

    var onglet by rememberSaveable { mutableIntStateOf(0) }
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(info) {
        info?.let {
            snackbar.showSnackbar(it)
            vm.effacerInfo()
        }
    }

    val onglets = listOf(
        Onglet("Accueil", Icons.Rounded.Home),
        Onglet("Commandes", Icons.Rounded.Tune),
        Onglet("Réglages", Icons.Rounded.Settings)
    )

    Scaffold(
        containerColor = Fond,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            NavigationBar(containerColor = Color.White) {
                onglets.forEachIndexed { i, o ->
                    NavigationBarItem(
                        selected = onglet == i,
                        onClick = { onglet = i },
                        icon = { Icon(o.icone, contentDescription = o.titre) },
                        label = { Text(o.titre) }
                    )
                }
            }
        }
    ) { padding ->
        Box(Modifier.padding(padding)) {
            when (onglet) {
                0 -> HomeScreen(etat = etat, enLigne = enLigne)
                1 -> CommandesScreen(
                    etat = etat,
                    enLigne = enLigne,
                    onLed = vm::setLed,
                    onVentilateur = vm::setVentilateur,
                    onToit = vm::setToit,
                    onMode = vm::setModeAuto
                )
                else -> ReglagesScreen(
                    etat = etat,
                    enLigne = enLigne,
                    email = email,
                    onRegleHumidite = vm::setRegleHumidite,
                    onSeuilPluie = vm::setSeuilPluie,
                    onSeuilHumidite = vm::setSeuilHumidite,
                    onDeconnexion = onDeconnexion
                )
            }
        }
    }
}
