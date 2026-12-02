package com.example.estudiamentes.ui.screens

import android.Manifest
import android.app.Activity
import android.app.TimePickerDialog
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.estudiamentes.data.AuthRepository
import com.example.estudiamentes.data.CatalogoEducativoRepository
import com.example.estudiamentes.notifications.StudyReminderScheduler
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import java.io.ByteArrayOutputStream

private val EditBlue = Color(0xFF1E88E5)
private val EditLightBlue = Color(0xFFE2F4FF)
private val AllWeekDays = listOf("L", "M", "X", "J", "V", "S", "D")

private fun uriToCompressedBase64Edit(
    context: Context,
    uri: Uri,
    maxWidth: Int = 900,
    quality: Int = 78
): String? {
    return try {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
        val original = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
        val ratio = if (original.width > maxWidth) maxWidth.toFloat() / original.width else 1f
        val targetW = (original.width * ratio).toInt().coerceAtLeast(1)
        val targetH = (original.height * ratio).toInt().coerceAtLeast(1)
        val scaled = if (ratio < 1f) {
            Bitmap.createScaledBitmap(original, targetW, targetH, true)
        } else {
            original
        }
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
        Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    } catch (_: Exception) {
        null
    }
}

private fun base64ToBitmapEdit(base64: String?): Bitmap? {
    if (base64.isNullOrBlank() || base64.startsWith("http")) return null
    return try {
        val clean = base64.replace("\\s".toRegex(), "")
        val decoded = Base64.decode(clean, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(decoded, 0, decoded.size)
    } catch (_: Exception) {
        null
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProfileScreen(
    currentUsername: String = "",
    currentPhotoUrl: String? = null,
    currentDailyGoal: Float = 2f,
    onSave: (String, Uri?, Float) -> Unit = { _, _, _ -> },
    onCancel: () -> Unit = {},
    onAccountDeleted: () -> Unit = {}
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val auth = remember { FirebaseAuth.getInstance() }
    val db = remember { FirebaseFirestore.getInstance() }
    val authRepository = remember { AuthRepository() }
    val uid = auth.currentUser?.uid

    var nombre by remember { mutableStateOf("") }
    var username by remember { mutableStateOf(currentUsername) }
    var nivelEstudios by remember { mutableStateOf("") }
    var centro by remember { mutableStateOf("") }
    var rama by remember { mutableStateOf("") }
    var selectedDays by remember { mutableStateOf(listOf("L", "M", "X", "J", "V")) }
    var horaEstudio by remember { mutableStateOf("17:00") }

    var existingPhoto by remember { mutableStateOf(currentPhotoUrl) }
    var existingBanner by remember { mutableStateOf<String?>(null) }
    var photoUri by remember { mutableStateOf<Uri?>(null) }
    var bannerUri by remember { mutableStateOf<Uri?>(null) }
    var dailyGoal by remember { mutableFloatStateOf(currentDailyGoal.coerceIn(1f, 24f)) }

    var centrosSugeridos by remember { mutableStateOf<List<String>>(emptyList()) }
    var isCenterExpanded by remember { mutableStateOf(false) }
    var isBranchExpanded by remember { mutableStateOf(false) }

    var loading by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var confirmEmail by remember { mutableStateOf(auth.currentUser?.email ?: "") }
    var confirmPassword by remember { mutableStateOf("") }
    var showConfirmPassword by remember { mutableStateOf(false) }
    var deleteDialogError by remember { mutableStateOf<String?>(null) }

    val tienePassword = remember { authRepository.tienePasswordProveedor() }
    val socialProviderId = remember { authRepository.proveedorSocialId() }

    val ramasDisponibles = remember(centro, nivelEstudios) {
        CatalogoEducativoRepository.obtenerRamasSegunCentro(centro, nivelEstudios)
    }
    val ramasFiltradas = remember(rama, ramasDisponibles) {
        val q = CatalogoEducativoRepository.normalizarTexto(rama)
        if (q.isEmpty()) ramasDisponibles
        else ramasDisponibles.filter { CatalogoEducativoRepository.normalizarTexto(it).contains(q) }
    }
    val esUniversidad = CatalogoEducativoRepository.normalizarTexto(centro).let {
        it.contains("universidad") || it.contains("ulpgc") || it.contains("ull") || it.contains("uned")
    } || nivelEstudios.equals("Universidad", ignoreCase = true)

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            photoUri = uri
            errorMessage = null
        }
    }

    val bannerPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            bannerUri = uri
            errorMessage = null
        }
    }

    DisposableEffect(uid) {
        if (uid == null) {
            errorMessage = "No hay una sesión iniciada."
            loading = false
            return@DisposableEffect onDispose {}
        }

        val listener = db.collection("users").document(uid)
            .addSnapshotListener { document, error ->
                if (error != null) {
                    errorMessage = "No se pudieron cargar tus datos."
                    loading = false
                    return@addSnapshotListener
                }
                if (document != null && document.exists()) {
                    if (nombre.isBlank()) {
                        nombre = document.getString("nombre") ?: document.getString("name") ?: ""
                    }
                    if (username.isBlank()) {
                        username = document.getString("username") ?: ""
                    }
                    if (nivelEstudios.isBlank()) {
                        nivelEstudios = document.getString("nivelEstudios") ?: ""
                    }
                    if (centro.isBlank()) {
                        centro = document.getString("centro") ?: ""
                    }
                    if (rama.isBlank()) {
                        rama = document.getString("rama") ?: ""
                    }
                    if (photoUri == null) {
                        existingPhoto = document.getString("foto")
                    }
                    if (bannerUri == null) {
                        existingBanner = document.getString("cabeceraFoto")
                    }
                    horaEstudio = document.getString("horaEstudio")?.takeIf { it.contains(":") } ?: horaEstudio
                    val daysFromDb = (document.get("diasEstudio") as? List<*>)?.filterIsInstance<String>()
                    if (!daysFromDb.isNullOrEmpty()) selectedDays = daysFromDb
                    dailyGoal = (document.getDouble("horasPorDia")?.toFloat()
                        ?: dailyGoal).coerceIn(1f, 24f)
                }
                loading = false
            }

        onDispose {
            listener.remove()
        }
    }

    val existingAvatarBitmap = remember(existingPhoto) { base64ToBitmapEdit(existingPhoto) }
    val existingBannerBitmap = remember(existingBanner) { base64ToBitmapEdit(existingBanner) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Editar perfil",
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = EditBlue
            )
            IconButton(
                onClick = {
                    confirmEmail = auth.currentUser?.email ?: ""
                    confirmPassword = ""
                    deleteDialogError = null
                    showDeleteDialog = true
                },
                enabled = !saving && !deleting
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteForever,
                    contentDescription = "Eliminar cuenta",
                    tint = Color(0xFFE53935),
                    modifier = Modifier.size(28.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(EditLightBlue)
        )

        if (loading) {
            Spacer(modifier = Modifier.height(40.dp))
            CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally), color = EditBlue)
        } else {
            Spacer(modifier = Modifier.height(20.dp))

            // Cabecera + Foto de perfil sincronizadas
            Box(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(126.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(Color(0xFF90CAF9), Color(0xFF42A5F5))
                                )
                            )
                            .clickable { bannerPicker.launch("image/*") }
                    ) {
                        if (bannerUri != null) {
                            AsyncImage(
                                model = bannerUri,
                                contentDescription = "Nueva cabecera",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else if (existingBannerBitmap != null) {
                            Image(
                                bitmap = existingBannerBitmap.asImageBitmap(),
                                contentDescription = "Cabecera actual",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else if (!existingBanner.isNullOrBlank()) {
                            AsyncImage(
                                model = existingBanner,
                                contentDescription = "Cabecera actual",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        }

                        Surface(
                            onClick = { bannerPicker.launch("image/*") },
                            shape = RoundedCornerShape(12.dp),
                            color = Color.Black.copy(alpha = 0.45f),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PhotoCamera,
                                    contentDescription = "Cambiar cabecera",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Cambiar cabecera",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(50.dp))

                    Text(
                        text = "Cambiar foto de perfil",
                        color = EditBlue,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable { photoPicker.launch("image/*") }
                    )
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 78.dp)
                        .size(92.dp)
                        .clickable { photoPicker.launch("image/*") }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(Color(0xFFD7EDFF))
                            .border(3.dp, Color.White, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (photoUri != null) {
                            AsyncImage(
                                model = photoUri,
                                contentDescription = "Nueva foto de perfil",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else if (existingAvatarBitmap != null) {
                            Image(
                                bitmap = existingAvatarBitmap.asImageBitmap(),
                                contentDescription = "Foto de perfil actual",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else if (!existingPhoto.isNullOrBlank()) {
                            AsyncImage(
                                model = existingPhoto,
                                contentDescription = "Foto de perfil actual",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = "Foto predeterminada",
                                modifier = Modifier.size(52.dp),
                                tint = EditBlue
                            )
                        }
                    }

                    Surface(
                        onClick = { photoPicker.launch("image/*") },
                        shape = CircleShape,
                        color = EditBlue,
                        border = BorderStroke(2.dp, Color.White),
                        modifier = Modifier
                            .size(28.dp)
                            .align(Alignment.BottomEnd)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Editar foto",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Nombre (saludo en Home)
            Text("Nombre", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color.Black)
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = nombre,
                onValueChange = { nombre = it; errorMessage = null },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                placeholder = { Text("Tu nombre (con el que te saludan en Inicio)") }
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Nombre de usuario (único)
            Text("Nombre de usuario (único)", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color.Black)
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = username,
                onValueChange = { username = it; errorMessage = null },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                placeholder = { Text("ej. marta_estudio") }
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Centro educativo (Canarias)
            Text("Centro educativo (Canarias)", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color.Black)
            Spacer(modifier = Modifier.height(6.dp))
            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = centro,
                    onValueChange = { nuevo ->
                        centro = nuevo
                        CatalogoEducativoRepository.buscarCentros(nuevo) { resultados ->
                            centrosSugeridos = resultados
                            isCenterExpanded = nuevo.trim().isNotEmpty()
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    placeholder = { Text("Ej. IES El Doctorado, ULPGC...") }
                )

                DropdownMenu(
                    expanded = isCenterExpanded && (centrosSugeridos.isNotEmpty() || centro.trim().length >= 3),
                    onDismissRequest = { isCenterExpanded = false },
                    modifier = Modifier
                        .fillMaxWidth(0.85f)
                        .background(Color.White),
                    properties = androidx.compose.ui.window.PopupProperties(focusable = false)
                ) {
                    centrosSugeridos.forEach { sugerencia ->
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(Icons.Default.School, contentDescription = null, tint = EditBlue)
                            },
                            text = { Text(sugerencia, color = Color.DarkGray) },
                            onClick = {
                                centro = sugerencia
                                rama = ""
                                isCenterExpanded = false
                            }
                        )
                    }
                    val limpio = centro.trim()
                    if (limpio.length >= 3 && centrosSugeridos.none { it.equals(limpio, ignoreCase = true) }) {
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(Icons.Default.Add, contentDescription = null, tint = Color(0xFF2E7D32))
                            },
                            text = {
                                Text(
                                    text = "Registrar \"$limpio\"",
                                    color = Color(0xFF2E7D32),
                                    fontWeight = FontWeight.SemiBold
                                )
                            },
                            onClick = {
                                centro = limpio
                                isCenterExpanded = false
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Estudios
            Text("Nivel de estudios", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color.Black)
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = nivelEstudios,
                onValueChange = { nivelEstudios = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                placeholder = { Text("Ej. Universidad / Bachillerato / Ciclo Formativo") }
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Rama / Carrera dinámica según centro
            Text(
                text = if (esUniversidad) "Tu carrera / grado" else "Tu rama",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = Color.Black
            )
            Spacer(modifier = Modifier.height(6.dp))
            ExposedDropdownMenuBox(
                expanded = isBranchExpanded,
                onExpandedChange = { isBranchExpanded = !isBranchExpanded },
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = rama,
                    onValueChange = {
                        rama = it
                        isBranchExpanded = true
                    },
                    readOnly = !esUniversidad,
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isBranchExpanded) },
                    placeholder = {
                        Text(if (esUniversidad) "Ej. Ingeniería Informática, Enfermería..." else "Selecciona tu rama")
                    }
                )

                if (ramasFiltradas.isNotEmpty()) {
                    ExposedDropdownMenu(
                        expanded = isBranchExpanded,
                        onDismissRequest = { isBranchExpanded = false },
                        modifier = Modifier
                            .heightIn(max = 220.dp)
                            .background(Color.White)
                    ) {
                        ramasFiltradas.forEach { opcion ->
                            DropdownMenuItem(
                                text = { Text(opcion, color = Color.DarkGray) },
                                onClick = {
                                    rama = opcion
                                    isBranchExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Días de estudio
            Text("Días que estudias", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color.Black)
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                AllWeekDays.forEach { day ->
                    val isSelected = day in selectedDays
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) EditBlue else EditLightBlue)
                            .clickable {
                                selectedDays = if (isSelected) {
                                    selectedDays - day
                                } else {
                                    selectedDays + day
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = day,
                            color = if (isSelected) Color.White else EditBlue,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Hora de notificación
            Text("Hora de recordatorio para estudiar", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color.Black)
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = {
                    val parts = horaEstudio.split(":")
                    val initHour = parts.getOrNull(0)?.toIntOrNull() ?: 17
                    val initMinute = parts.getOrNull(1)?.toIntOrNull() ?: 0
                    TimePickerDialog(
                        context,
                        { _, hourOfDay, minute ->
                            horaEstudio = String.format("%02d:%02d", hourOfDay, minute)
                        },
                        initHour,
                        initMinute,
                        true
                    ).show()
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.AccessTime, contentDescription = null, tint = EditBlue)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Notificar a las $horaEstudio", color = EditBlue, fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Objetivo diario
            Text("Horas de estudio al día", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color.Black)
            Text(
                text = "${dailyGoal.toInt()} ${if (dailyGoal.toInt() == 1) "hora" else "horas"}",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = EditBlue
            )
            Slider(
                value = dailyGoal,
                onValueChange = { dailyGoal = it },
                valueRange = 1f..24f,
                steps = 22,
                colors = SliderDefaults.colors(
                    thumbColor = EditBlue,
                    activeTrackColor = EditBlue,
                    inactiveTrackColor = EditLightBlue
                )
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Guardar cambios
            Button(
                onClick = {
                    val cleanUsername = username.trim()
                    if (uid == null || cleanUsername.isBlank()) {
                        errorMessage = "El nombre de usuario no puede estar vacío."
                        return@Button
                    }

                    saving = true
                    errorMessage = null

                    db.collection("users")
                        .whereEqualTo("username", cleanUsername)
                        .get()
                        .addOnSuccessListener { querySnapshot ->
                            val takenByOther = querySnapshot.documents.any { it.id != uid }
                            if (takenByOther) {
                                saving = false
                                errorMessage = "Ese nombre de usuario ya está en uso. Elige otro."
                                return@addOnSuccessListener
                            }

                            val finalPhoto = photoUri?.let {
                                uriToCompressedBase64Edit(context, it, maxWidth = 512, quality = 80)
                            } ?: existingPhoto

                            val finalBanner = bannerUri?.let {
                                uriToCompressedBase64Edit(context, it, maxWidth = 1080, quality = 76)
                            } ?: existingBanner

                            if (photoUri != null && finalPhoto == null) {
                                saving = false
                                errorMessage = "No se pudo procesar la foto de perfil."
                                return@addOnSuccessListener
                            }
                            if (bannerUri != null && finalBanner == null) {
                                saving = false
                                errorMessage = "No se pudo procesar la cabecera."
                                return@addOnSuccessListener
                            }

                            val cleanCentro = centro.trim()
                            val cleanRama = rama.trim()
                            if (cleanCentro.isNotBlank()) {
                                CatalogoEducativoRepository.registrarCentroSiNoExiste(cleanCentro)
                            }
                            val centroKey = CatalogoEducativoRepository.normalizarTexto(cleanCentro)
                            val etiquetasBusqueda = buildList {
                                if (centroKey.isNotBlank()) add(centroKey)
                                if (cleanRama.isNotBlank()) add(CatalogoEducativoRepository.normalizarTexto(cleanRama))
                            }.distinct()

                            val updates = mutableMapOf<String, Any>(
                                "nombre" to nombre.trim(),
                                "username" to cleanUsername,
                                "nivelEstudios" to nivelEstudios.trim(),
                                "centro" to cleanCentro,
                                "centroKey" to centroKey,
                                "rama" to cleanRama,
                                "etiquetasBusqueda" to etiquetasBusqueda,
                                "diasEstudio" to selectedDays,
                                "horasPorDia" to dailyGoal.toInt(),
                                "horaEstudio" to horaEstudio
                            )
                            if (!finalPhoto.isNullOrBlank()) {
                                updates["foto"] = finalPhoto
                            }
                            if (!finalBanner.isNullOrBlank()) {
                                updates["cabeceraFoto"] = finalBanner
                            }

                            db.collection("users").document(uid)
                                .set(updates, SetOptions.merge())
                                .addOnSuccessListener {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                                        != PackageManager.PERMISSION_GRANTED
                                    ) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                    StudyReminderScheduler.scheduleReminder(context, horaEstudio, selectedDays)
                                    saving = false
                                    Toast.makeText(context, "Perfil actualizado", Toast.LENGTH_SHORT).show()
                                    onSave(cleanUsername, photoUri, dailyGoal)
                                }
                                .addOnFailureListener {
                                    saving = false
                                    errorMessage = "No se pudieron guardar los cambios."
                                }
                        }
                        .addOnFailureListener {
                            saving = false
                            errorMessage = "Error al comprobar el nombre de usuario."
                        }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EditBlue),
                enabled = username.isNotBlank() && !saving && !deleting
            ) {
                if (saving) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
                } else {
                    Text("Guardar cambios", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Cancelar",
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .clickable { onCancel() }
                    .padding(8.dp),
                color = Color.Gray,
                fontWeight = FontWeight.Medium
            )

            errorMessage?.let {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = it,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }

            Spacer(modifier = Modifier.height(28.dp))
            HorizontalDivider(color = Color(0xFFEEEEEE))
            Spacer(modifier = Modifier.height(16.dp))

            // Eliminar cuenta permanentemente
            OutlinedButton(
                onClick = {
                    confirmEmail = auth.currentUser?.email ?: ""
                    confirmPassword = ""
                    deleteDialogError = null
                    showDeleteDialog = true
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .border(1.dp, Color(0xFFE53935), RoundedCornerShape(12.dp)),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFE53935)),
                enabled = !saving && !deleting
            ) {
                Icon(Icons.Default.DeleteForever, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Eliminar cuenta permanentemente", fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(80.dp))
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = {
                if (!deleting) showDeleteDialog = false
            },
            shape = RoundedCornerShape(20.dp),
            containerColor = Color.White,
            title = {
                Text(
                    text = "Eliminar cuenta permanentemente",
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFE53935)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Esta acción es irreversible: se borrarán tu perfil, tus manzanas, tus sesiones de estudio y tus salas. Para verificar que eres tú, confirma tus credenciales:",
                        fontSize = 13.sp,
                        color = Color.DarkGray
                    )

                    if (tienePassword) {
                        OutlinedTextField(
                            value = confirmEmail,
                            onValueChange = {
                                confirmEmail = it
                                deleteDialogError = null
                            },
                            label = { Text("Correo electrónico") },
                            singleLine = true,
                            enabled = !deleting,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )

                        OutlinedTextField(
                            value = confirmPassword,
                            onValueChange = {
                                confirmPassword = it
                                deleteDialogError = null
                            },
                            label = { Text("Contraseña") },
                            singleLine = true,
                            enabled = !deleting,
                            visualTransformation = if (showConfirmPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            trailingIcon = {
                                IconButton(onClick = { showConfirmPassword = !showConfirmPassword }) {
                                    Icon(
                                        imageVector = if (showConfirmPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = "Mostrar contraseña"
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                    } else {
                        val nombreProveedor = when (socialProviderId) {
                            "google.com" -> "Google"
                            "facebook.com" -> "Facebook"
                            else -> "tu proveedor de acceso"
                        }
                        Text(
                            text = "Tu cuenta está vinculada con $nombreProveedor (${auth.currentUser?.email ?: ""}). Pulsa «Verificar y eliminar» para confirmar tu identidad.",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.Black
                        )
                    }

                    deleteDialogError?.let { err ->
                        Text(
                            text = err,
                            color = Color(0xFFE53935),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        deleting = true
                        deleteDialogError = null

                        if (tienePassword) {
                            authRepository.eliminarCuentaConEmailYPassword(
                                emailConfirmado = confirmEmail,
                                password = confirmPassword
                            ) { exito, mensajeError ->
                                deleting = false
                                if (exito) {
                                    showDeleteDialog = false
                                    Toast.makeText(context, "Cuenta eliminada permanentemente", Toast.LENGTH_SHORT).show()
                                    onAccountDeleted()
                                } else {
                                    deleteDialogError = mensajeError
                                }
                            }
                        } else if (activity != null && socialProviderId != null) {
                            authRepository.eliminarCuentaConProveedorSocial(
                                activity = activity,
                                providerId = socialProviderId
                            ) { exito, mensajeError ->
                                deleting = false
                                if (exito) {
                                    showDeleteDialog = false
                                    Toast.makeText(context, "Cuenta eliminada permanentemente", Toast.LENGTH_SHORT).show()
                                    onAccountDeleted()
                                } else {
                                    deleteDialogError = mensajeError
                                }
                            }
                        } else {
                            deleting = false
                            deleteDialogError = "No se pudo verificar el método de acceso."
                        }
                    },
                    enabled = !deleting && (!tienePassword || (confirmEmail.isNotBlank() && confirmPassword.isNotBlank())),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE53935)),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    if (deleting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(
                            text = if (tienePassword) "Eliminar permanentemente" else "Verificar y eliminar",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteDialog = false },
                    enabled = !deleting
                ) {
                    Text("Cancelar", color = Color.Gray)
                }
            }
        )
    }
}