package com.example.maisonintelligente.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp

/**
 * Illustration de la maquette dessinée en Compose (aucune image à ajouter) :
 * maison + séchoir à linge dont le toit s'anime selon l'état réel, pluie animée, lampe allumée.
 */
@Composable
fun HouseIllustration(
    toitFerme: Boolean,
    pluie: Boolean,
    lampeAllumee: Boolean,
    modifier: Modifier = Modifier
) {
    val progression by animateFloatAsState(
        targetValue = if (toitFerme) 1f else 0f,
        animationSpec = tween(900),
        label = "toit"
    )
    val transition = rememberInfiniteTransition(label = "pluie")
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing)),
        label = "t"
    )

    val ciel = if (pluie) {
        listOf(Color(0xFF3D5A80), Color(0xFF98C1D9))
    } else {
        listOf(Color(0xFF7FD1E8), Color(0xFFE0F7FA))
    }

    Canvas(
        modifier
            .fillMaxWidth()
            .height(190.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.verticalGradient(ciel))
    ) {
        val w = size.width
        val h = size.height
        val sol = h * 0.88f

        // Soleil ou nuage
        if (!pluie) {
            drawCircle(Color(0xFFFFD166), radius = h * 0.09f, center = Offset(w * 0.88f, h * 0.18f))
        } else {
            val nuage = Color(0xFF5C6B7A)
            drawCircle(nuage, radius = h * 0.08f, center = Offset(w * 0.80f, h * 0.16f))
            drawCircle(nuage, radius = h * 0.10f, center = Offset(w * 0.86f, h * 0.13f))
            drawRoundRect(
                nuage,
                topLeft = Offset(w * 0.74f, h * 0.15f),
                size = Size(w * 0.21f, h * 0.09f),
                cornerRadius = CornerRadius(h * 0.045f)
            )
        }

        // Positions du séchoir
        val roofLeft = w * 0.52f
        val roofWidth = w * (0.08f + 0.42f * progression)
        val roofY = h * 0.34f

        // Pluie (s'arrête sur le toit quand il est fermé)
        if (pluie) {
            val n = 18
            for (i in 0 until n) {
                val x = w * (i + 0.5f) / n
                val sousToit = x > roofLeft && x < roofLeft + roofWidth
                val limite = if (sousToit) roofY else sol
                val y = ((t + i * 0.37f) % 1f) * limite
                drawLine(
                    Color(0xFFBBD7FF),
                    start = Offset(x, y),
                    end = Offset(x - 6f, y + 22f),
                    strokeWidth = 3f,
                    cap = StrokeCap.Round
                )
            }
        }

        // Sol
        drawRect(Color(0xFF6BBF8A), topLeft = Offset(0f, sol), size = Size(w, h - sol))

        // Maison
        drawRect(Color(0xFFFFF3E0), topLeft = Offset(w * 0.06f, h * 0.45f), size = Size(w * 0.36f, sol - h * 0.45f))
        val toitMaison = Path().apply {
            moveTo(w * 0.03f, h * 0.45f)
            lineTo(w * 0.24f, h * 0.26f)
            lineTo(w * 0.45f, h * 0.45f)
            close()
        }
        drawPath(toitMaison, Color(0xFFC8553D))

        // Fenêtre (lumineuse si la lampe est allumée)
        val fenetre = Offset(w * 0.11f, h * 0.54f)
        if (lampeAllumee) {
            drawCircle(Color(0xFFFFB703).copy(alpha = 0.28f), radius = h * 0.15f, center = Offset(fenetre.x + w * 0.045f, fenetre.y + h * 0.06f))
        }
        drawRect(
            if (lampeAllumee) Color(0xFFFFD166) else Color(0xFFB0BEC5),
            topLeft = fenetre,
            size = Size(w * 0.09f, h * 0.12f)
        )
        // Porte
        drawRect(Color(0xFF8D6E63), topLeft = Offset(w * 0.28f, h * 0.62f), size = Size(w * 0.09f, sol - h * 0.62f))

        // Séchoir : poteaux + fil + linge
        val poteau = Color(0xFF455A64)
        drawLine(poteau, Offset(w * 0.55f, h * 0.38f), Offset(w * 0.55f, sol), strokeWidth = 8f, cap = StrokeCap.Round)
        drawLine(poteau, Offset(w * 0.93f, h * 0.38f), Offset(w * 0.93f, sol), strokeWidth = 8f, cap = StrokeCap.Round)
        drawLine(Color(0xFF90A4AE), Offset(w * 0.55f, h * 0.5f), Offset(w * 0.93f, h * 0.5f), strokeWidth = 3f)
        val linge = listOf(Color(0xFFEF476F), Color(0xFF3A86FF), Color(0xFFFFB703))
        linge.forEachIndexed { k, c ->
            drawRoundRect(
                c,
                topLeft = Offset(w * (0.60f + 0.1f * k), h * 0.5f),
                size = Size(w * 0.06f, h * 0.15f),
                cornerRadius = CornerRadius(6f)
            )
        }

        // Toit coulissant du séchoir
        drawRoundRect(
            Color(0xFF1D3557),
            topLeft = Offset(roofLeft, roofY),
            size = Size(roofWidth, h * 0.05f),
            cornerRadius = CornerRadius(10f)
        )
    }
}
