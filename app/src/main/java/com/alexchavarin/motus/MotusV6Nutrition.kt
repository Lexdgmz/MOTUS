package com.alexchavarin.motus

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.UUID

@Composable
internal fun MotusV6MealsLibrary(
    items: List<MotusPlannedMeal>,
    onNew: () -> Unit,
    onEdit: (MotusPlannedMeal) -> Unit,
    onDelete: (MotusPlannedMeal) -> Unit,
    onImported: () -> Unit,
    onOpenAi: () -> Unit
) {
    val ctx=LocalContext.current
    val pal=MotusStyle.current
    var selectedDay by remember { mutableIntStateOf(0) }
    var pasted by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    val picker=rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if(uri!=null) runCatching {
            ctx.contentResolver.openInputStream(uri)?.bufferedReader()
                ?.use { reader ->
                    val buffer=CharArray(30000)
                    val count=reader.read(buffer)
                    if(count<=0)"" else String(buffer,0,count)
                } ?: error("No se pudo abrir el documento.")
        }.onSuccess {
            pasted=it
            status="Texto cargado. Confirma antes de guardarlo."
        }.onFailure { status=it.message ?: "Error al leer el documento." }
    }

    Text("Mi alimentación",color=pal.text,
        fontSize=22.sp,fontWeight=FontWeight.Bold)
    Text("Plan semanal privado y editable. Puedes seguir el de tu " +
        "nutriólogo o construir el tuyo.",color=pal.text.copy(alpha=.72f),
        fontSize=13.sp)
    Button(onClick=onNew,modifier=Modifier.fillMaxWidth().heightIn(min=54.dp),
        shape=RoundedCornerShape(19.dp),
        colors=ButtonDefaults.buttonColors(containerColor=MotusVisual.Nutrition)) {
        Icon(Icons.Rounded.Add,null)
        Spacer(Modifier.width(7.dp))
        Text("Añadir comida a mi dieta",fontWeight=FontWeight.Bold)
    }
    Row(Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement=Arrangement.spacedBy(6.dp)) {
        MotusV6Store.dayLabels.forEachIndexed { i,day ->
            FilterChip(selected=selectedDay==i,
                onClick={selectedDay=i},label={Text(day,fontSize=11.sp)})
        }
    }
    val dayMeals=items.filter { it.day == selectedDay || it.day == -1 }
    if(dayMeals.isEmpty()) V6InfoCard(
        Icons.Rounded.RestaurantMenu,
        "Todavía no hay comidas para "+MotusV6Store.dayLabels[selectedDay],
        "Añade alimentos, porciones e ingredientes para generar tu lista."
    )
    if (dayMeals.any { it.day == -1 }) {
        Text("Opciones de tu nutriólogo sin día asignado. " +
            "Las alternativas son para elegir, no para comer juntas. " +
            "Para añadir una a Compras, edítala y asígnale un día.",
            color = pal.text.copy(alpha = .72f), fontSize = 11.sp,
            lineHeight = 16.sp)
    }
    dayMeals.forEach { meal ->
        Surface(color=pal.middle,shape=RoundedCornerShape(20.dp),
            border=BorderStroke(1.dp,pal.text.copy(alpha=.10f))) {
            Column(Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Restaurant,null,tint=MotusVisual.Nutrition,
                        modifier=Modifier.size(26.dp))
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text((if (meal.day == -1) "SIN DÍA FIJO · " else "") +
                            meal.category.uppercase(),fontSize=10.sp,
                            color=MotusVisual.Nutrition,
                            fontWeight=FontWeight.SemiBold)
                        Text(meal.title,fontSize=16.sp,
                            color=pal.text,fontWeight=FontWeight.Bold)
                    }
                    IconButton(onClick={onEdit(meal)}) {
                        Icon(Icons.Rounded.Edit,"Editar",tint=pal.text)
                    }
                    IconButton(onClick={onDelete(meal)}) {
                        Icon(Icons.Rounded.DeleteOutline,"Eliminar",
                            tint=MotusVisual.Destructive)
                    }
                }
                if(meal.ingredients.isNotBlank()) Text(
                    meal.ingredients.replace("\n"," · ").take(220),
                    color=pal.text.copy(alpha=.68f),fontSize=12.sp)
            }
        }
    }

    HorizontalDivider(color=pal.text.copy(alpha=.13f))
    Text("Importar dieta en texto",color=pal.text,
        fontSize=17.sp,fontWeight=FontWeight.Bold)
    Text("Cada línea: Día | Tipo de comida | Plato | Ingredientes. " +
        "Ejemplo: Lunes | Desayuno | Avena con leche | Avena: 80 g, Leche: 250 ml",
        color=pal.text.copy(alpha=.69f),fontSize=12.sp)
    OutlinedTextField(pasted,{pasted=it.take(30000)},
        label={Text("Pega tu plan semanal")},
        modifier=Modifier.fillMaxWidth(),minLines=3,maxLines=7)
    Row(horizontalArrangement=Arrangement.spacedBy(7.dp)) {
        OutlinedButton(onClick={picker.launch("text/plain")},
            modifier=Modifier.weight(1f)) {
            Icon(Icons.Rounded.FileOpen,null,modifier=Modifier.size(17.dp))
            Spacer(Modifier.width(4.dp))
            Text("Abrir .txt",fontSize=11.sp)
        }
        Button(onClick={
            val converted=MotusV6Store.importMealText(pasted)
            if(converted.isEmpty()) {
                status="No se detectaron líneas válidas con los separadores |."
            } else {
                var saved=0
                converted.forEach { entry ->
                    if(MotusV6Store.saveMeal(ctx,entry)) saved++
                }
                pasted=""
                onImported()
                status="Se guardaron "+saved+" comidas. Revisa los datos importados."
            }
        },modifier=Modifier.weight(1f),
            colors=ButtonDefaults.buttonColors(containerColor=V6Blue)) {
            Text("Importar dieta",fontSize=11.sp)
        }
    }
    if(status.isNotBlank()) Text(status,color=MotusVisual.Insight,fontSize=12.sp)
    TextButton(onClick=onOpenAi,modifier=Modifier.fillMaxWidth()) {
        Icon(Icons.Rounded.AutoAwesome,null,tint=V6Blue)
        Spacer(Modifier.width(7.dp))
        Text("Configurar MotusAI",color=V6Blue)
    }
    Text("También puedes importar PDFs con texto e imágenes mediante " +
        "lectura local, sin consumir Gemini. Los planes sin días se guardan " +
        "como alternativas que puedes asignar después.",
        color=pal.text.copy(alpha=.65f),fontSize=11.sp)
}

