package com.example.estudiamentes.ui.setup

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.estudiamentes.data.CatalogoEducativoRepository
import com.example.estudiamentes.data.ProfileRepository
import kotlinx.coroutines.launch

@Composable
fun ProfileSetupScreen(
    onFinish: () -> Unit = {},
    paddingValues: PaddingValues = PaddingValues(0.dp)
) {
    var currentStep by remember { mutableIntStateOf(1) }

    var name by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var studyLevel by remember { mutableStateOf("") }
    var center by remember { mutableStateOf("") }
    var branch by remember { mutableStateOf("") }

    var selectedDays by remember { mutableStateOf(setOf<String>()) }
    var studyHoursPerDay by remember { mutableFloatStateOf(2f) }
    var hourInput by remember { mutableStateOf("") }
    var minuteInput by remember { mutableStateOf("") }
    var timeError by remember { mutableStateOf<String?>(null) }

    var mainGoal by remember { mutableStateOf("") }

    val profileRepository = remember { ProfileRepository() }
    val coroutineScope = rememberCoroutineScope()

    var isSaving by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf<String?>(null) }

    val backgroundGradient = Brush.verticalGradient(
        colors = listOf(Color(0xFFE2F4FF), Color.White)
    )

    fun validateTime(): Boolean {
        val h = hourInput.toIntOrNull() ?: -1
        val m = minuteInput.toIntOrNull() ?: -1

        if (hourInput.isEmpty() || minuteInput.isEmpty()) {
            timeError = "Por favor, completa la hora y los minutos"
            return false
        }

        if (h !in 0..23 || m !in 0..59) {
            timeError = "Hora inválida. Debe ser entre 00:00 y 23:59"
            return false
        }

        timeError = null
        return true
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(brush = backgroundGradient)
            .padding(horizontal = 24.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (i in 1..4) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .background(
                                color = if (i == currentStep) Color(0xFF64B5F6) else Color.Transparent,
                                shape = CircleShape
                            )
                            .border(1.dp, Color(0xFF64B5F6), CircleShape)
                    )
                }
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    when (currentStep) {
                        1 -> StepOne(
                            name = name,
                            onNameChange = { if (it.length <= 30) name = it },
                            username = username,
                            onUsernameChange = { if (it.length <= 20) username = it }
                        )
                        2 -> StepTwo(
                            studyLevel = studyLevel,
                            onStudyLevelChange = {
                                studyLevel = it
                                branch = ""
                            },
                            center = center,
                            onCenterChange = {
                                center = it
                                branch = ""
                            },
                            branch = branch,
                            onBranchChange = { branch = it }
                        )
                        3 -> StepThree(
                            selectedDays = selectedDays,
                            onDayToggle = { day ->
                                selectedDays = if (selectedDays.contains(day)) selectedDays - day else selectedDays + day
                            },
                            hours = studyHoursPerDay,
                            onHoursChange = { studyHoursPerDay = it },
                            hourInput = hourInput,
                            onHourChange = { if (it.length <= 2) hourInput = it },
                            minuteInput = minuteInput,
                            onMinuteChange = { if (it.length <= 2) minuteInput = it },
                            timeError = timeError
                        )
                        4 -> StepFour(mainGoal, { mainGoal = it })
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = if (currentStep == 1) Arrangement.End else Arrangement.SpaceBetween
            ) {
                if (currentStep > 1) {
                    OutlinedButton(
                        onClick = { currentStep-- },
                        modifier = Modifier.height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF64B5F6))
                    ) {
                        Text(
                            text = "atrás",
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF64B5F6),
                            lineHeight = 20.sp
                        )
                    }
                }

                Button(
                    onClick = {
                        if (currentStep == 3) {
                            if (!validateTime()) return@Button
                        }

                        if (currentStep < 4) {
                            currentStep++
                        } else {
                            isSaving = true
                            saveError = null

                            val h = hourInput.toIntOrNull() ?: 0
                            val m = minuteInput.toIntOrNull() ?: 0
                            val studyTime = "%02d:%02d".format(h, m)

                            coroutineScope.launch {
                                profileRepository.saveProfile(
                                    name = name.trim(),
                                    username = username.trim(),
                                    studyLevel = studyLevel,
                                    center = center.trim(),
                                    branch = branch.trim(),
                                    selectedDays = selectedDays.toList(),
                                    studyHoursPerDay = studyHoursPerDay,
                                    studyTime = studyTime,
                                    mainGoal = mainGoal
                                ) { _, _ ->
                                    isSaving = false
                                    onFinish()
                                }
                            }
                        }
                    },
                    enabled = !isSaving,
                    modifier = Modifier.height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF64B5F6))
                ) {
                    Text(
                        text = if (isSaving) "Guardando..."
                        else if (currentStep == 4) "finalizar"
                        else "siguiente",
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        lineHeight = 20.sp
                    )
                }
            }

            if (saveError != null) {
                Text(
                    text = saveError ?: "",
                    color = Color.Red,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                )
            }
        }
    }
}

