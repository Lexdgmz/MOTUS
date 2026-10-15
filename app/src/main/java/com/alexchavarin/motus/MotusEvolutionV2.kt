package com.alexchavarin.motus

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.max

private val EvoPink = Color(0xFFE77BCB)
private val EvoBlue = Color(0xFF6DC4F5)
private val EvoViolet = Color(0xFFB08DE8)
private val EvoGreen = Color(0xFF16A785)
private val EvoOrange = Color(0xFFF9A852)

@Composable
private fun EvoSurface(modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit) {
    val pal = MotusStyle.current
    Surface(modifier = modifier, shape = RoundedCornerShape(22.dp),
        color = if (pal.lightStatusIcons) Color.White.copy(alpha = .95f) else pal.middle,
        border = BorderStroke(1.dp, pal.text.copy(alpha = .09f)),
        shadowElevation = if (pal.lightStatusIcons) 1.dp else 0.dp) {
        Column(Modifier.padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp), content = content)
    }
}

@Composable
private fun EvoProfileAvatar() {
    val ctx = LocalContext.current
    val avatar = remember {
        val f = File(ctx.filesDir, "avatar.jpg")
        MotusProgressPhotos.thumbnail(f, 160)
    }
    Box(Modifier.size(49.dp)
        .background(Brush.linearGradient(listOf(Color(0xFFFBD7F7),Color(0xFFCFEFFF))),
            CircleShape).clip(CircleShape), contentAlignment = Alignment.Center) {
        if (avatar == null) Icon(Icons.Rounded.Person, "Foto de perfil",
            tint = MotusSicily.Deep, modifier = Modifier.size(28.dp))
        else Image(avatar.asImageBitmap(), "Foto de perfil",
            modifier = Modifier.fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    drawRect(brush = Brush.radialGradient(
                        .62f to Color.Black, 1f to Color.Transparent,
                        center = Offset(size.width / 2f, size.height / 2f),
                        radius = size.minDimension * .57f
                    ), blendMode = BlendMode.DstIn)
                }, contentScale = ContentScale.Crop)
    }
}

@Composable
private fun EvoProgressImage(photo: MotusProgressPhoto?,
    modifier: Modifier = Modifier,
    label: String,
    onGallery: () -> Unit) {
    val pal = MotusStyle.current
    val pic = remember(photo?.file?.absolutePath, photo?.file?.lastModified()) {
        photo?.let { MotusProgressPhotos.thumbnail(it.file, 800) }
    }
    Box(modifier.clip(RoundedCornerShape(18.dp))
        .background(Brush.linearGradient(listOf(
            Color(0xFFF8E8F6), Color(0xFFD9F2FE))))
        .clickable(onClick = onGallery)) {
        if (pic != null) Image(pic.asImageBitmap(), "Foto de progreso: $label",
            modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center) {
            Icon(Icons.Rounded.AddPhotoAlternate, null, tint = EvoViolet,
                modifier = Modifier.size(29.dp))
            Spacer(Modifier.height(8.dp))
            Text("Añadir foto", color = Color(0xFF526778), fontSize = 11.sp)
        }
        Box(Modifier.align(Alignment.TopStart).padding(7.dp)
            .background(if (pic == null) Color.White.copy(alpha = .67f)
                else Color.White.copy(alpha = .93f), RoundedCornerShape(20.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp)) {
            Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold,
                color = Color(0xFF263248), maxLines = 1)
        }
        if (photo != null) {
            Text(photo.date.format(DateTimeFormatter.ofPattern("dd MMM yyyy",
                Locale("es","MX"))),
                modifier = Modifier.align(Alignment.BottomStart).padding(7.dp)
                    .background(Color.White.copy(alpha = .89f),
                        RoundedCornerShape(12.dp))
                    .padding(horizontal = 7.dp, vertical = 4.dp),
                fontSize = 9.sp, fontWeight = FontWeight.Medium,
                color = Color(0xFF283748))
        }
    }
}

