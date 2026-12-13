package com.example.estudiamentes.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.estudiamentes.data.CatalogoEducativoRepository
import com.example.estudiamentes.data.crearGrupo
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

@OptIn(ExperimentalLayoutApi::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun CreateSalaScreen(
    onBack: () -> Unit = {},
    onSalaCreada: (String) -> Unit = {}
) {
    var nombreSala by remember { mutableStateOf("") }
    var etiquetaManual by remember { mutableStateOf("") }
    var codigoGenerado by remember { mutableStateOf<String?>(null) }
    var groupIdGenerado by remember { mutableStateOf<String?>(null) }
    var privacidad by remember { mutableStateOf("privado") }
    var mostrarPopup by remember { mutableStateOf(false) }
    var creandoSala by remember { mutableStateOf(false) }
    var errorCreacion by remember { mutableStateOf<String?>(null) }

    var centroUsuario by remember { mutableStateOf("") }
    var asignaturasUsuario by remember { mutableStateOf<List<String>>(emptyList()) }

    val clipboardManager = LocalClipboardManager.current
    val scrollState = rememberScrollState()
    val uid = remember { FirebaseAuth.getInstance().currentUser?.uid }

    LaunchedEffect(uid) {
        if (!uid.isNullOrBlank()) {
            FirebaseFirestore.getInstance().collection("users").document(uid).get()
                .addOnSuccessListener { doc ->
                    centroUsuario = doc.getString("centro") ?: ""
                    asignaturasUsuario = (doc.get("asignaturas") as? List<*>)
                        ?.filterIsInstance<String>() ?: emptyList()
                }
        }
    }

    val etiquetasPredefinidas = remember(asignaturasUsuario) {
        val base = listOf(
            "40983 PAMN", "40980 Informática Gráfica", "Matemáticas",
            "Química", "Física", "Programación", "Apuntes", "Exámenes"
        )
        (asignaturasUsuario + base).distinctBy { it.lowercase() }.take(9)
    }

    val etiquetasSeleccionadas = remember { mutableStateListOf<String>() }

    fun agregarEtiqueta(valor: String) {
        val limpia = valor.trim()
        if (limpia.isEmpty() || etiquetasSeleccionadas.size >= 2) return
        val yaExiste = etiquetasSeleccionadas.any { it.equals(limpia, ignoreCase = true) }
        if (!yaExiste) {
            etiquetasSeleccionadas.add(limpia)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF5F5F5))
            .verticalScroll(scrollState)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Volver",
                    tint = Color(0xFF64B5F6)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Crear sala",
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF64B5F6)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Nombre de la sala",
            modifier = Modifier.fillMaxWidth(),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF424242)
        )

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = nombreSala,
            onValueChange = {
                nombreSala = it
                errorCreacion = null
            },
            placeholder = { Text("Ej. Prácticas PAMN ULPGC", color = Color(0xFF9E9E9E)) },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            singleLine = true,
            enabled = !creandoSala,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color(0xFF333333),
                unfocusedTextColor = Color(0xFF333333),
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                focusedBorderColor = Color(0xFF64B5F6),
                unfocusedBorderColor = Color(0xFFBDBDBD),
                cursorColor = Color(0xFF64B5F6)
            )
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Privacidad de la sala",
            modifier = Modifier.fillMaxWidth(),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF424242)
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(
                modifier = Modifier
                    .weight(1f)
                    .clickable(enabled = !creandoSala) {
                        privacidad = "publico"
                        errorCreacion = null
                    },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (privacidad == "publico") Color(0xFFE3F2FD) else Color.White
                ),
                border = BorderStroke(
                    2.dp,
                    if (privacidad == "publico") Color(0xFF64B5F6) else Color(0xFFE0E0E0)
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(125.dp)
                        .padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Public,
                        contentDescription = "Público",
                        tint = Color(0xFF64B5F6),
                        modifier = Modifier.size(30.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Público",
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF424242),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Visible para todos",
                        fontSize = 11.sp,
                        color = Color.Gray,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Card(
                modifier = Modifier
                    .weight(1f)
                    .clickable(enabled = !creandoSala) {
                        privacidad = "privado"
                        errorCreacion = null
                    },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (privacidad == "privado") Color(0xFFE3F2FD) else Color.White
                ),
                border = BorderStroke(
                    2.dp,
                    if (privacidad == "privado") Color(0xFF64B5F6) else Color(0xFFE0E0E0)
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(125.dp)
                        .padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Privado",
                        tint = Color(0xFF64B5F6),
                        modifier = Modifier.size(30.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Privado",
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF424242),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Solo con código de 6 dígitos",
                        fontSize = 11.sp,
                        color = Color.Gray,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Etiquetas de asignatura o centro",
            modifier = Modifier.fillMaxWidth(),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF424242)
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Añade tu centro de Canarias o el código/asignatura para que tus compañeros te encuentren. Máximo 2.",
            modifier = Modifier.fillMaxWidth(),
            fontSize = 13.sp,
            color = Color.Gray
        )

        if (centroUsuario.isNotBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            val centroYaPuesto = etiquetasSeleccionadas.any { it.equals(centroUsuario, ignoreCase = true) }
            FilterChip(
                selected = centroYaPuesto,
                onClick = {
                    if (centroYaPuesto) {
                        etiquetasSeleccionadas.removeAll { it.equals(centroUsuario, ignoreCase = true) }
                    } else {
                        agregarEtiqueta(centroUsuario)
                    }
                },
                enabled = !creandoSala && (centroYaPuesto || etiquetasSeleccionadas.size < 2),
                shape = RoundedCornerShape(12.dp),
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = Color.White,
                    labelColor = Color(0xFF1E88E5),
                    iconColor = Color(0xFF64B5F6),
                    selectedContainerColor = Color.White,
                    selectedLabelColor = Color(0xFF1E88E5),
                    selectedLeadingIconColor = Color(0xFF42A5F5)
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = !creandoSala && (centroYaPuesto || etiquetasSeleccionadas.size < 2),
                    selected = centroYaPuesto,
                    borderColor = Color(0xFF90CAF9),
                    selectedBorderColor = Color(0xFF42A5F5),
                    borderWidth = 1.dp,
                    selectedBorderWidth = 1.5.dp
                ),
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.School,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                },
                label = {
                    Text(
                        text = if (centroYaPuesto) "Centro añadido: $centroUsuario" else "Etiquetar mi centro: $centroUsuario",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = etiquetaManual,
                onValueChange = { if (it.length <= 45) etiquetaManual = it },
                placeholder = { Text("Ej. 40983 PAMN o IES El Doctorado", fontSize = 13.sp, color = Color(0xFF9E9E9E)) },
                singleLine = true,
                enabled = !creandoSala && etiquetasSeleccionadas.size < 2,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color(0xFF333333),
                    unfocusedTextColor = Color(0xFF333333),
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    disabledContainerColor = Color(0xFFF0F0F0),
                    focusedBorderColor = Color(0xFF64B5F6),
                    unfocusedBorderColor = Color(0xFFBDBDBD),
                    disabledBorderColor = Color(0xFFE0E0E0)
                )
            )

            FilledIconButton(
                onClick = {
                    agregarEtiqueta(etiquetaManual)
                    etiquetaManual = ""
                },
                enabled = !creandoSala && etiquetaManual.isNotBlank() && etiquetasSeleccionadas.size < 2,
                shape = RoundedCornerShape(14.dp),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = Color(0xFF64B5F6),
                    disabledContainerColor = Color(0xFFBBDEFB)
                ),
                modifier = Modifier.size(52.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Añadir etiqueta",
                    tint = Color.White
                )
            }
        }

        val manualesActivas = etiquetasSeleccionadas.filter { sel ->
            etiquetasPredefinidas.none { pred -> pred.equals(sel, ignoreCase = true) }
        }
        if (manualesActivas.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                manualesActivas.forEach { customTag ->
                    InputChip(
                        selected = true,
                        onClick = { if (!creandoSala) etiquetasSeleccionadas.remove(customTag) },
                        shape = RoundedCornerShape(12.dp),
                        colors = InputChipDefaults.inputChipColors(
                            selectedContainerColor = Color.White,
                            selectedLabelColor = Color(0xFF1E88E5),
                            selectedTrailingIconColor = Color(0xFF42A5F5)
                        ),
                        border = InputChipDefaults.inputChipBorder(
                            enabled = !creandoSala,
                            selected = true,
                            selectedBorderColor = Color(0xFF42A5F5),
                            selectedBorderWidth = 1.5.dp
                        ),
                        label = { Text(customTag, fontWeight = FontWeight.SemiBold) },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Quitar $customTag",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            etiquetasPredefinidas.forEach { etiqueta ->
                val seleccionada = etiquetasSeleccionadas.any { it.equals(etiqueta, ignoreCase = true) }
                FilterChip(
                    selected = seleccionada,
                    onClick = {
                        if (seleccionada) {
                            etiquetasSeleccionadas.removeAll { it.equals(etiqueta, ignoreCase = true) }
                        } else if (etiquetasSeleccionadas.size < 2) {
                            etiquetasSeleccionadas.add(etiqueta)
                        }
                    },
                    enabled = !creandoSala && (seleccionada || etiquetasSeleccionadas.size < 2),
                    shape = RoundedCornerShape(12.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = Color.White,
                        labelColor = Color(0xFF424242),
                        disabledContainerColor = Color.White,
                        disabledLabelColor = Color(0xFF9E9E9E),
                        selectedContainerColor = Color.White,
                        selectedLabelColor = Color(0xFF1E88E5),
                        selectedLeadingIconColor = Color(0xFF42A5F5)
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = !creandoSala && (seleccionada || etiquetasSeleccionadas.size < 2),
                        selected = seleccionada,
                        borderColor = Color(0xFFBDBDBD),
                        disabledBorderColor = Color(0xFFE0E0E0),
                        selectedBorderColor = Color(0xFF42A5F5),
                        borderWidth = 1.dp,
                        selectedBorderWidth = 1.5.dp
                    ),
                    label = { Text(etiqueta) },
                    leadingIcon = if (seleccionada) {
                        {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Seleccionada",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    } else null
                )
            }
        }

        Text(
            text = "${etiquetasSeleccionadas.size}/2 etiquetas seleccionadas",
            modifier = Modifier.fillMaxWidth(),
            fontSize = 12.sp,
            color = Color.Gray,
            textAlign = TextAlign.End
        )

        Spacer(modifier = Modifier.height(24.dp))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFE3F2FD))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Groups,
                    contentDescription = "Imagen de la sala",
                    tint = Color(0xFF64B5F6),
                    modifier = Modifier.size(44.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Sala colaborativa EstudiaMentes",
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF424242)
                )
                Text(
                    text = "Temporizador y ranking sincronizados en tiempo real",
                    fontSize = 12.sp,
                    color = Color.Gray,
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = {
                val usuario = FirebaseAuth.getInstance().currentUser
                if (usuario == null) {
                    errorCreacion = "Debes iniciar sesión para crear una sala."
                } else {
                    creandoSala = true
                    errorCreacion = null

                    etiquetasSeleccionadas.forEach { tag ->
                        if (!tag.equals(centroUsuario, ignoreCase = true)) {
                            CatalogoEducativoRepository.registrarAsignaturaSiNoExiste(tag)
                        }
                    }

                    crearGrupo(
                        nombre = nombreSala.trim(),
                        privado = privacidad == "privado",
                        adminId = usuario.uid,
                        etiquetas = etiquetasSeleccionadas.toList(),
                        onSuccess = { grupo ->
                            codigoGenerado = grupo.codigo
                            groupIdGenerado = grupo.groupId
                            mostrarPopup = true
                            creandoSala = false
                        },
                        onError = { error ->
                            creandoSala = false
                            errorCreacion = error.localizedMessage ?: "No se pudo crear la sala."
                        }
                    )
                }
            },
            enabled = nombreSala.isNotBlank() && !creandoSala,
            modifier = Modifier
                .fillMaxWidth()
                .height(55.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF64B5F6))
        ) {
            if (creandoSala) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = Color.White,
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Creando sala...")
            } else {
                Icon(imageVector = Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = "Crear sala", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        }

        errorCreacion?.let { error ->
            Spacer(modifier = Modifier.height(12.dp))
            Text(text = error, color = Color.Red, fontSize = 14.sp, textAlign = TextAlign.Center)
        }

        Spacer(modifier = Modifier.height(32.dp))
    }

    if (mostrarPopup && codigoGenerado != null) {
        AlertDialog(
            onDismissRequest = { mostrarPopup = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = Color.White,
            title = {
                Text(
                    text = "¡Sala creada!",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF64B5F6),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Tu sala \"$nombreSala\" está lista.",
                        textAlign = TextAlign.Center,
                        color = Color(0xFF424242)
                    )
                    if (privacidad == "privado") {
                        Spacer(modifier = Modifier.height(20.dp))
                        Text(text = "Código de sala privada", color = Color.Gray, fontSize = 14.sp)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = codigoGenerado!!,
                            modifier = Modifier.combinedClickable(
                                onClick = {},
                                onLongClick = { clipboardManager.setText(AnnotatedString(codigoGenerado!!)) }
                            ),
                            fontSize = 32.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF333333),
                            letterSpacing = 6.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Mantén pulsado el código para copiarlo y compartirlo con tus compañeros.",
                            textAlign = TextAlign.Center,
                            fontSize = 12.sp,
                            color = Color.Gray
                        )
                    } else {
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Tu sala es pública: aparecerá en el buscador por su nombre, centro o etiqueta de asignatura.",
                            textAlign = TextAlign.Center,
                            fontSize = 13.sp,
                            color = Color.Gray
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        mostrarPopup = false
                        groupIdGenerado?.let { id -> onSalaCreada(id) }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF64B5F6))
                ) {
                    Text(text = "Aceptar", fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}