@Composable
fun StepOne(
    name: String,
    onNameChange: (String) -> Unit,
    username: String,
    onUsernameChange: (String) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        FormTextField(
            label = "¿Cómo te llamas?",
            subtitle = "${name.length}/30 caracteres",
            value = name,
            onValueChange = onNameChange
        )
        Spacer(modifier = Modifier.height(32.dp))
        FormTextField(
            label = "Nombre de usuario",
            subtitle = "Así podrán encontrarte (${username.length}/20)",
            value = username,
            onValueChange = onUsernameChange
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StepTwo(
    studyLevel: String,
    onStudyLevelChange: (String) -> Unit,
    center: String,
    onCenterChange: (String) -> Unit,
    branch: String,
    onBranchChange: (String) -> Unit
) {
    var expandedLevel by remember { mutableStateOf(false) }
    val levels = listOf("ESO", "Bachillerato", "Universidad", "Ciclo Formativo", "Oposiciones")

    var searchResults by remember { mutableStateOf(listOf<String>()) }
    var isCenterExpanded by remember { mutableStateOf(false) }

    var isBranchExpanded by remember { mutableStateOf(false) }
    val ramasDisponibles = remember(center, studyLevel) {
        CatalogoEducativoRepository.obtenerRamasSegunCentro(center, studyLevel)
    }
    val ramasFiltradas = remember(branch, ramasDisponibles) {
        val q = CatalogoEducativoRepository.normalizarTexto(branch)
        if (q.isEmpty()) ramasDisponibles
        else ramasDisponibles.filter { CatalogoEducativoRepository.normalizarTexto(it).contains(q) }
    }

    val esUniversidad = CatalogoEducativoRepository.normalizarTexto(center).let {
        it.contains("universidad") || it.contains("ulpgc") || it.contains("ull") || it.contains("uned")
    } || studyLevel == "Universidad"

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "Nivel de estudios",
            color = Color(0xFF64B5F6),
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))

        ExposedDropdownMenuBox(
            expanded = expandedLevel,
            onExpandedChange = { expandedLevel = !expandedLevel },
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = studyLevel,
                onValueChange = {},
                readOnly = true,
                placeholder = { Text("Selecciona tu nivel", color = Color(0xFF90CAF9)) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedLevel) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color(0xFF1E88E5),
                    unfocusedTextColor = Color(0xFF42A5F5),
                    cursorColor = Color(0xFF42A5F5),
                    unfocusedBorderColor = Color(0xFF90CAF9),
                    focusedBorderColor = Color(0xFF42A5F5),
                    unfocusedContainerColor = Color.White,
                    focusedContainerColor = Color.White
                )
            )

            ExposedDropdownMenu(
                expanded = expandedLevel,
                onDismissRequest = { expandedLevel = false },
                modifier = Modifier.background(Color.White)
            ) {
                levels.forEach { level ->
                    DropdownMenuItem(
                        text = { Text(level, color = Color.DarkGray) },
                        onClick = {
                            onStudyLevelChange(level)
                            expandedLevel = false
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        Text(
            text = "¿Cuál es tu centro?",
            color = Color(0xFF64B5F6),
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = "Busca tu instituto, CIFP o universidad de Canarias",
            color = Color(0xFF90CAF9),
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
        )

        Box(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = center,
                onValueChange = { newValue ->
                    onCenterChange(newValue)
                    CatalogoEducativoRepository.buscarCentros(newValue) { results ->
                        searchResults = results
                        isCenterExpanded = newValue.trim().isNotEmpty()
                    }
                },
                placeholder = { Text("Ej. IES El Doctorado, ULPGC...", color = Color(0xFF90CAF9)) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color(0xFF1E88E5),
                    unfocusedTextColor = Color(0xFF42A5F5),
                    cursorColor = Color(0xFF42A5F5),
                    unfocusedBorderColor = Color(0xFF90CAF9),
                    focusedBorderColor = Color(0xFF42A5F5),
                    unfocusedContainerColor = Color.White,
                    focusedContainerColor = Color.White
                )
            )

            DropdownMenu(
                expanded = isCenterExpanded && (searchResults.isNotEmpty() || center.trim().length >= 3),
                onDismissRequest = { isCenterExpanded = false },
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .background(Color.White),
                properties = androidx.compose.ui.window.PopupProperties(focusable = false)
            ) {
                searchResults.forEach { suggestion ->
                    DropdownMenuItem(
                        leadingIcon = {
                            Icon(Icons.Default.School, contentDescription = null, tint = Color(0xFF64B5F6))
                        },
                        text = { Text(suggestion, color = Color.DarkGray) },
                        onClick = {
                            onCenterChange(suggestion)
                            isCenterExpanded = false
                        }
                    )
                }
                val textoLimpio = center.trim()
                if (textoLimpio.length >= 3 && searchResults.none { it.equals(textoLimpio, ignoreCase = true) }) {
                    DropdownMenuItem(
                        leadingIcon = {
                            Icon(Icons.Default.Add, contentDescription = null, tint = Color(0xFF2E7D32))
                        },
                        text = {
                            Text(
                                text = "Registrar \"$textoLimpio\"",
                                color = Color(0xFF2E7D32),
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        onClick = {
                            onCenterChange(textoLimpio)
                            isCenterExpanded = false
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        Text(
            text = if (esUniversidad) "¿Qué carrera estudias?" else "¿Cuál es tu rama?",
            color = Color(0xFF64B5F6),
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = if (esUniversidad) "Selecciona o escribe tu grado" else "Selecciona tu modalidad",
            color = Color(0xFF90CAF9),
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
        )

        ExposedDropdownMenuBox(
            expanded = isBranchExpanded,
            onExpandedChange = { isBranchExpanded = !isBranchExpanded },
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = branch,
                onValueChange = {
                    onBranchChange(it)
                    isBranchExpanded = true
                },
                readOnly = !esUniversidad,
                placeholder = {
                    Text(
                        text = if (esUniversidad) "Ej. Ingeniería Informática, Enfermería..." else "Selecciona tu rama",
                        color = Color(0xFF90CAF9)
                    )
                },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isBranchExpanded) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color(0xFF1E88E5),
                    unfocusedTextColor = Color(0xFF42A5F5),
                    cursorColor = Color(0xFF42A5F5),
                    unfocusedBorderColor = Color(0xFF90CAF9),
                    focusedBorderColor = Color(0xFF42A5F5),
                    unfocusedContainerColor = Color.White,
                    focusedContainerColor = Color.White
                )
            )

            if (ramasFiltradas.isNotEmpty()) {
                ExposedDropdownMenu(
                    expanded = isBranchExpanded,
                    onDismissRequest = { isBranchExpanded = false },
                    modifier = Modifier
                        .heightIn(max = 220.dp)
                        .background(Color.White)
                ) {
                    ramasFiltradas.forEach { opcionRama ->
                        DropdownMenuItem(
                            text = { Text(opcionRama, color = Color.DarkGray) },
                            onClick = {
                                onBranchChange(opcionRama)
                                isBranchExpanded = false
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StepThree(
    selectedDays: Set<String>,
    onDayToggle: (String) -> Unit,
    hours: Float,
    onHoursChange: (Float) -> Unit,
    hourInput: String,
    onHourChange: (String) -> Unit,
    minuteInput: String,
    onMinuteChange: (String) -> Unit,
    timeError: String?
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "¿Qué días estudias?",
            color = Color(0xFF64B5F6),
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            lineHeight = 24.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(16.dp))

        val daysOfWeek = listOf("L", "M", "X", "J", "V", "S", "D")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            daysOfWeek.forEach { day ->
                val isSelected = selectedDays.contains(day)
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(
                            color = if (isSelected) Color(0xFF42A5F5) else Color(0xFFE3F2FD),
                            shape = CircleShape
                        )
                        .clickable { onDayToggle(day) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = day,
                        color = if (isSelected) Color.White else Color(0xFF1E88E5),
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        Text(
            text = "Horas por día",
            color = Color(0xFF64B5F6),
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            lineHeight = 24.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = "${hours.toInt()} horas",
            fontSize = 28.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color(0xFF1E88E5),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Slider(
            value = hours,
            onValueChange = onHoursChange,
            valueRange = 1f..24f,
            steps = 22,
            colors = SliderDefaults.colors(
                thumbColor = Color(0xFF42A5F5),
                activeTrackColor = Color(0xFF90CAF9)
            )
        )

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "¿A qué hora estudias?",
            color = Color(0xFF64B5F6),
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            lineHeight = 24.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = "Introduce formato 24h (00:00 a 23:59)",
            color = Color(0xFF90CAF9),
            fontSize = 12.sp,
            lineHeight = 16.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = hourInput,
                onValueChange = onHourChange,
                placeholder = {
                    Text(
                        text = "HH",
                        color = Color(0xFF90CAF9),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                singleLine = true,
                maxLines = 1,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.width(80.dp),
                textStyle = LocalTextStyle.current.copy(
                    textAlign = TextAlign.Center,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color(0xFF1E88E5),
                    unfocusedTextColor = Color(0xFF42A5F5),
                    cursorColor = Color(0xFF42A5F5),
                    unfocusedContainerColor = Color.White,
                    focusedContainerColor = Color.White,
                    unfocusedBorderColor = Color(0xFF90CAF9),
                    focusedBorderColor = Color(0xFF42A5F5)
                )
            )

            Text(
                text = ":",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF64B5F6),
                modifier = Modifier.padding(horizontal = 12.dp)
            )

            OutlinedTextField(
                value = minuteInput,
                onValueChange = onMinuteChange,
                placeholder = {
                    Text(
                        text = "MM",
                        color = Color(0xFF90CAF9),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                singleLine = true,
                maxLines = 1,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.width(80.dp),
                textStyle = LocalTextStyle.current.copy(
                    textAlign = TextAlign.Center,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color(0xFF1E88E5),
                    unfocusedTextColor = Color(0xFF42A5F5),
                    cursorColor = Color(0xFF42A5F5),
                    unfocusedContainerColor = Color.White,
                    focusedContainerColor = Color.White,
                    unfocusedBorderColor = Color(0xFF90CAF9),
                    focusedBorderColor = Color(0xFF42A5F5)
                )
            )
        }

        if (timeError != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = timeError,
                color = Color.Red,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun StepFour(selectedGoal: String, onGoalChange: (String) -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "¿Cómo prefieres estudiar?",
            color = Color(0xFF64B5F6),
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = "Lo usaremos para sugerirte salas y ritmos compatibles",
            color = Color(0xFF90CAF9),
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 18.dp)
        )

        val modos = listOf(
            "Pomodoro 25/5" to "Sesiones cortas con descansos frecuentes",
            "Bloques largos 50/10" to "Concentración profunda para temarios densos",
            "Estudio en silencio" to "Compañía sin distracciones (Body Doubling)",
            "Resolver dudas en grupo" to "Repaso activo y debate con compañeros"
        )

        modos.forEach { (titulo, subtitulo) ->
            val isSelected = selectedGoal == titulo
            Surface(
                onClick = { onGoalChange(titulo) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 5.dp),
                shape = RoundedCornerShape(12.dp),
                color = if (isSelected) Color(0xFF42A5F5) else Color(0xFFE3F2FD)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = titulo,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = if (isSelected) Color.White else Color(0xFF1E88E5),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = subtitulo,
                        fontSize = 11.sp,
                        color = if (isSelected) Color.White.copy(alpha = 0.9f) else Color(0xFF5C9CE6),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
fun FormTextField(
    label: String,
    subtitle: String? = null,
    value: String,
    onValueChange: (String) -> Unit,
    keyboardType: KeyboardType = KeyboardType.Text,
    trailingIcon: Boolean = false
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            color = Color(0xFF64B5F6),
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            lineHeight = 24.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        if (subtitle != null) {
            Text(
                text = subtitle,
                color = Color(0xFF90CAF9),
                fontSize = 12.sp,
                lineHeight = 16.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            )
        } else {
            Spacer(modifier = Modifier.height(8.dp))
        }

        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color(0xFF1E88E5),
                unfocusedTextColor = Color(0xFF42A5F5),
                cursorColor = Color(0xFF42A5F5),
                unfocusedBorderColor = Color(0xFF90CAF9),
                focusedBorderColor = Color(0xFF42A5F5),
                unfocusedContainerColor = Color.White,
                focusedContainerColor = Color.White
            ),
            trailingIcon = if (trailingIcon) {
                { Text("▼", color = Color(0xFF90CAF9), modifier = Modifier.padding(end = 12.dp)) }
            } else null
        )
    }
}

@Preview(showBackground = true)
@Composable
fun ProfileSetupScreenPreview() {
    ProfileSetupScreen()
}
