package com.alexchavarin.motus

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Optic verification for Glass Lab 3.
 *
 * A real scrolling scene with crisp contrast contours helps determine if
 * the existing dock is actually sampling and refracting the page. Nothing
 * is painted above the dock and no synthetic glass overlay is introduced.
 * The same production navigation is drawn by MainActivity.
 */
@Composable
internal fun MotusGlassLabScreen(onBack: () -> Unit) {
    val pal = MotusStyle.current
    val bands = listOf(
        Color(0xFF5A37D5) to Color(0xFFE68ED9),
        Color(0xFF1567C7) to Color(0xFF70DAF7),
        Color(0xFF128A6A) to Color(0xFFBDE8A8),
        Color(0xFFE07540) to Color(0xFFF8D46A),
        Color(0xFF7C38C1) to Color(0xFFECA0F3),
        Color(0xFF2450AD) to Color(0xFFDBEEFC)
    )
    Column(
        Modifier.fillMaxSize()
            .background(if (pal.lightStatusIcons) Color(0xFFF8F8FD) else pal.top)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 18.dp, bottom = 150.dp),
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
            "Desliza estas tarjetas por debajo de la barra de navegación. " +
                "Observa si sus líneas rectas se curvan dentro de la cápsula.",
            fontSize = 13.sp,
            lineHeight = 19.sp,
            color = pal.text.copy(alpha = .8f)
        )
        Surface(
            color = pal.action.copy(alpha = .13f),
            shape = RoundedCornerShape(19.dp)
        ) {
            Text(
                "Prueba óptica: debe notarse el movimiento y la refracción de los " +
                    "contornos. No buscamos una barra totalmente transparente.",
                modifier = Modifier.padding(14.dp),
                color = pal.text, fontSize = 12.sp, lineHeight = 18.sp
            )
        }
        bands.forEachIndexed { index, (start, end) ->
            Box(Modifier.fillMaxWidth().height(175.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.linearGradient(listOf(start, end)))) {
                Canvas(Modifier.fillMaxSize()) {
                    val step = size.width / 19f
                    for (column in 0..19) {
                        val x = step * column
                        drawLine(
                            if (column % 2 == 0) Color.White.copy(alpha = .82f)
                            else Color(0xFF151321).copy(alpha = .73f),
                            Offset(x, 0f), Offset(x, size.height),
                            strokeWidth = (if (column % 4 == 0) 3.dp else 1.5.dp).toPx()
                        )
                    }
                    val mid = Offset(size.width * .72f, size.height * .47f)
                    drawCircle(Color.White.copy(alpha = .98f),
                        radius = 49.dp.toPx(), center = mid)
                    drawCircle(start, radius = 37.dp.toPx(), center = mid)
                    drawCircle(Color.White.copy(alpha = .94f),
                        radius = 22.dp.toPx(), center = mid)
                }
                Column(Modifier.align(Alignment.TopStart).padding(16.dp)) {
                    Text("CONTORNOS DE PRUEBA ${index + 1}",
                        fontWeight = FontWeight.Bold, fontSize = 12.sp,
                        color = Color.White)
                    Text("Mueve las franjas bajo la barra inferior.",
                        fontSize = 11.sp, color = Color.White)
                }
                Text("MOTUS  ·  GLASS",
                    modifier = Modifier.align(Alignment.BottomStart)
                        .padding(16.dp)
                        .background(Color.White.copy(alpha = .93f),
                            RoundedCornerShape(9.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    fontSize = 11.sp, fontWeight = FontWeight.Bold,
                    color = Color(0xFF272139)
                )
            }
        }
        Text("Si las líneas permanecen perfectamente rectas y no se difuminan, " +
            "sabremos que debemos revisar el origen de captura, no solo el tinte.",
            modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center,
            fontSize = 12.sp, lineHeight = 18.sp,
            color = pal.text.copy(alpha = .7f))
    }
}