@Composable
internal fun MotusV6MealEditor(
    initial: MotusPlannedMeal?,
    onSave: (MotusPlannedMeal) -> Unit,
    onCancel: () -> Unit
) {
    val pal=MotusStyle.current
    var day by remember(initial?.key) { mutableIntStateOf(initial?.day ?: 0) }
    var category by remember(initial?.key) {
        mutableStateOf(initial?.category ?: "Desayuno")
    }
    var title by remember(initial?.key) { mutableStateOf(initial?.title.orEmpty()) }
    var ingredients by remember(initial?.key) {
        mutableStateOf(initial?.ingredients.orEmpty())
    }
    var error by remember { mutableStateOf("") }
    Text("Planificar una comida",color=pal.text,
        fontSize=20.sp,fontWeight=FontWeight.Bold)
    Text("Día",color=pal.text,fontSize=13.sp)
    Row(Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement=Arrangement.spacedBy(6.dp)) {
        FilterChip(selected=day == -1, onClick={day = -1},
            label={Text("Sin día fijo", fontSize=11.sp)})
        MotusV6Store.dayLabels.forEachIndexed { i,label ->
            FilterChip(selected=day==i,onClick={day=i},
                label={Text(label,fontSize=11.sp)})
        }
    }
    Text("Momento del día",color=pal.text,fontSize=13.sp)
    Row(Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement=Arrangement.spacedBy(6.dp)) {
        MotusV6Store.mealLabels.forEach { label ->
            FilterChip(selected=category==label,
                onClick={category=label},label={Text(label,fontSize=11.sp)})
        }
    }
    OutlinedTextField(value=title,onValueChange={title=it.take(100)},
        label={Text("Nombre de la comida")},
        placeholder={Text("Ej. Pollo con arroz y verduras")},
        modifier=Modifier.fillMaxWidth(),singleLine=true)
    Text("Ingredientes para la lista de compras",
        color=pal.text,fontSize=16.sp,fontWeight=FontWeight.Bold)
    Text("Escribe un ingrediente por línea. " +
        "Usa el formato Nombre: cantidad unidad. " +
        "Ej.: Pechuga de pollo: 180 g",
        color=pal.text.copy(alpha=.73f),fontSize=12.sp)
    OutlinedTextField(
        value=ingredients,onValueChange={ingredients=it.take(3000)},
        label={Text("Ingredientes y cantidades")},
        modifier=Modifier.fillMaxWidth(),minLines=4,maxLines=8)
    if(error.isNotBlank()) Text(error,color=MotusVisual.Destructive,fontSize=12.sp)
    Button(onClick={
        if(title.isBlank()) error="Escribe el nombre de tu comida."
        else onSave(MotusPlannedMeal(
            key=initial?.key ?: UUID.randomUUID().toString(),
            day=day,category=category,title=title.trim(),
            ingredients=ingredients.trim(),
            option = if (day >= 0) 0 else (initial?.option ?: 0)
        ))
    },modifier=Modifier.fillMaxWidth().heightIn(min=55.dp),
        colors=ButtonDefaults.buttonColors(containerColor=MotusVisual.Nutrition),
        shape=RoundedCornerShape(19.dp)) {
        Icon(Icons.Rounded.CheckCircle,null)
        Spacer(Modifier.width(8.dp))
        Text("Guardar en mi dieta",fontWeight=FontWeight.Bold)
    }
    TextButton(onClick=onCancel,modifier=Modifier.fillMaxWidth()) {
        Text("Cancelar",color=pal.text)
    }
}

