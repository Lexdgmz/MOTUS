package com.alexchavarin.motus

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

/** Explicitly reviewed PDF/image import. No save operation before user confirmation. */
@Composable
internal fun MotusV6DocumentImportScreen(
    kind: String,
    onCancel: () -> Unit,
    onSaveRoutines: (List<MotusPersonalRoutine>) -> Boolean,
    onSaveMeals: (List<MotusPlannedMeal>) -> Boolean,
    onConfigureAi: () -> Unit
) {
    val ctx = LocalContext.current
    val pal = MotusStyle.current
    val scope = rememberCoroutineScope()
    val isRoutine = kind == "routines"
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var name by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var analysisStatus by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var analyzed by remember { mutableStateOf(false) }
    val routines = remember { mutableStateListOf<MotusPersonalRoutine>() }
    val meals = remember { mutableStateListOf<MotusPlannedMeal>() }
    var expandedRoutine by remember { mutableIntStateOf(0) }
    var expandedMeal by remember { mutableIntStateOf(0) }
    var expandedExercise by remember { mutableIntStateOf(-1) }
    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            selectedUri = uri
            name = MotusV6DocumentAi.selectedFileName(ctx, uri)
            error = ""; notes = ""; analyzed = false
            routines.clear(); meals.clear()
        }
    }
    val geminiReady = MotusAiPreferences.choice(ctx) == MotusAiChoice.GEMINI &&
        MotusAiPreferences.ready(ctx)
    val ready = !isRoutine || geminiReady

    Text(if (isRoutine) "Importar rutina del coach" else "Importar plan de alimentación",
        color = pal.text, fontWeight = FontWeight.Bold, fontSize = 21.sp)
    Text(if (isRoutine)
        "Selecciona un PDF o una fotografía. Gemini convertirá el contenido " +
            "en datos editables. Nada se guarda sin tu confirmación."
        else "MOTUS leerá primero el PDF o fotografía en tu teléfono, sin internet. " +
            "Gemini solo será una alternativa cuando haga falta. Revisa antes de guardar.",
        color = pal.text.copy(alpha = .72f), fontSize = 12.sp)
    Surface(color = pal.middle, shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, pal.text.copy(alpha = .12f))) {
        Column(Modifier.fillMaxWidth().padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Shield, null,
                    tint = if (ready) MotusVisual.Ready else MotusVisual.Caution)
                Spacer(Modifier.width(9.dp))
                Column(Modifier.weight(1f)) {
                    Text(if (isRoutine)
                        "Proveedor: " + MotusAiPreferences.choice(ctx).title
                        else "Lector local · Gemini opcional",
                        color = pal.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text(if (ready) {
                        if (isRoutine) "Listo para analizar el archivo seleccionado."
                        else "PDF y fotos compatibles, incluso si Gemini está ocupado."
                    } else MotusV6DocumentAi.availabilityMessage(ctx),
                        color = pal.text.copy(alpha = .72f), fontSize = 11.sp)
                }
            }
            if (!ready) {
                OutlinedButton(onClick = onConfigureAi,
                    modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Settings, null,
                        modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Configurar Gemini en MotusAI")
                }
            }
            Text(if (isRoutine)
                "El documento se enviará a Gemini usando tu clave."
                else if (geminiReady)
                    "Se intentará leer localmente. Solo si falla el reconocimiento " +
                        "se consultará Gemini con tu clave. No se almacena el archivo."
                else "Lectura local sin clave. Si no se reconoce el formato " +
                        "se mostrará un error y podrás configurar Gemini.",
                color = pal.text.copy(alpha = .70f), fontSize = 11.sp)
            OutlinedButton(
                onClick = { picker.launch(arrayOf("application/pdf", "image/*")) },
                enabled = !busy, modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.FileOpen, null, modifier = Modifier.size(19.dp))
                Spacer(Modifier.width(7.dp))
                Text(if (name.isBlank()) "Elegir PDF o imagen" else "Cambiar archivo")
            }
            if (name.isNotBlank()) {
                Text("Archivo: " + name, color = pal.text, fontSize = 12.sp)
            }
            Button(onClick = {
                val uri = selectedUri ?: return@Button
                busy = true; error = ""; analyzed = false; notes = ""
                analysisStatus = if (isRoutine) "Consultando a Gemini…"
                    else "Leyendo el documento…"
                routines.clear(); meals.clear()
                scope.launch {
                    try {
                        val result = MotusV6DocumentAi.interpret(ctx, uri, kind) { status ->
                            analysisStatus = status
                        }
                        routines.addAll(result.routines)
                        meals.addAll(result.meals)
                        notes = result.notes
                        expandedRoutine = 0
                        expandedMeal = 0
                        expandedExercise = -1
                        analyzed = true
                    } catch (e: Exception) {
                        error = e.message ?: "No fue posible analizar el archivo."
                    } finally {
                        busy = false
                    }
                }
            }, enabled = ready && selectedUri != null && !busy,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                shape = RoundedCornerShape(17.dp),
                colors = ButtonDefaults.buttonColors(containerColor = V6Blue)) {
                if (busy) {
                    CircularProgressIndicator(Modifier.size(19.dp),
                        strokeWidth = 2.dp,
                        color = androidx.compose.ui.graphics.Color.White)
                } else {
                    Icon(Icons.Rounded.AutoAwesome, null,
                        modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(8.dp))
                Text(if (busy) analysisStatus
                    else if (error.isNotBlank()) "Reintentar análisis"
                    else if (isRoutine) "Analizar con IA"
                    else "Analizar mi dieta",
                    fontSize = if (busy) 12.sp else 14.sp)
            }
        }
    }

    if (error.isNotBlank()) {
        Text(error, color = MotusVisual.Destructive, fontSize = 12.sp)
    }
    if (analyzed) {
        HorizontalDivider(color = pal.text.copy(alpha = .12f))
        Text("REVISA ANTES DE GUARDAR", color = V6Blue,
            letterSpacing = 1.sp, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        Text(
            if (isRoutine) "Se reconocieron " + routines.size +
                " rutinas. Corrige días, ejercicios y tiempos."
            else "Se reconocieron " + meals.size +
                " alternativas. Revisa cantidades y opciones sin día fijo.",
            color = pal.text.copy(alpha = .76f), fontSize = 12.sp)
        if (notes.isNotBlank()) {
            Surface(color = MotusVisual.AuroraLilac.copy(alpha = .34f),
                shape = RoundedCornerShape(14.dp)) {
                Text(notes, Modifier.padding(12.dp), color = pal.text,
                    fontSize = 12.sp)
            }
        }
        if (isRoutine) {
            routines.toList().forEachIndexed { index, entry ->
                Surface(color = pal.middle, shape = RoundedCornerShape(19.dp),
                    border = BorderStroke(1.dp, pal.text.copy(alpha = .13f))) {
                    Column(Modifier.fillMaxWidth().padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(entry.day + " · " + entry.title,
                                modifier = Modifier.weight(1f), fontSize = 14.sp,
                                color = pal.text, fontWeight = FontWeight.Bold)
                            IconButton(onClick = {
                                expandedRoutine = if (expandedRoutine == index) -1 else index
                            }) {
                                Icon(if (expandedRoutine == index)
                                    Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = "Expandir rutina", tint = pal.text)
                            }
                            IconButton(onClick = {
                                routines.removeAt(index); expandedRoutine = -1
                            }) {
                                Icon(Icons.Rounded.Close, "Descartar rutina",
                                    tint = MotusVisual.Destructive)
                            }
                        }
                        if (expandedRoutine == index) {
                            OutlinedTextField(entry.title,
                                { routines[index] = entry.copy(title = it.take(80)) },
                                label = { Text("Nombre") }, singleLine = true,
                                modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(entry.coach,
                                { routines[index] =
                                    routines[index].copy(coach = it.take(80)) },
                                label = { Text("Coach") }, singleLine = true,
                                modifier = Modifier.fillMaxWidth())
                            Row(Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                (listOf("Cualquier día") + MotusV6Store.dayLabels).forEach { day ->
                                    FilterChip(selected = entry.day == day,
                                        onClick = {
                                            routines[index] =
                                                routines[index].copy(day = day)
                                        },
                                        label = { Text(day, fontSize = 10.sp) })
                                }
                            }
                            entry.exercises.toList().forEachIndexed { pos, exercise ->
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text((pos + 1).toString() + ". " +
                                            exercise.title + " · " + exercise.sets +
                                            " × " + exercise.reps,
                                            color = pal.text, fontSize = 12.sp,
                                            modifier = Modifier.weight(1f))
                                        IconButton(onClick = {
                                            expandedExercise = if (expandedExercise == pos)
                                                -1 else pos
                                        }) {
                                            Icon(Icons.Rounded.Edit, "Editar ejercicio",
                                                tint = V6Blue, modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = {
                                            val next = entry.exercises.toMutableList()
                                            next.removeAt(pos)
                                            if (next.isEmpty()) routines.removeAt(index)
                                            else routines[index] =
                                                routines[index].copy(exercises = next)
                                        }) {
                                            Icon(Icons.Rounded.Close, "Quitar ejercicio",
                                                modifier = Modifier.size(18.dp),
                                                tint = MotusVisual.Destructive)
                                        }
                                    }
                                    if (expandedExercise == pos) {
                                        fun update(ex: WorkoutExercise) {
                                            val r = routines.getOrNull(index) ?: return
                                            if (pos !in r.exercises.indices) return
                                            val list = r.exercises.toMutableList()
                                            list[pos] = ex
                                            routines[index] = r.copy(exercises = list)
                                        }
                                        OutlinedTextField(exercise.id,
                                            { update(exercise.copy(id = it.take(90))) },
                                            label = { Text("Ejercicio") },
                                            singleLine = true, modifier = Modifier.fillMaxWidth())
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            OutlinedTextField(exercise.sets.toString(),
                                                { value -> value.toIntOrNull()
                                                    ?.takeIf { n -> n in 1..8 }
                                                    ?.let { n ->
                                                        update(exercise.copy(sets = n)) }
                                                }, modifier = Modifier.weight(1f),
                                                label = { Text("Series") },
                                                keyboardOptions = KeyboardOptions(
                                                    keyboardType = KeyboardType.Number))
                                            OutlinedTextField(exercise.reps,
                                                { update(exercise.copy(reps = it.take(40))) },
                                                modifier = Modifier.weight(1f),
                                                label = { Text("Reps") })
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            OutlinedTextField(exercise.workSec.toString(),
                                                { value -> value.toIntOrNull()
                                                    ?.takeIf { n -> n in 15..7200 }
                                                    ?.let { n ->
                                                        update(exercise.copy(workSec = n)) }
                                                }, modifier = Modifier.weight(1f),
                                                label = { Text("Trabajo (s)") },
                                                keyboardOptions = KeyboardOptions(
                                                    keyboardType = KeyboardType.Number))
                                            OutlinedTextField(exercise.restSec.toString(),
                                                { value -> value.toIntOrNull()
                                                    ?.takeIf { n -> n in 15..900 }
                                                    ?.let { n ->
                                                        update(exercise.copy(restSec = n)) }
                                                }, modifier = Modifier.weight(1f),
                                                label = { Text("Descanso (s)") },
                                                keyboardOptions = KeyboardOptions(
                                                    keyboardType = KeyboardType.Number))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            meals.toList().forEachIndexed { index, entry ->
                Surface(color = pal.middle, shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, pal.text.copy(alpha = .12f))) {
                    Column(Modifier.fillMaxWidth().padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text((if (entry.day == -1) "Sin día fijo"
                                    else MotusV6Store.dayLabels[entry.day]) +
                                    " · " + entry.category, color = MotusVisual.Nutrition,
                                    fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text(entry.title, color = pal.text,
                                    fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            }
                            IconButton(onClick = {
                                expandedMeal = if (expandedMeal == index) -1 else index
                            }) {
                                Icon(if (expandedMeal == index)
                                    Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    "Editar comida", tint = pal.text)
                            }
                            IconButton(onClick = { meals.removeAt(index) }) {
                                Icon(Icons.Rounded.Close, "Descartar comida",
                                    tint = MotusVisual.Destructive)
                            }
                        }
                        if (expandedMeal == index) {
                            Row(Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                FilterChip(selected = entry.day == -1,
                                    onClick = { meals[index] =
                                        meals[index].copy(day = -1) },
                                    label = { Text("Sin día fijo", fontSize = 10.sp) })
                                MotusV6Store.dayLabels.forEachIndexed { dayIndex, label ->
                                    FilterChip(selected = entry.day == dayIndex,
                                        onClick = {
                                            meals[index] = meals[index].copy(day = dayIndex)
                                        }, label = { Text(label, fontSize = 10.sp) })
                                }
                            }
                            Row(Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                MotusV6Store.mealLabels.forEach { label ->
                                    FilterChip(selected = entry.category == label,
                                        onClick = {
                                            meals[index] = meals[index].copy(category = label)
                                        }, label = { Text(label, fontSize = 10.sp) })
                                }
                            }
                            OutlinedTextField(entry.title,
                                { meals[index] = meals[index].copy(title = it.take(100)) },
                                label = { Text("Opción o plato") },
                                modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(entry.ingredients,
                                { meals[index] =
                                    meals[index].copy(ingredients = it.take(3000)) },
                                label = { Text("Ingredientes y cantidades") },
                                modifier = Modifier.fillMaxWidth(), minLines = 3, maxLines = 7)
                        }
                    }
                }
            }
        }
        val valid = if (isRoutine) routines.isNotEmpty() &&
            routines.all { it.title.isNotBlank() && it.exercises.isNotEmpty() &&
                it.exercises.all { ex -> ex.id.isNotBlank() && ex.reps.isNotBlank() } }
        else meals.isNotEmpty() && meals.all { it.title.isNotBlank() }
        Button(onClick = {
            val success = if (isRoutine) onSaveRoutines(routines.toList())
                else onSaveMeals(meals.toList())
            if (!success) error = "No se pudieron guardar todos los datos."
        }, enabled = valid && !busy,
            modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
            shape = RoundedCornerShape(19.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MotusVisual.Ready)) {
            Icon(Icons.Rounded.CheckCircle, null)
            Spacer(Modifier.width(7.dp))
            Text("Guardar " + (if (isRoutine) routines.size else meals.size) +
                (if (isRoutine) " rutinas en mi perfil" else " comidas en mi dieta"),
                fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
    }
    TextButton(onClick = onCancel, modifier = Modifier.fillMaxWidth(), enabled = !busy) {
        Text("Volver sin guardar", color = pal.text)
    }
}