@Composable
private fun EvoMetric(title: String, value: String, sub: String,
    icon: ImageVector, tint: Color, modifier: Modifier = Modifier) {
    val pal = MotusStyle.current
    EvoSurface(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Box(Modifier.size(27.dp).background(tint.copy(alpha = .13f),
                RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = tint, modifier = Modifier.size(17.dp))
            }
            Text(title, fontSize = 11.sp, color = pal.text.copy(alpha = .69f),
                maxLines = 1, modifier = Modifier.weight(1f))
        }
        Text(value, fontSize = 23.sp, fontWeight = FontWeight.Bold, color = pal.text,
            maxLines = 1)
        Text(sub, fontSize = 10.sp, color = pal.text.copy(alpha = .67f),
            maxLines = 2, lineHeight = 13.sp)
    }
}

@Composable
private fun EvoLineChart(series: List<Pair<String, Int>>, modifier: Modifier = Modifier,
    tint: Color = EvoBlue) {
    val pal = MotusStyle.current
    val maxValue = max(1, series.maxOfOrNull { it.second } ?: 0).toFloat()
    Column(modifier, verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Canvas(Modifier.fillMaxWidth().height(115.dp)) {
            for (i in 0..3) {
                val y = (i * size.height / 3f)
                drawLine(pal.text.copy(alpha = .085f),
                    Offset(0f,y),Offset(size.width,y), strokeWidth = 1.dp.toPx())
            }
            if (series.isNotEmpty()) {
                val pts = series.mapIndexed { i, item ->
                    Offset(
                        i.toFloat() / (series.size - 1).coerceAtLeast(1) * size.width,
                        size.height * (.91f - item.second/maxValue * .82f)
                    )
                }
                val area = Path().apply {
                    moveTo(pts.first().x,size.height)
                    lineTo(pts.first().x,pts.first().y)
                    pts.drop(1).forEach { lineTo(it.x,it.y) }
                    lineTo(pts.last().x,size.height)
                    close()
                }
                drawPath(area, Brush.verticalGradient(
                    listOf(tint.copy(alpha = .25f),tint.copy(alpha = .02f))))
                val path = Path().apply {
                    moveTo(pts.first().x,pts.first().y)
                    pts.drop(1).forEach { lineTo(it.x,it.y) }
                }
                drawPath(path, color = tint,
                    style = Stroke(width = 3.dp.toPx()))
                pts.forEach { drawCircle(tint, radius = 2.6.dp.toPx(), center = it) }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            series.forEach { (label, _) ->
                Text(label, fontSize = if (series.size > 8) 8.sp else 10.sp,
                    color = pal.text.copy(alpha = .62f), maxLines = 1)
            }
        }
    }
}

@Composable
private fun EvoBarChart(series: List<Pair<String, Int>>) {
    val pal = MotusStyle.current
    val top = max(1,series.maxOfOrNull { it.second } ?: 0).toFloat()
    Row(Modifier.fillMaxWidth().height(148.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        series.forEachIndexed { i, (label, value) ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(value.toString(), color = pal.text.copy(alpha = .65f),fontSize = 9.sp)
                Spacer(Modifier.height(4.dp))
                Box(Modifier.fillMaxWidth().height(110.dp),
                    contentAlignment = Alignment.BottomCenter) {
                    Box(Modifier.fillMaxWidth(.68f)
                        .fillMaxHeight(if(value == 0) .035f else (value/top).coerceAtLeast(.06f))
                        .clip(RoundedCornerShape(topStart = 8.dp,topEnd = 8.dp))
                        .background(Brush.verticalGradient(listOf(
                            if(i % 2 == 0) EvoBlue else EvoPink,
                            EvoViolet.copy(alpha = .65f)))))
                }
                Text(label, fontSize = 8.sp, color = pal.text.copy(alpha = .62f),
                    textAlign = TextAlign.Center, maxLines = 1)
            }
        }
    }
}

@Composable
private fun EvoMini(title: String, value: String, description: String,
    icon: ImageVector, tint: Color, modifier: Modifier = Modifier) {
    val pal = MotusStyle.current
    EvoSurface(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon,null,tint=tint,modifier=Modifier.size(20.dp))
            Spacer(Modifier.width(6.dp))
            Text(title, fontSize = 11.sp, color = pal.text.copy(alpha=.7f),
                maxLines = 1)
        }
        Text(value, fontSize = 20.sp,fontWeight=FontWeight.Bold,color=pal.text)
        Text(description,fontSize=10.sp,color=pal.text.copy(alpha=.65f),maxLines=2)
    }
}