@Composable
internal fun MotusV6ShoppingList(refresh: Int) {
    val ctx=LocalContext.current
    val pal=MotusStyle.current
    val clipboard=LocalClipboardManager.current
    var changed by remember { mutableIntStateOf(0) }
    val all=remember(refresh) { MotusV6Store.groceries(ctx) }
    val boughtCount=changed.let { all.count { MotusV6Store.isBought(ctx,it.key) } }
    Text("Compras semanales",color=pal.text,
        fontSize=22.sp,fontWeight=FontWeight.Bold)
    Text("Solo se suman comidas asignadas a un día. " +
        "Las opciones alternativas sin programar se excluyen " +
        "para no duplicar alimentos. Las casillas se reinician cada semana.",
        color=pal.text.copy(alpha=.71f),fontSize=13.sp)
    if(all.isEmpty()) V6InfoCard(
        Icons.Rounded.ShoppingBasket,
        "Tu lista está vacía",
        "Añade comidas con ingredientes en Mi dieta para crearla."
    )
    if(all.isNotEmpty()) {
        Text(boughtCount.toString()+" de "+all.size+
            " artículos marcados",color=pal.text.copy(alpha=.71f),fontSize=12.sp)
        LinearProgressIndicator(
            progress = { boughtCount.toFloat()/all.size },
            color = MotusVisual.Nutrition,
            modifier=Modifier.fillMaxWidth())
        all.forEach { grocery ->
            val checked=changed.let { MotusV6Store.isBought(ctx,grocery.key) }
            Surface(color=pal.middle,shape=RoundedCornerShape(17.dp),
                border=BorderStroke(1.dp,pal.text.copy(alpha=.10f))) {
                Row(Modifier.fillMaxWidth().padding(11.dp),
                    verticalAlignment=Alignment.CenterVertically) {
                    Checkbox(checked=checked,onCheckedChange={
                        MotusV6Store.setBought(ctx,grocery.key,it)
                        changed++
                    })
                    Spacer(Modifier.width(7.dp))
                    Column(Modifier.weight(1f)) {
                        Text(grocery.name,color=pal.text,
                            fontWeight=FontWeight.Medium)
                        Text(grocery.amountLabel,color=pal.text.copy(alpha=.65f),
                            fontSize=12.sp)
                    }
                }
            }
        }
        OutlinedButton(onClick={
            clipboard.setText(AnnotatedString(
                all.joinToString("\n") { grocery ->
                    (if(MotusV6Store.isBought(ctx,grocery.key))"✓ " else "□ ") +
                        grocery.name+" — "+grocery.amountLabel
                }
            ))
        },modifier=Modifier.fillMaxWidth(),
            shape=RoundedCornerShape(18.dp)) {
            Icon(Icons.Rounded.ContentCopy,null)
            Spacer(Modifier.width(8.dp))
            Text("Copiar lista para compartir")
        }
    }
    Text("Las cantidades no reconocidas aparecen como " +
        "«Cantidad por definir»; MOTUS no supone porciones.",
        color=pal.text.copy(alpha=.65f),fontSize=11.sp)
}
