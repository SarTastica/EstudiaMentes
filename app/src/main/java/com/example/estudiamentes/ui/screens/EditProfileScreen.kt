package com.example.estudiamentes.ui.screens

import android.Manifest
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.estudiamentes.notifications.StudyReminderScheduler
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage

private val EditBlue = Color(0xFF1E88E5)
private val EditLightBlue = Color(0xFFE2F4FF)
private val AllWeekDays = listOf("L", "M", "X", "J", "V", "S", "D")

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
    val auth = remember { FirebaseAuth.getInstance() }
    val db = remember { FirebaseFirestore.getInstance() }
    val storage = remember { FirebaseStorage.getInstance() }
    val uid = auth.currentUser?.uid

    var nombre by remember { mutableStateOf("") }
    var username by remember { mutableStateOf(currentUsername) }
    var nivelEstudios by remember { mutableStateOf("") }
    var rama by remember { mutableStateOf("") }
    var selectedDays by remember { mutableStateOf(listOf("L", "M", "X", "J", "V")) }
    var horaEstudio by remember { mutableStateOf("17:00") }

    var existingPhotoUrl by remember { mutableStateOf(currentPhotoUrl) }
    var photoUri by remember { mutableStateOf<Uri?>(null) }
    var dailyGoal by remember { mutableFloatStateOf(currentDailyGoal.coerceIn(1f, 24f)) }

    var loading by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        photoUri = uri
    }

    LaunchedEffect(uid) {
        if (uid == null) {
            errorMessage = "No hay una sesión iniciada."
            loading = false
            return@LaunchedEffect
        }

        db.collection("users").document(uid).get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    nombre = document.getString("nombre") ?: document.getString("name") ?: ""
                    username = document.getString("username") ?: ""
                    nivelEstudios = document.getString("nivelEstudios") ?: ""
                    rama = document.getString("rama") ?: ""
                    existingPhotoUrl = document.getString("foto")
                    horaEstudio = document.getString("horaEstudio")?.takeIf { it.contains(":") } ?: "17:00"
                    val daysFromDb = (document.get("diasEstudio") as? List<*>)?.filterIsInstance<String>()
                    if (!daysFromDb.isNullOrEmpty()) selectedDays = daysFromDb
                    dailyGoal = (document.getDouble("horasPorDia")?.toFloat()
                        ?: currentDailyGoal).coerceIn(1f, 24f)
                }
                loading = false
            }
            .addOnFailureListener {
                errorMessage = "No se pudieron cargar tus datos."
                loading = false
            }
    }

    fun persistProfileUpdates(finalPhotoUrl: String?) {
        if (uid == null) return
        val cleanUsername = username.trim()
        val updates = mutableMapOf<String, Any?>(
            "nombre" to nombre.trim(),
            "username" to cleanUsername,
            "nivelEstudios" to nivelEstudios.trim(),
            "rama" to rama.trim(),
            "diasEstudio" to selectedDays,
            "horasPorDia" to dailyGoal.toInt(),
            "horaEstudio" to horaEstudio
        )
        if (finalPhotoUrl != null) {
            updates["foto"] = finalPhotoUrl
        }

        db.collection("users").document(uid).update(updates)
            .addOnSuccessListener {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED
                ) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                StudyReminderScheduler.scheduleReminder(context, horaEstudio, selectedDays)
                saving = false
                onSave(cleanUsername, photoUri, dailyGoal)
            }
            .addOnFailureListener {
                saving = false
                errorMessage = "No se pudieron guardar los cambios."
            }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
    ) {
        Text(
            text = "Editar perfil",
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            color = EditBlue
        )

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
            Spacer(modifier = Modifier.height(24.dp))

            // Foto de perfil
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(110.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFD7EDFF))
                        .clickable { photoPicker.launch("image/*") },
                    contentAlignment = Alignment.Center
                ) {
                    if (photoUri != null || !existingPhotoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = photoUri ?: existingPhotoUrl,
                            contentDescription = "Foto de perfil",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = "Foto predeterminada",
                            modifier = Modifier.size(68.dp),
                            tint = EditBlue
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Añadir o cambiar foto",
                    color = EditBlue,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { photoPicker.launch("image/*") }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Nombre (puede repetirse)
            Text("Nombre", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color.Black)
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = nombre,
                onValueChange = { nombre = it; errorMessage = null },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                placeholder = { Text("Tu nombre real o apodo") }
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

            // Estudios
            Text("Tus estudios", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color.Black)
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = nivelEstudios,
                onValueChange = { nivelEstudios = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                placeholder = { Text("Ej. Grado en Ingeniería Informática / Bachillerato") }
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Rama
            Text("Tu rama", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color.Black)
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = rama,
                onValueChange = { rama = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                placeholder = { Text("Ej. Ciencias e Ingeniería / Salud / Humanidades") }
            )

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

            // Guardar cambios (comprobando unicidad de username)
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
                            } else if (photoUri != null) {
                                val photoRef = storage.reference.child("profile_photos/$uid.jpg")
                                photoRef.putFile(photoUri!!)
                                    .continueWithTask { task ->
                                        if (!task.isSuccessful) throw task.exception!!
                                        photoRef.downloadUrl
                                    }
                                    .addOnSuccessListener { downloadUri ->
                                        persistProfileUpdates(downloadUri.toString())
                                    }
                                    .addOnFailureListener {
                                        saving = false
                                        errorMessage = "Error al subir la foto de perfil."
                                    }
                            } else {
                                persistProfileUpdates(null)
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

            // Eliminar cuenta por completo
            OutlinedButton(
                onClick = { showDeleteDialog = true },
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

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("¿Eliminar cuenta por completo?") },
            text = {
                Text("Se borrarán tu perfil, tus manzanas, tus tareas y tu acceso a EstudiaMentes. Esta acción no se puede deshacer.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        val user = auth.currentUser ?: return@TextButton
                        deleting = true
                        db.collection("users").document(user.uid).delete()
                            .addOnCompleteListener {
                                storage.reference.child("profile_photos/${user.uid}.jpg").delete()
                                user.delete()
                                    .addOnSuccessListener {
                                        deleting = false
                                        onAccountDeleted()
                                    }
                                    .addOnFailureListener {
                                        deleting = false
                                        errorMessage = "Por seguridad, cierra sesión y vuelve a entrar antes de eliminar tu cuenta."
                                    }
                            }
                    }
                ) {
                    Text("Eliminar", color = Color(0xFFE53935), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}