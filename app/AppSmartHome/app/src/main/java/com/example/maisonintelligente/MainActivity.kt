package com.example.maisonintelligente

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.maisonintelligente.ui.screens.LoginScreen
import com.example.maisonintelligente.ui.screens.MainScreen
import com.example.maisonintelligente.ui.theme.MaisonIntelligenteTheme
import com.example.maisonintelligente.viewmodel.AuthViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // En-têtes sombres en haut de chaque écran -> icônes de la barre d'état claires
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT))
        setContent {
            MaisonIntelligenteTheme {
                DariApp()
            }
        }
    }
}

@Composable
fun DariApp(authVm: AuthViewModel = viewModel()) {
    if (authVm.connecte) {
        MainScreen(
            email = authVm.email,
            uid = authVm.uid,
            onDeconnexion = authVm::deconnexion
        )
    } else {
        LoginScreen(authVm)
    }
}
