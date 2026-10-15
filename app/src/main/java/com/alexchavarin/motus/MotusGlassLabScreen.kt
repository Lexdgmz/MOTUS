package com.alexchavarin.motus

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * MOTUS Glass Lab 4: a guaranteed high-contrast BACKDROP, not an overlay.
 *
 * The optical target is anchored to the bottom of the page, crossing exactly
 * under the existing production navigation regardless of scroll position.
 * This fixes the Lab 3 experiment, where the last card could be separated
 * from the bottom dock by a large blank/white region.
 */
@Composable
internal fun MotusGlassLabScreen(onBack: () -> Unit) {
    val pal = MotusStyle.current
    val motion = rememberInfiniteTransition(label = "Patrón óptico de prueba")
    val stripeOffset by motion.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "Franjas debajo del vidrio"
    )
    val pairs = listOf(
        Color(0xFF5A37D5) to Color(0xFFE68ED9),
        Color(0xFF1567C7) to Color(0xFF70DAF7),
        Color(0xFF128A6A) to Color(0xFFBDE8A8),
        Color(0xFFE07540) to Color(0xFFF8D46A)
    )

    Box(Modifier.fillMaxSize().background(
        if (pal.lightStatusIcons) Color(0xFFF8F8FD) else pal.top
    )) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 18.dp)
                .padding(bottom = 345.dp),
            verticalArrangement = Arrangement.spacedBy(15.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Rounded.ArrowBack, "Volver a Ajustes", tint = pal.text)
                }
                Icon(Icons.Rounded.Science, null, tint = pal.action,
                    modifier = Modifier.size(27.dp))
                Spacer(Modifier.width(8.dp))
                Text("Laboratorio de vidrio", fontSize = 21.sp,
                    fontWeight = FontWeight.Bold, color = pal.text)
            }
            Text(
                "Observa las franjas que se mueven continuamente detrás de " +
                    "la barra inferior. Deben cambiar dentro del vidrio " +
                    "sin que la cápsula pierda su apariencia perlada.",
                fontSize = 13.sp, lineHeight = 19.sp,
                color = pal.text.copy(alpha = .84f)
            )
            Surface(color = pal.action.copy(alpha = .13f),
                shape = RoundedCornerShape(19.dp)) {
                Text(
                    "Prueba de captura real: compara las líneas y los colores " +
                        "justo arriba de la barra con los que aparecen dentro de ella. " +
                        "Si solo ves blanco, la captura o el renderizado aún necesita arreglo.",
                    modifier = Modifier.padding(14.dp),
                    color = pal.text, fontSize = 12.sp, lineHeight = 18.sp
                )
            }
            pairs.forEachIndexed { index, (first, second) ->
                Box(Modifier.fillMaxWidth().height(155.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.linearGradient(listOf(first, second)))) {
                    Canvas(Modifier.fillMaxSize()) {
                        val step = size.width / 20f
                        for (i in 0..20) {
                            drawLine(
                                if (i % 2 == 0) Color.White
                                else Color(0xFF1B153A),
                                Offset(i * step, 0f),
                                Offset(i * step, size.height),
                                strokeWidth = (if (i % 4 == 0) 3.dp else 2.dp).toPx()
                            )
                        }
                    }
                    Text("FRANJAS DE PRUEBA ${index + 1}",
                        modifier = Modifier.align(Alignment.Center)
                            .background(Color.White.copy(alpha = .91f),
                                RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        fontWeight = FontWeight.Bold, fontSize = 12.sp,
                        color = Color(0xFF26223A))
                }
            }
            Text(
                "La prueba automática inferior permanece alineada con la barra " +
                    "aunque desplaces las tarjetas de arriba.",
                color = pal.text.copy(alpha = .75f),
                fontSize = 12.sp, textAlign = TextAlign.Center
            )
        }

        // Rendered AFTER the scrolling content but INSIDE the page subtree:
        // this pattern is physically behind the floating navigation sibling
        // and stays there through every frame of the 2.6-second animation.
        Canvas(
            Modifier.fillMaxWidth().height(330.dp)
                .align(Alignment.BottomCenter)
        ) {
            val w = size.width
            val h = size.height
            drawRect(
                brush = Brush.verticalGradient(listOf(
                    Color(0xFF7E45DD), Color(0xFF0F5EBF),
                    Color(0xFF17B1AD), Color(0xFFE48EC8)
                ))
            )
            val unit = w / 11f
            val displacement = stripeOffset * unit * 2f
            for (i in -4..17) {
                val x = i * unit * 2f + displacement
                val tint = when ((i + 400) % 4) {
                    0 -> Color(0xFFFFFBE9)
                    1 -> Color(0xFF11122A)
                    2 -> Color(0xFFFFA83C)
                    else -> Color(0xFF2BEBEA)
                }
                drawRect(tint, topLeft = Offset(x, 0f),
                    size = Size(unit * .85f, h))
                drawRect(Color.White, topLeft = Offset(x + unit * .85f, 0f),
                    size = Size((unit * .11f).coerceAtLeast(1f), h))
            }
            val orb = Offset(w * .72f, h * .26f)
            drawCircle(Color.White, radius = 38.dp.toPx(), center = orb)
            drawCircle(Color(0xFF21143B), radius = 28.dp.toPx(), center = orb)
            drawCircle(Color.White, radius = 14.dp.toPx(), center = orb)
        }
        Text(
            "PATRÓN EN MOVIMIENTO · DEBAJO DE LA BARRA",
            modifier = Modifier.align(Alignment.BottomCenter)
                .padding(bottom = 134.dp)
                .background(Color(0xF6FFFFFF), RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 7.dp),
            color = Color(0xFF27213B),
            fontSize = 10.sp, fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
    }
}
