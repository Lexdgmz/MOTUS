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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.UUID

@Composable
internal fun MotusV6RoutineLibrary(
    items: List<MotusPersonalRoutine>,
    onNew: () -> Unit,
    onEdit: (MotusPersonalRoutine) -> Unit,
    onUse: (MotusPersonalRoutine) -> Unit,
    onDelete: (MotusPersonalRoutine) -> Unit,
    onOpenAi: () -> Unit
) {
    val pal=MotusStyle.current
    Text("Mis propias rutinas",color=pal.text,
        fontWeight=FontWeight.Bold,fontSize=22.sp)
    Text("Crea una rutina o importa la tabla que te entregue tu coach.",
        color=pal.text.copy(alpha=.72f),fontSize=13.sp)
    Button(onClick=onNew,modifier=Modifier.fillMaxWidth().heightIn(min=53.dp),
        shape=RoundedCornerShape(19.dp),
        colors=ButtonDefaults.buttonColors(containerColor=V6Blue)) {
        Icon(Icons.Rounded.Add,null)
        Spacer(Modifier.width(7.dp))
        Text("Crear o importar rutina",fontWeight=FontWeight.Bold)
    }
    if (items.isEmpty()) V6InfoCard(
        Icons.Rounded.FitnessCenter,
        "Tu biblioteca está vacía",
        "Añade tus ejercicios y guárdalos para usarlos en futuras sesiones."
    )
    items.forEach { routine ->
        Surface(color=pal.middle,shape=RoundedCornerShape(22.dp),
            border=BorderStroke(1.dp,pal.text.copy(alpha=.12f))) {
            Column(Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement=Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Icon(Icons.Rounded.FitnessCenter,null,
                        tint=V6Blue,modifier=Modifier.size(28.dp))
                    Spacer(Modifier.width(11.dp))
                    Column(Modifier.weight(1f)) {
                        Text(routine.title,color=pal.text,
                            fontSize=16.sp,fontWeight=FontWeight.Bold)
                        Text(routine.day+" · "+routine.exercises.size+
                            " ejercicios",color=pal.text.copy(alpha=.70f),fontSize=11.sp)
                        if(routine.coach.isNotBlank()) Text(
                            "Coach: "+routine.coach,color=pal.text.copy(alpha=.61f),
                            fontSize=11.sp)
                    }
                }
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    Button(onClick={onUse(routine)},modifier=Modifier.weight(1f),
                        shape=RoundedCornerShape(15.dp),
                        colors=ButtonDefaults.buttonColors(
                            containerColor=MotusVisual.Ready)) {
                        Icon(Icons.Rounded.PlayArrow,null,
                            modifier=Modifier.size(17.dp))
                        Text("Mi propia rutina",fontSize=11.sp)
                    }
                    OutlinedButton(onClick={onEdit(routine)},
                        shape=RoundedCornerShape(15.dp)) {
                        Icon(Icons.Rounded.Edit,"Editar",modifier=Modifier.size(18.dp))
                    }
                    OutlinedButton(onClick={onDelete(routine)},
                        shape=RoundedCornerShape(15.dp)) {
                        Icon(Icons.Rounded.DeleteOutline,"Eliminar",
                            tint=MotusVisual.Destructive,modifier=Modifier.size(18.dp))
                    }
                }
            }
        }
    }
    TextButton(onClick=onOpenAi,modifier=Modifier.fillMaxWidth()) {
        Icon(Icons.Rounded.AutoAwesome,null,tint=V6Blue)
        Spacer(Modifier.width(7.dp))
        Text("Configurar MotusAI",color=V6Blue)
    }
    Text("Además del texto, ahora puedes importar PDF y fotos con Gemini " +
        "desde el botón superior. Revisa cada campo antes de guardar.",
        color=pal.text.copy(alpha=.62f),fontSize=11.sp)
}

