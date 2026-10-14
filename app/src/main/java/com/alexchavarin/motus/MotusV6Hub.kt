package com.alexchavarin.motus

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal val V6Ink = Color(0xFF172035)
internal val V6Blue = Color(0xFF009DDC)
internal val V6Lilac = Color(0xFFBC9BE9)
internal val V6Green = Color(0xFF57B97B)

/** Alpha 1 entry: real on-device routine and nutrition management. */
@Composable
internal fun MotusV6HubScreen(
    initialPage: String,
    onBack: () -> Unit,
    onUseRoutine: (MotusPersonalRoutine) -> Unit,
    onOpenAi: () -> Unit
) {
    val ctx = LocalContext.current
    val pal = MotusStyle.current
    var page by rememberSaveable(initialPage) {
        mutableStateOf(if (initialPage in listOf("routines","meals","groceries"))
            initialPage else "routines")
    }
    var editingRoutine by remember { mutableStateOf<MotusPersonalRoutine?>(null) }
    var editingMeal by remember { mutableStateOf<MotusPlannedMeal?>(null) }
    var editorMode by remember { mutableStateOf("") }
    var importKind by remember { mutableStateOf("routines") }
    var refresh by remember { mutableIntStateOf(0) }
    var pendingRoutineDelete by remember { mutableStateOf<MotusPersonalRoutine?>(null) }
    var pendingMealDelete by remember { mutableStateOf<MotusPlannedMeal?>(null) }

    fun back() {
        if (editorMode.isNotEmpty()) editorMode = "" else onBack()
    }
    BackHandler { back() }

    Column(
        Modifier.fillMaxSize().systemBarsPadding().imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 12.dp)
            .padding(bottom = 130.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { back() }) {
                Icon(Icons.Rounded.ArrowBack, "Volver", tint = pal.text)
            }
            Column(Modifier.weight(1f)) {
                Text("MOTUS 6.0", color = V6Blue,
                    fontSize = 11.sp, letterSpacing = 1.8.sp,
                    fontWeight = FontWeight.Bold)
                Text(when (editorMode) {
                    "routine" -> "Editar rutina"
                    "meal" -> "Editar comida"
                    "ai_import" -> "Importar con IA"
                    else -> "Tu espacio personal"
                }, color = pal.text, fontSize = 24.sp,
                    fontWeight = FontWeight.Bold)
            }
            Icon(Icons.Rounded.AutoAwesome,null,
                tint = V6Blue,modifier=Modifier.size(27.dp))
        }

        if (editorMode == "routine") {
            MotusV6RoutineEditor(
                initial = editingRoutine,
                onSave = { routine ->
                    if (MotusV6Store.saveRoutine(ctx, routine)) {
                        refresh++
                        editorMode = ""
                    }
                },
                onCancel = { editorMode = "" }
            )
        } else if (editorMode == "ai_import") {
            MotusV6DocumentImportScreen(
                kind = importKind,
                onCancel = { editorMode = "" },
                onConfigureAi = {
                    editorMode = ""
                    onOpenAi()
                },
                onSaveRoutines = { imported ->
                    val success = MotusV6Store.saveImportedRoutines(ctx, imported)
                    if (success) {
                        refresh++
                        page = "routines"
                        editorMode = ""
                    }
                    success
                },
                onSaveMeals = { imported ->
                    val success = MotusV6Store.saveImportedMeals(ctx, imported)
                    if (success) {
                        refresh++
                        page = "meals"
                        editorMode = ""
                    }
                    success
                }
            )
        } else if (editorMode == "meal") {
            MotusV6MealEditor(
                initial = editingMeal,
                onSave = { meal ->
                    if (MotusV6Store.saveMeal(ctx, meal)) {
                        refresh++
                        editorMode = ""
                    }
                },
                onCancel = { editorMode = "" }
            )
        } else {
            Box(Modifier.fillMaxWidth().background(
                Brush.linearGradient(listOf(
                    Color(0xFF11284A),
                    Color(0xFF23628A),
                    Color(0xFF493D70)
                )), RoundedCornerShape(26.dp)).padding(17.dp)) {
                Column(verticalArrangement=Arrangement.spacedBy(6.dp)) {
                    Text("TRAINING & NUTRITION",
                        color=Color.White.copy(alpha=.77f),
                        fontSize=10.sp,letterSpacing=2.sp,
                        fontWeight=FontWeight.Bold)
                    Text("Tu bienestar, a tu manera.",
                        color=Color.White,fontSize=20.sp,fontWeight=FontWeight.Bold)
                    Text("Rutinas, alimentación y compras. Todo se guarda " +
                        "en tu teléfono y funciona sin internet.",
                        color=Color.White.copy(alpha=.88f),
                        fontSize=12.sp,lineHeight=17.sp)
                }
            }
            Row(Modifier.fillMaxWidth(),
                horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                listOf(
                    Triple("routines","Rutinas",Icons.Rounded.FitnessCenter),
                    Triple("meals","Dieta",Icons.Rounded.Restaurant),
                    Triple("groceries","Compras",Icons.Rounded.ShoppingBasket)
                ).forEach { (name,label,icon) ->
                    Surface(
                        onClick={page=name},
                        modifier=Modifier.weight(1f).height(44.dp),
                        color=if(page==name)V6Ink else pal.middle,
                        shape=RoundedCornerShape(15.dp),
                        border=BorderStroke(1.dp,pal.text.copy(alpha=.13f))) {
                        Row(verticalAlignment=Alignment.CenterVertically,
                            horizontalArrangement=Arrangement.Center) {
                            Icon(icon,null,modifier=Modifier.size(17.dp),
                                tint=if(page==name)Color.White else pal.text)
                            Spacer(Modifier.width(5.dp))
                            Text(label,fontSize=12.sp,fontWeight=FontWeight.Bold,
                                color=if(page==name)Color.White else pal.text)
                        }
                    }
                }
            }
            when (page) {
                "routines" -> {
                    Button(onClick = {
                        importKind = "routines"
                        editorMode = "ai_import"
                    }, modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                        shape = RoundedCornerShape(17.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MotusVisual.Insight
                        )) {
                        Icon(Icons.Rounded.DocumentScanner, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Importar rutina desde PDF o imagen con IA")
                    }
                    MotusV6RoutineLibrary(
                        items = remember(refresh) { MotusV6Store.routines(ctx) },
                        onNew = { editingRoutine=null; editorMode="routine" },
                        onEdit = { editingRoutine=it; editorMode="routine" },
                        onUse = onUseRoutine,
                        onDelete = { pendingRoutineDelete=it },
                        onOpenAi=onOpenAi
                    )
                }
                "meals" -> {
                    Button(onClick = {
                        importKind = "meals"
                        editorMode = "ai_import"
                    }, modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                        shape = RoundedCornerShape(17.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MotusVisual.Insight
                        )) {
                        Icon(Icons.Rounded.DocumentScanner, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Importar dieta desde PDF o imagen con IA")
                    }
                    MotusV6MealsLibrary(
                        items=remember(refresh) { MotusV6Store.meals(ctx) },
                        onNew={ editingMeal=null; editorMode="meal" },
                        onEdit={ editingMeal=it; editorMode="meal" },
                        onDelete={ pendingMealDelete=it },
                        onImported={ refresh++ }, onOpenAi=onOpenAi
                    )
                }
                "groceries" -> MotusV6ShoppingList(refresh)
            }
        }
    }

    pendingRoutineDelete?.let { item ->
        AlertDialog(onDismissRequest={pendingRoutineDelete=null},
            title={Text("Eliminar rutina")},
            text={Text("¿Eliminar "+item.title+" de Mis rutinas?")},
            confirmButton={
                TextButton(onClick={
                    MotusV6Store.removeRoutine(ctx,item.key)
                    refresh++
                    pendingRoutineDelete=null
                }) {Text("Eliminar",color=MotusVisual.Destructive)}
            },
            dismissButton={
                TextButton(onClick={pendingRoutineDelete=null}) {Text("Cancelar")}
            })
    }
    pendingMealDelete?.let { item ->
        AlertDialog(onDismissRequest={pendingMealDelete=null},
            title={Text("Eliminar comida")},
            text={Text("¿Eliminar "+item.title+" de tu dieta?")},
            confirmButton={
                TextButton(onClick={
                    MotusV6Store.removeMeal(ctx,item.key)
                    refresh++
                    pendingMealDelete=null
                }) {Text("Eliminar",color=MotusVisual.Destructive)}
            },
            dismissButton={
                TextButton(onClick={pendingMealDelete=null}) {Text("Cancelar")}
            })
    }
}

@Composable
internal fun V6InfoCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String, subtitle: String
) {
    val pal=MotusStyle.current
    Surface(color=pal.middle,shape=RoundedCornerShape(22.dp),
        border=BorderStroke(1.dp,pal.text.copy(alpha=.12f))) {
        Row(Modifier.fillMaxWidth().padding(15.dp),
            verticalAlignment=Alignment.CenterVertically) {
            Icon(icon,null,tint=V6Blue,modifier=Modifier.size(29.dp))
            Spacer(Modifier.width(12.dp))
            Column {
                Text(title,color=pal.text,fontWeight=FontWeight.Bold)
                Text(subtitle,color=pal.text.copy(alpha=.72f),
                    fontSize=12.sp,lineHeight=17.sp)
            }
        }
    }
}