@Composable
private fun EvoAchievementToken(item: MotusDisciplineMedal, modifier: Modifier = Modifier) {
    val pal = MotusStyle.current
    val colors = listOf(EvoPink,EvoBlue,EvoViolet,EvoOrange)
    val color = colors[item.tier % colors.size]
    val mark = when(item.tier) {
        0 -> Icons.Rounded.MilitaryTech
        1 -> Icons.Rounded.EmojiEvents
        2 -> Icons.Rounded.Stars
        else -> Icons.Rounded.WorkspacePremium
    }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(Modifier.size(49.dp).clip(CircleShape)
            .background(if(item.earned)
                Brush.linearGradient(listOf(color.copy(alpha=.82f),
                    Color(0xFFF9F1FD),EvoBlue.copy(alpha=.75f)))
                else Brush.linearGradient(listOf(
                    pal.text.copy(alpha=.08f),pal.text.copy(alpha=.035f)))),
            contentAlignment = Alignment.Center) {
            Icon(if(item.earned) mark else Icons.Rounded.Lock,
                contentDescription = if(item.earned) "Logro conseguido" else "Logro pendiente",
                tint = if(item.earned) Color.White
                    else pal.text.copy(alpha=.24f),
                modifier=Modifier.size(27.dp))
        }
        Text(item.title,color=pal.text.copy(alpha=if(item.earned) .92f else .46f),
            fontSize=9.sp,lineHeight=11.sp,textAlign=TextAlign.Center,
            maxLines=2,overflow=TextOverflow.Ellipsis)
    }
}