@Composable
internal fun MotusV6RoutineEditor(
    initial: MotusPersonalRoutine?,
    onSave: (MotusPersonalRoutine) -> Unit,
    onCancel: () -> Unit
) {
    val ctx=LocalContext.current
    val pal=MotusStyle.current
    var title by remember(initial?.key) { mutableStateOf(initial?.title.orEmpty()) }
    var coach by remember(initial?.key) { mutableStateOf(initial?.coach.orEmpty()) }
    var day by remember(initial?.key) { mutableStateOf(initial?.day ?: "Cualquier día") }
    val entries=remember(initial?.key) {
        mutableStateListOf<WorkoutExercise>().apply {
            addAll(initial?.exercises.orEmpty())
        }
    }
    var name by remember(initial?.key) { mutableStateOf("") }
    var sets by remember(initial?.key) { mutableStateOf("3") }
    var reps by remember(initial?.key) { mutableStateOf("10") }
    var work by remember(initial?.key) { mutableStateOf("45") }
    var rest by remember(initial?.key) { mutableStateOf("60") }
    var importText by remember(initial?.key) { mutableStateOf("") }
    var imported by remember(initial?.key) { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }

    val picker=rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if(uri!=null) runCatching {
            ctx.contentResolver.openInputStream(uri)?.bufferedReader()
                ?.use { reader ->
                    val buffer=CharArray(25000)
                    val count=reader.read(buffer)
                    if(count<=0) "" else String(buffer,0,count)
                } ?: error("No se pudo abrir el archivo.")
        }.onSuccess {
            importText=it
            message="Archivo leído. Verifica las filas antes de importarlas."
        }.onFailure { message=it.message ?: "No fue posible leer el archivo." }
    }

    Text("Rutina personal",color=pal.text,fontSize=20.sp,
        fontWeight=FontWeight.Bold)
    OutlinedTextField(value=title,onValueChange={title=it.take(80)},
        label={Text("Nombre de la rutina")},singleLine=true,
        modifier=Modifier.fillMaxWidth(),
        placeholder={Text("Ej. Pecho y tríceps")})
    OutlinedTextField(value=coach,onValueChange={coach=it.take(80)},
        label={Text("Coach (opcional)")},singleLine=true,
        modifier=Modifier.fillMaxWidth())
    Text("Día",color=pal.text,fontSize=13.sp)
    Row(Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement=Arrangement.spacedBy(6.dp)) {
        (listOf("Cualquier día")+MotusV6Store.dayLabels).forEach { value ->
            FilterChip(selected=day==value,onClick={day=value},
                label={Text(value,fontSize=11.sp)})
        }
    }
    Text("Añadir ejercicio",color=pal.text,fontSize=18.sp,
        fontWeight=FontWeight.Bold)
    OutlinedTextField(value=name,onValueChange={name=it.take(90)},
        label={Text("Nombre del ejercicio")},singleLine=true,
        modifier=Modifier.fillMaxWidth())
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(value=sets,onValueChange={sets=it.take(2)},
            label={Text("Series")},singleLine=true,
            modifier=Modifier.weight(1f),
            keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
        OutlinedTextField(value=reps,onValueChange={reps=it.take(30)},
            label={Text("Repeticiones")},singleLine=true,
            modifier=Modifier.weight(1.5f))
    }
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(value=work,onValueChange={work=it.take(5)},
            label={Text("Trabajo (s)")},singleLine=true,
            modifier=Modifier.weight(1f),
            keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
        OutlinedTextField(value=rest,onValueChange={rest=it.take(4)},
            label={Text("Descanso (s)")},singleLine=true,
            modifier=Modifier.weight(1f),
            keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
    }
    OutlinedButton(onClick={
        val n=name.trim()
        val s=sets.toIntOrNull()
        val t=work.toIntOrNull()
        val r=rest.toIntOrNull()
        when {
            n.isBlank() || s==null || s !in 1..8 || reps.isBlank() ||
                t==null || t !in 15..7200 || r==null || r !in 15..900 ->
                message="Revisa series (1-8), trabajo (15-7200s) y descanso (15-900s)."
            entries.size>=60 -> message="El máximo es 60 ejercicios."
            else -> {
                val catalog=ExerciseCatalog.items.entries.firstOrNull {
                    it.key.equals(n,true) || it.value.first.equals(n,true)
                }?.key
                entries.add(WorkoutExercise(catalog ?: n,s,reps,t,r))
                name=""; message=""
            }
        }
    },modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(16.dp)) {
        Icon(Icons.Rounded.Add,null)
        Spacer(Modifier.width(7.dp))
        Text("Añadir ejercicio")
    }

    entries.forEachIndexed { index,exercise ->
        Surface(color=pal.middle,shape=RoundedCornerShape(17.dp),
            border=BorderStroke(1.dp,pal.text.copy(alpha=.10f))) {
            Row(Modifier.fillMaxWidth().padding(10.dp),
                verticalAlignment=Alignment.CenterVertically) {
                Text((index+1).toString()+".",color=V6Blue,
                    fontWeight=FontWeight.Bold)
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(exercise.title,color=pal.text,
                        fontWeight=FontWeight.SemiBold)
                    Text(exercise.sets.toString()+" × "+exercise.reps+
                        " · "+exercise.workSec+"s · descanso "+exercise.restSec+"s",
                        color=pal.text.copy(alpha=.66f),fontSize=11.sp)
                }
                IconButton(onClick={entries.removeAt(index)}) {
                    Icon(Icons.Rounded.Close,"Quitar",tint=pal.text)
                }
            }
        }
    }

    HorizontalDivider(color=pal.text.copy(alpha=.12f))
    Text("Importar texto del coach",color=pal.text,
        fontSize=17.sp,fontWeight=FontWeight.Bold)
    Text("Una línea por ejercicio. Formato: " +
        "Ejercicio | series | repeticiones | trabajo en segundos | descanso en segundos.",
        color=pal.text.copy(alpha=.68f),fontSize=12.sp)
    Text("Ejemplo: Sentadilla | 3 | 12 | 45 | 60",
        color=V6Blue,fontSize=12.sp)
    OutlinedTextField(value=importText,
        onValueChange={importText=it.take(25000)},
        modifier=Modifier.fillMaxWidth(),
        label={Text("Pega aquí la tabla del coach")},
        minLines=3,maxLines=7)
    Row(horizontalArrangement=Arrangement.spacedBy(7.dp)) {
        OutlinedButton(onClick={picker.launch("text/plain")},
            modifier=Modifier.weight(1f)) {
            Icon(Icons.Rounded.FileOpen,null,modifier=Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("Abrir .txt",fontSize=11.sp)
        }
        Button(onClick={
            val parsed=MotusV6Store.importRoutineText(importText)
            if(parsed.isEmpty()) message="No se reconoció ninguna línea. Usa | como separador."
            else if(parsed.size+entries.size>60)
                message="Demasiados ejercicios. El máximo es 60."
            else {
                entries.addAll(parsed)
                imported=true
                importText=""
                message="Se añadieron "+parsed.size+" ejercicios. Revísalos y guarda."
            }
        },modifier=Modifier.weight(1f),
            colors=ButtonDefaults.buttonColors(containerColor=V6Blue)) {
            Text("Importar",fontSize=12.sp)
        }
    }
    if(message.isNotBlank()) Text(message,color=MotusVisual.Insight,
        fontSize=12.sp)
    Button(onClick={
        when {
            title.isBlank() -> message="Ponle nombre a la rutina."
            entries.isEmpty() -> message="Añade al menos un ejercicio."
            else -> onSave(
                MotusPersonalRoutine(
                    key=initial?.key ?: UUID.randomUUID().toString(),
                    title=title.trim(),coach=coach.trim(),day=day,
                    exercises=entries.toList(),
                    source=initial?.source ?: if(imported)
                        "Importada de texto" else "Creada en MOTUS"
                )
            )
        }
    },modifier=Modifier.fillMaxWidth().heightIn(min=55.dp),
        shape=RoundedCornerShape(20.dp),
        colors=ButtonDefaults.buttonColors(containerColor=MotusVisual.Ready)) {
        Icon(Icons.Rounded.CheckCircle,null)
        Spacer(Modifier.width(8.dp))
        Text("Guardar en mi perfil",fontWeight=FontWeight.Bold)
    }
    TextButton(onClick=onCancel,modifier=Modifier.fillMaxWidth()) {
        Text("Cancelar",color=pal.text)
    }
    Text("Si tienes un PDF o una imagen, vuelve a Mis rutinas " +
        "y utiliza «Importar desde PDF o imagen con IA».",
        color=pal.text.copy(alpha=.62f),fontSize=11.sp)
}
