package com.example.estudiamentes.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.estudiamentes.data.StudyStats
import com.example.estudiamentes.data.StudyStatsRepository
import com.example.estudiamentes.ui.archivos.ApunteGeneral
import com.example.estudiamentes.ui.archivos.ArchivosRepository
import com.example.estudiamentes.ui.archivos.DialogoConfirmarAccionArchivo
import com.example.estudiamentes.ui.archivos.DialogoPrevisualizarFoto
import com.example.estudiamentes.ui.archivos.DialogoVisorPdfPantallaCompleta
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ceil

data class NotificacionApunte(
    val id: String = "",
    val tipo: String = "FAVORITO",
    val emisorNombre: String = "",
    val apunteTitulo: String = "",
    val timestamp: Long = 0L
)

private fun uriToCompressedBase64(
    context: android.content.Context,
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

private fun base64ToBitmap(base64: String?): Bitmap? {
    if (base64.isNullOrBlank()) return null
    return try {
        val clean = base64.replace("\\s".toRegex(), "")
        val decoded = Base64.decode(clean, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(decoded, 0, decoded.size)
    } catch (_: Exception) {
        null
    }
}

@Composable
fun ProfileScreen(
    paddingValues: PaddingValues = PaddingValues(0.dp),
    onEditProfile: () -> Unit = {},
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val db = remember { FirebaseFirestore.getInstance() }
    val archivosRepo = remember { ArchivosRepository(db) }
    val uid = FirebaseAuth.getInstance().currentUser?.uid

    var nombre by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("Cargando...") }
    var photoUrl by remember { mutableStateOf<String?>(null) }
    var cabeceraBase64 by remember { mutableStateOf<String?>(null) }
    var centro by remember { mutableStateOf("") }
    var nivelEstudios by remember { mutableStateOf("") }
    var rama by remember { mutableStateOf("") }
    var manzanas by remember { mutableIntStateOf(0) }
    var rachaDias by remember { mutableIntStateOf(0) }
    var horaEstudio by remember { mutableStateOf("") }
    var diasEstudio by remember { mutableStateOf<List<String>>(emptyList()) }

    var stats by remember { mutableStateOf<StudyStats?>(null) }
    var misArchivos by remember { mutableStateOf<List<ApunteGeneral>>(emptyList()) }
    var notificaciones by remember { mutableStateOf<List<NotificacionApunte>>(emptyList()) }

    var fotoFallback by remember { mutableStateOf<ApunteGeneral?>(null) }
    var pdfFallback by remember { mutableStateOf<ApunteGeneral?>(null) }
    var archivoABorrar by remember { mutableStateOf<ApunteGeneral?>(null) }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null && uid != null) {
            val b64 = uriToCompressedBase64(context, uri, maxWidth = 512, quality = 80)
            if (b64 != null) {
                photoUrl = b64
                db.collection("users").document(uid)
                    .set(mapOf("foto" to b64), SetOptions.merge())
                    .addOnSuccessListener {
                        Toast.makeText(context, "Foto de perfil actualizada", Toast.LENGTH_SHORT).show()
                    }
            }
        }
    }

    val bannerPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null && uid != null) {
            val b64 = uriToCompressedBase64(context, uri, maxWidth = 1080, quality = 76)
            if (b64 != null) {
                cabeceraBase64 = b64
                db.collection("users").document(uid)
                    .set(mapOf("cabeceraFoto" to b64), SetOptions.merge())
                    .addOnSuccessListener {
                        Toast.makeText(context, "Cabecera actualizada", Toast.LENGTH_SHORT).show()
                    }
            }
        }
    }

    DisposableEffect(uid) {
        if (uid == null) {
            username = "Usuario"
            return@DisposableEffect onDispose {}
        }

        val userListener = db.collection("users").document(uid)
            .addSnapshotListener { document, _ ->
                if (document != null && document.exists()) {
                    nombre = document.getString("nombre") ?: document.getString("name") ?: ""
                    username = document.getString("username") ?: "Usuario"
                    photoUrl = document.getString("foto")
                    cabeceraBase64 = document.getString("cabeceraFoto")
                    centro = document.getString("centro") ?: ""
                    nivelEstudios = document.getString("nivelEstudios") ?: ""
                    rama = document.getString("rama") ?: ""
                    manzanas = document.getLong("manzanas")?.toInt() ?: 0
                    rachaDias = document.getLong("rachaDias")?.toInt() ?: 0
                    horaEstudio = document.getString("horaEstudio") ?: ""
                    diasEstudio = (document.get("diasEstudio") as? List<*>)
                        ?.filterIsInstance<String>() ?: emptyList()
                }
            }

        val apuntesListener = archivosRepo.observarApuntes { todos ->
            misArchivos = todos.filter { it.autorId == uid }
        }

        val notifListener = db.collection("users").document(uid)
            .collection("notificaciones")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, _ ->
                notificaciones = snapshot?.documents?.map { doc ->
                    NotificacionApunte(
                        id = doc.id,
                        tipo = doc.getString("tipo") ?: "FAVORITO",
                        emisorNombre = doc.getString("emisorNombre") ?: "Un estudiante",
                        apunteTitulo = doc.getString("apunteTitulo") ?: "tu apunte",
                        timestamp = doc.getLong("timestamp") ?: 0L
                    )
                } ?: emptyList()
            }

        StudyStatsRepository().obtenerEstadisticas { resultado ->
            stats = resultado
        }

        onDispose {
            userListener.remove()
            apuntesListener.remove()
            notifListener.remove()
        }
    }

    if (fotoFallback != null) {
        DialogoPrevisualizarFoto(
            apunte = fotoFallback!!,
            onDismiss = { fotoFallback = null }
        )
    }

    if (pdfFallback != null) {
        DialogoVisorPdfPantallaCompleta(
            apunte = pdfFallback!!,
            onDismiss = { pdfFallback = null }
        )
    }

    if (archivoABorrar != null && uid != null) {
        val objetivo = archivoABorrar!!
        DialogoConfirmarAccionArchivo(
            apunte = objetivo,
            esPropio = true,
            onDismiss = { archivoABorrar = null },
            onConfirm = {
                archivoABorrar = null
                archivosRepo.borrarApunte(
                    uid = uid,
                    apunteId = objetivo.id,
                    onSuccess = {
                        Toast.makeText(context, "Archivo eliminado", Toast.LENGTH_SHORT).show()
                    },
                    onError = { msg ->
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                )
            }
        )
    }

    val dailyHours = stats?.segundosPorDia?.map { it / 3600f } ?: List(7) { 0f }
    val dailyGoal = stats?.horasPorDia?.toFloat() ?: 0f

    val lineaRamaNivel = remember(rama, nivelEstudios) {
        listOf(rama.trim(), nivelEstudios.trim())
            .filter { it.isNotBlank() }
            .joinToString(" · ")
    }

    val bannerBitmap = remember(cabeceraBase64) { base64ToBitmap(cabeceraBase64) }
    val avatarBitmap = remember(photoUrl) {
        if (photoUrl != null && !photoUrl!!.startsWith("http")) base64ToBitmap(photoUrl) else null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF5F7FA))
            .padding(paddingValues)
            .verticalScroll(rememberScrollState())
            .padding(bottom = 28.dp)
    ) {
        // Barra superior
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Perfil",
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold,
                color = BluePrimary
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onLogout) {
                    Text(
                        text = "Cerrar sesión",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                }
                TextButton(onClick = onEditProfile) {
                    Text(
                        text = "Editar perfil",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = BluePrimary
                    )
                }
            }
        }

        // Cabecera + Avatar centrado superpuesto
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Foto de cabecera
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(128.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            brush = Brush.horizontalGradient(
                                colors = listOf(Color(0xFF90CAF9), Color(0xFF42A5F5))
                            )
                        )
                        .clickable { bannerPicker.launch("image/*") }
                ) {
                    if (bannerBitmap != null) {
                        Image(
                            bitmap = bannerBitmap.asImageBitmap(),
                            contentDescription = "Foto de cabecera",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }

                    Surface(
                        onClick = { bannerPicker.launch("image/*") },
                        shape = RoundedCornerShape(12.dp),
                        color = Color.Black.copy(alpha = 0.42f),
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
                                text = "Cabecera",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(52.dp))

                // Nombre, usuario, rama y universidad
                if (nombre.isNotBlank()) {
                    Text(
                        text = nombre,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "@$username",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF64748B),
                        textAlign = TextAlign.Center
                    )
                } else {
                    Text(
                        text = username,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark,
                        textAlign = TextAlign.Center
                    )
                }

                if (lineaRamaNivel.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = lineaRamaNivel,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextDark.copy(alpha = 0.85f),
                        textAlign = TextAlign.Center
                    )
                }

                if (centro.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = centro,
                        fontSize = 13.sp,
                        color = Color(0xFF64748B),
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Avatar centrado sobre el borde inferior de la cabecera
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 80.dp)
                    .size(94.dp)
                    .clickable { avatarPicker.launch("image/*") }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(Color(0xFFD7EDFF))
                        .border(3.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (avatarBitmap != null) {
                        Image(
                            bitmap = avatarBitmap.asImageBitmap(),
                            contentDescription = "Foto de perfil",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else if (!photoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = photoUrl,
                            contentDescription = "Foto de perfil",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = "Foto de perfil predeterminada",
                            modifier = Modifier.size(50.dp),
                            tint = BluePrimary
                        )
                    }
                }

                Surface(
                    onClick = { avatarPicker.launch("image/*") },
                    shape = CircleShape,
                    color = BluePrimary,
                    border = BorderStroke(2.dp, Color.White),
                    modifier = Modifier
                        .size(28.dp)
                        .align(Alignment.BottomEnd)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Cambiar foto de perfil",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Métricas limpias (Manzanas · Racha · Recordatorio)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(18.dp),
            color = Color.White,
            border = BorderStroke(1.dp, Color(0xFFE2E8F0))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp, horizontal = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = manzanas.toString(),
                        fontSize = 21.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextDark
                    )
                    Text(
                        text = "Manzanas",
                        fontSize = 12.sp,
                        color = Color(0xFF64748B)
                    )
                }

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(32.dp)
                        .background(Color(0xFFE2E8F0))
                )

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$rachaDias d",
                        fontSize = 21.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextDark
                    )
                    Text(
                        text = "Racha",
                        fontSize = 12.sp,
                        color = Color(0xFF64748B)
                    )
                }

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(32.dp)
                        .background(Color(0xFFE2E8F0))
                )

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (horaEstudio.isNotBlank()) horaEstudio else "Sin aviso",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = BluePrimary
                    )
                    Text(
                        text = if (diasEstudio.isNotEmpty()) diasEstudio.joinToString(" · ") else "Días de estudio",
                        fontSize = 11.sp,
                        color = Color(0xFF64748B)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Gráfica semanal
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "Horas de estudio en la semana",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = BluePrimary
                )

                Spacer(modifier = Modifier.height(20.dp))

                WeeklyStudyChart(
                    dailyHours = dailyHours,
                    dailyGoal = dailyGoal
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Notificaciones de valoraciones y favoritos recibidos
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = BluePrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Actividad en tus apuntes (${notificaciones.size})",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                    }

                    if (notificaciones.isNotEmpty() && uid != null) {
                        Text(
                            text = "Limpiar",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = BluePrimary,
                            modifier = Modifier.clickable {
                                notificaciones.forEach { notif ->
                                    db.collection("users").document(uid)
                                        .collection("notificaciones").document(notif.id).delete()
                                }
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (notificaciones.isEmpty()) {
                    Text(
                        text = "Cuando alguien dé Me gusta, No me gusta o guarde tus apuntes en favoritos, te avisaremos aquí.",
                        fontSize = 13.sp,
                        color = Color.Gray
                    )
                } else {
                    notificaciones.take(8).forEach { notif ->
                        val fecha = remember(notif.timestamp) {
                            if (notif.timestamp > 0L) {
                                SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date(notif.timestamp))
                            } else ""
                        }

                        val (emoji, textoAccion, bgColor) = when (notif.tipo) {
                            "LIKE" -> Triple(
                                "👍",
                                "${notif.emisorNombre} dio Me gusta a \"${notif.apunteTitulo}\"",
                                Color(0xFFE8F5E9)
                            )
                            "DISLIKE" -> Triple(
                                "👎",
                                "${notif.emisorNombre} dio No me gusta a \"${notif.apunteTitulo}\"",
                                Color(0xFFFFEBEE)
                            )
                            else -> Triple(
                                "⭐",
                                "${notif.emisorNombre} añadió a favoritos \"${notif.apunteTitulo}\"",
                                Color(0xFFFFFBEB)
                            )
                        }

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = bgColor
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = emoji, fontSize = 16.sp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = textoAccion,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = TextDark
                                    )
                                    if (fecha.isNotBlank()) {
                                        Text(text = fecha, fontSize = 11.sp, color = Color.Gray)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Mis archivos subidos
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.FolderShared,
                        contentDescription = null,
                        tint = BluePrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Mis archivos subidos (${misArchivos.size})",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (misArchivos.isEmpty()) {
                    Text(
                        text = "Aún no has subido ningún archivo o enlace.",
                        fontSize = 13.sp,
                        color = Color.Gray
                    )
                } else {
                    misArchivos.forEach { apunte ->
                        val (icono, colorIcono) = when (apunte.tipo) {
                            "FOTO" -> Icons.Default.Image to BluePrimary
                            "PDF" -> Icons.Default.PictureAsPdf to Color(0xFFE05252)
                            else -> Icons.Default.Link to Color(0xFF2E7D32)
                        }

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable {
                                    archivosRepo.abrirApunteConSistema(
                                        context = context,
                                        apunte = apunte,
                                        onFallbackFoto = { fotoFallback = it },
                                        onFallbackPdf = { pdfFallback = it }
                                    )
                                },
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFF8FAFC),
                            border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = icono,
                                    contentDescription = apunte.tipo,
                                    tint = colorIcono,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = apunte.titulo,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TextDark,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            imageVector = if (apunte.esPublico) Icons.Default.Public else Icons.Default.Lock,
                                            contentDescription = null,
                                            tint = Color.Gray,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        if (apunte.etiqueta.isNotBlank()) {
                                            Text(
                                                text = "${apunte.categoria} • ${apunte.etiqueta}",
                                                fontSize = 11.sp,
                                                color = Color.Gray,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                        }
                                        Text(
                                            text = "👍 ${apunte.likesIds.size}   👎 ${apunte.dislikesIds.size}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = TextDark
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { archivoABorrar = apunte },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = "Borrar",
                                        tint = Color(0xFFE05252),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WeeklyStudyChart(
    dailyHours: List<Float>,
    dailyGoal: Float
) {
    val days = listOf("L", "M", "X", "J", "V", "S", "D")

    val maxObserved = dailyHours.maxOrNull() ?: 0f
    val maxHours = ceil(
        maxOf(dailyGoal, maxObserved, 1f)
    ).coerceAtLeast(1f)

    val numberOfHours = maxHours.toInt()

    val chartColor = BluePrimary
    val notebookBlue = BlueLight
    val pointYellow = Color(0xFFFFF9A1)

    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(30.dp)
                    .fillMaxHeight()
            ) {
                for (hour in 0..numberOfHours) {
                    val yPosition = 1f - (hour / maxHours)

                    Text(
                        text = hour.toString(),
                        fontSize = 11.sp,
                        color = chartColor,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .offset(y = 210.dp * yPosition - 8.dp)
                    )
                }
            }

            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                val rightSpace = 12.dp.toPx()
                val chartWidth = size.width - rightSpace
                val chartHeight = size.height

                for (hour in 0..numberOfHours) {
                    val y = chartHeight * (1f - hour / maxHours)

                    drawLine(
                        color = notebookBlue,
                        start = Offset(0f, y),
                        end = Offset(chartWidth, y),
                        strokeWidth = 1.5.dp.toPx()
                    )
                }

                if (dailyGoal > 0f && dailyGoal <= maxHours) {
                    val goalY = chartHeight * (1f - dailyGoal / maxHours)

                    drawLine(
                        color = Color(0xFF70D4B8),
                        start = Offset(0f, goalY),
                        end = Offset(chartWidth, goalY),
                        strokeWidth = 2.dp.toPx()
                    )
                }

                val points = dailyHours.take(7).mapIndexed { index, hours ->
                    val x = chartWidth * index / 6f
                    val y = chartHeight * (1f - hours.coerceIn(0f, maxHours) / maxHours)
                    Offset(x, y)
                }

                val path = Path().apply {
                    points.forEachIndexed { index, point ->
                        if (index == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y)
                    }
                }

                if (points.size > 1) {
                    drawPath(
                        path = path,
                        color = chartColor,
                        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                points.forEach { point ->
                    drawCircle(color = pointYellow, radius = 6.dp.toPx(), center = point)
                    drawCircle(
                        color = chartColor,
                        radius = 6.dp.toPx(),
                        center = point,
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 30.dp, end = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            days.forEach { day ->
                Text(
                    text = day,
                    color = chartColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(pointYellow)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(text = "Horas estudiadas", fontSize = 11.sp, color = TextDark)
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .width(16.dp)
                        .height(3.dp)
                        .background(Color(0xFF70D4B8))
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(text = "Objetivo diario", fontSize = 11.sp, color = TextDark)
            }
        }
    }
}