@Composable
private fun EvoSportAchievements(sport: MotusSport,
    medals: List<MotusDisciplineMedal>) {
    val pal = MotusStyle.current
    val accent = when(sport) {
        MotusSport.GYM -> EvoPink
        MotusSport.RUN -> EvoBlue
        MotusSport.WALK -> EvoGreen
        MotusSport.CYCLE -> EvoViolet
        MotusSport.SWIM -> EvoOrange
        else -> EvoBlue
    }
    var expanded by remember(sport.id) { mutableStateOf(false) }
    val obtained = medals.count { it.earned }
    Surface(
        onClick = { expanded = !expanded },
        shape = RoundedCornerShape(21.dp),
        color = if(pal.lightStatusIcons) Color.White else pal.middle,
        border = BorderStroke(1.dp,pal.text.copy(alpha=.08f))
    ) {
        Column(Modifier.fillMaxWidth().padding(11.dp),
            verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment=Alignment.CenterVertically) {
                Box(Modifier.size(44.dp)
                    .background(accent.copy(alpha=.13f),
                        RoundedCornerShape(14.dp)),
                    contentAlignment=Alignment.Center) {
                    Icon(MotusSportSymbol.forSport(sport),null,tint=accent,
                        modifier=Modifier.size(26.dp))
                }
                Spacer(Modifier.width(9.dp))
                Column(Modifier.weight(1f)) {
                    Text(sport.label, color=pal.text,
                        fontSize=14.sp,fontWeight=FontWeight.Bold)
                    Text("$obtained / 15 logros",
                        fontSize=10.sp,color=pal.text.copy(alpha=.62f))
                }
                medals.take(2).forEach {
                    Box(Modifier.width(48.dp)) { EvoAchievementToken(it) }
                }
                Icon(if(expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ChevronRight,
                    "Ver 15 logros",tint=pal.text.copy(alpha=.5f),
                    modifier=Modifier.size(22.dp))
            }
            if(expanded) {
                HorizontalDivider(color=accent.copy(alpha=.12f))
                Text("15 desafíos · ${medals.count { it.earned }} desbloqueados",
                    color=pal.text.copy(alpha=.67f),fontSize=11.sp)
                medals.chunked(3).forEach { row ->
                    Row(Modifier.fillMaxWidth(),
                        horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                        row.forEach { medal ->
                            Column(Modifier.weight(1f),
                                horizontalAlignment=Alignment.CenterHorizontally) {
                                EvoAchievementToken(medal)
                                Text(medal.requirement,
                                    color=pal.text.copy(alpha=.5f),
                                    fontSize=9.sp,maxLines=2,
                                    textAlign=TextAlign.Center)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Reference-inspired Evolution, fed entirely from existing private MOTUS records. */
@Composable
internal fun MotusEvolutionV2(
    profile: FitnessProfile,
    onGallery: () -> Unit,
    onHistory: () -> Unit,
    onAchievements: () -> Unit
) {
    val ctx = LocalContext.current
    val pal = MotusStyle.current
    val wide = LocalConfiguration.current.screenWidthDp >= 700
    val photos = remember { MotusProgressPhotos.all(ctx) }
    val first = photos.lastOrNull()
    val newest = photos.firstOrNull()
    val sessions = remember { MotusEvolutionHistory.sessions(ctx) }
    val medals = remember { MotusDisciplineAwards.all(ctx) }
    val stats = remember { MotusProfileStats.read(ctx) }
    var rangeMonths by remember { mutableIntStateOf(6) }
    var filterOpen by remember { mutableStateOf(false) }
    val monthData = remember(sessions,rangeMonths) {
        MotusEvolutionHistory.months(sessions, rangeMonths)
    }
    val weekData = remember(sessions) { MotusEvolutionHistory.weeks(sessions) }
    val adherence = remember(sessions,profile.daysPerWeek) {
        MotusEvolutionHistory.adherence(sessions,profile.daysPerWeek)
    }
    val trend = remember(sessions) { MotusEvolutionHistory.weekChange(sessions) }

    fun delta(older: Double?, newer: Double?, suffix:String): String =
        if(older != null && newer != null && first?.file?.name != newest?.file?.name)
            String.format(Locale.getDefault(),"%+.1f %s",newer-older,suffix)
        else "—"
    val weightDelta = delta(first?.weight,newest?.weight,"kg")
    val waistDelta = delta(first?.waist,newest?.waist,"cm")
    val sessionsByType = sessions.groupBy { it.sport }

    Column(
        modifier = Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(
                if(pal.lightStatusIcons) Color(0xFFFFF8FC) else pal.top,
                pal.top, pal.top)))
            .systemBarsPadding().verticalScroll(rememberScrollState())
            .padding(horizontal=if(wide) 28.dp else 17.dp)
            .padding(top=15.dp,bottom=155.dp),
        verticalArrangement=Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment=Alignment.CenterVertically,
            horizontalArrangement=Arrangement.spacedBy(10.dp)) {
            EvoProfileAvatar()
            Column(Modifier.weight(1f)) {
                Text("Evolución",color=pal.text,fontWeight=FontWeight.Bold,
                    fontSize=27.sp)
                Text("Tu progreso en perspectiva",
                    color=pal.text.copy(alpha=.64f),fontSize=12.sp)
            }
            Box {
                Surface(onClick={filterOpen=true},
                    shape=RoundedCornerShape(24.dp),
                    color=if(pal.lightStatusIcons) Color.White else pal.middle,
                    border=BorderStroke(1.dp,pal.text.copy(alpha=.09f))) {
                    Row(Modifier.padding(horizontal=9.dp,vertical=11.dp),
                        verticalAlignment=Alignment.CenterVertically,
                        horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.DateRange,null,tint=pal.text,
                            modifier=Modifier.size(16.dp))
                        Text("${rangeMonths} meses",fontSize=11.sp,color=pal.text)
                        Icon(Icons.Rounded.ExpandMore,null,tint=pal.text,
                            modifier=Modifier.size(15.dp))
                    }
                }
                DropdownMenu(expanded=filterOpen,
                    onDismissRequest={filterOpen=false}) {
                    listOf(3,6,12).forEach { months ->
                        DropdownMenuItem(text={Text("Últimos $months meses")},
                            onClick={rangeMonths=months;filterOpen=false})
                    }
                }
            }
        }

        EvoSurface(Modifier.fillMaxWidth()) {
            Row(verticalAlignment=Alignment.CenterVertically) {
                Text("Tu transformación en imágenes",color=pal.text,
                    fontSize=16.sp,fontWeight=FontWeight.Bold,
                    modifier=Modifier.weight(1f))
                TextButton(onClick=onGallery) {
                    Text("Galería",fontSize=12.sp,color=pal.action)
                    Icon(Icons.Rounded.ChevronRight,null,tint=pal.action,
                        modifier=Modifier.size(17.dp))
                }
            }
            Box(Modifier.fillMaxWidth()) {
                Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                    EvoProgressImage(first,Modifier.weight(1f).height(if(wide) 242.dp else 170.dp),
                        "Primera foto",onGallery)
                    EvoProgressImage(newest,Modifier.weight(1f).height(if(wide) 242.dp else 170.dp),
                        "Más actual",onGallery)
                }
                Box(Modifier.align(Alignment.Center)
                    .background(Brush.linearGradient(listOf(
                        Color(0xFFFAE1F9),Color(0xFFD6F5FF))),CircleShape)
                    .size(48.dp),contentAlignment=Alignment.Center) {
                    Icon(Icons.Rounded.CompareArrows,"Comparación",
                        tint=MotusSicily.Deep,modifier=Modifier.size(25.dp))
                }
            }
            if(first == null || first.file.name == newest?.file?.name) {
                Text("Añade al menos dos fotos para comparar tu evolución.",
                    fontSize=12.sp,color=pal.text.copy(alpha=.62f))
            } else {
                val days = java.time.temporal.ChronoUnit.DAYS.between(first.date,newest!!.date)
                Text("${days.coerceAtLeast(0)} días entre registros · Toca una foto para abrir la galería",
                    fontSize=11.sp,color=pal.text.copy(alpha=.63f))
            }
        }

        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            EvoMetric("Peso",weightDelta,
                if(weightDelta=="—") "Registra dos medidas" else "Cambio registrado",
                Icons.Rounded.MonitorWeight,EvoPink,Modifier.weight(1f))
            EvoMetric("Cintura",waistDelta,
                if(waistDelta=="—") "Registra dos medidas" else "Cambio registrado",
                Icons.Rounded.Straighten,EvoBlue,Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            EvoMetric("Sesiones",stats.sessions.toString(),"Entrenamientos totales",
                Icons.Rounded.FitnessCenter,EvoViolet,Modifier.weight(1f))
            EvoMetric("Constancia",adherence?.let { "$it%" } ?: "—",
                "Semanas con meta cumplida",Icons.Rounded.LocalFireDepartment,
                EvoOrange,Modifier.weight(1f))
        }

        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(9.dp)) {
            EvoSurface(Modifier.weight(1f)) {
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Icon(Icons.Rounded.ShowChart,null,tint=EvoViolet,
                        modifier=Modifier.size(19.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Tiempo de entrenamiento",fontSize=13.sp,
                        fontWeight=FontWeight.Bold,color=pal.text)
                }
                Text("Minutos por mes · registros reales",fontSize=10.sp,
                    color=pal.text.copy(alpha=.62f))
                if(monthData.any { it.second > 0 })
                    EvoLineChart(monthData,Modifier.fillMaxWidth(),EvoViolet)
                else Box(Modifier.height(130.dp).fillMaxWidth(),
                    contentAlignment=Alignment.Center) {
                    Text("Sin sesiones registradas en este periodo",
                        fontSize=11.sp,color=pal.text.copy(alpha=.6f),
                        textAlign=TextAlign.Center)
                }
            }
        }
        EvoSurface {
            Row(verticalAlignment=Alignment.CenterVertically) {
                Icon(Icons.Rounded.BarChart,null,tint=EvoBlue,
                    modifier=Modifier.size(22.dp))
                Spacer(Modifier.width(7.dp))
                Text("Sesiones por semana",color=pal.text,
                    fontSize=16.sp,fontWeight=FontWeight.Bold,
                    modifier=Modifier.weight(1f))
                if(trend!=null) Text(
                    (if(trend>=0) "+" else "")+"$trend%",
                    fontSize=12.sp,
                    color=if(trend>=0) EvoGreen else EvoOrange,
                    fontWeight=FontWeight.Bold)
            }
            Text("Últimas ocho semanas · 4 anteriores vs. 4 últimas",
                color=pal.text.copy(alpha=.62f),fontSize=11.sp)
            if(sessions.isEmpty()) {
                Box(Modifier.fillMaxWidth().height(90.dp),
                    contentAlignment=Alignment.Center) {
                    Text("Completa tu primer entrenamiento para ver esta gráfica.",
                        fontSize=12.sp,color=pal.text.copy(alpha=.62f),
                        textAlign=TextAlign.Center)
                }
            } else EvoBarChart(weekData)
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            EvoMini("Fuerza", "${sessionsByType[MotusSport.GYM]?.size ?: 0}",
                "Sesiones de gimnasio",Icons.Rounded.FitnessCenter,EvoPink,
                Modifier.weight(1f))
            EvoMini("Resistencia", "${sessions.sumOf { it.minutes }}",
                "Minutos registrados",Icons.Rounded.Favorite,EvoViolet,
                Modifier.weight(1f))
            EvoMini("Cardio", "${sessions.count {
                    it.sport in listOf(MotusSport.RUN,MotusSport.WALK,MotusSport.CYCLE,
                        MotusSport.SWIM,MotusSport.AEROBICS)
                }}", "Sesiones registradas",Icons.Rounded.DirectionsRun,
                EvoBlue,Modifier.weight(1f))
        }

        EvoSurface {
            Row(verticalAlignment=Alignment.CenterVertically) {
                Icon(Icons.Rounded.Star,null,tint=EvoOrange,
                    modifier=Modifier.size(26.dp))
                Spacer(Modifier.width(8.dp))
                Text("Logros",fontSize=24.sp,fontWeight=FontWeight.Bold,
                    color=pal.text,modifier=Modifier.weight(1f))
                TextButton(onClick=onAchievements) {
                    Text("Mis medallas",color=pal.action,fontSize=12.sp)
                    Icon(Icons.Rounded.ChevronRight,null,
                        tint=pal.action,modifier=Modifier.size(17.dp))
                }
            }
            Text("${medals.count{it.earned}} / ${medals.size} desafíos conseguidos",
                color=pal.text.copy(alpha=.66f),fontSize=12.sp)
            LinearProgressIndicator(progress = {
                if(medals.isEmpty()) 0f
                else medals.count { it.earned }.toFloat()/medals.size
            },modifier=Modifier.fillMaxWidth().height(7.dp)
                .clip(RoundedCornerShape(9.dp)),
                color=EvoPink,
                trackColor=EvoPink.copy(alpha=.12f))
        }
        // Sorted to mirror the approved visual reference, then the other
        // supported MOTUS disciplines. Every sport has all 15 milestones.
        val priority = listOf(MotusSport.GYM,MotusSport.RUN,
            MotusSport.WALK,MotusSport.CYCLE,MotusSport.SWIM)
        val ordered = priority + MotusSport.values().filterNot { it in priority }
        ordered.forEach { sport ->
            EvoSportAchievements(sport,medals.filter { it.sport == sport })
        }
        TextButton(onClick=onHistory,
            modifier=Modifier.align(Alignment.CenterHorizontally)) {
            Icon(Icons.Rounded.History,null,modifier=Modifier.size(17.dp))
            Spacer(Modifier.width(6.dp))
            Text("Ver historial de entrenamiento",color=pal.action)
        }
        Text("Los cambios físicos se calculan únicamente con las medidas que agregas a tus fotos. " +
            "Las gráficas muestran actividad registrada, no una valoración médica ni una medida de fuerza.",
            color=pal.text.copy(alpha=.60f),
            fontSize=11.sp,lineHeight=16.sp)
    }
}
