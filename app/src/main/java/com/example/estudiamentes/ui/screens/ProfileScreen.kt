package com.example.estudiamentes.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF5F7FA))
            .padding(paddingValues)
            .verticalScroll(rememberScrollState())
            .padding(bottom = 28.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Perfil",
                fontSize = 36.sp,
                fontWeight = FontWeight.ExtraBold,
                color = BluePrimary
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onLogout) {
                Text(
                    text = "Cerrar sesión",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
            }

            TextButton(onClick = onEditProfile) {
                Text(
                    text = "Editar perfil",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = BluePrimary
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(86.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFD7EDFF)),
                contentAlignment = Alignment.Center
            ) {
                if (!photoUrl.isNullOrBlank()) {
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
                        modifier = Modifier.size(52.dp),
                        tint = BluePrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (nombre.isNotBlank()) {
                Text(
                    text = nombre,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
                Text(
                    text = "@$username",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF5A6B87)
                )
            } else {
                Text(
                    text = username,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextDark
                )
            }

            if (centro.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "🏫 $centro",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = BluePrimary
                )
            }

            if (nivelEstudios.isNotBlank() || rama.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (nivelEstudios.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color(0xFFE3F2FD)
                        ) {
                            Text(
                                text = nivelEstudios,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = BluePrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                    }
                    if (rama.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color(0xFFE8F5E9)
                        ) {
                            Text(
                                text = rama,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF2E7D32),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Tarjeta de Manzanas, Racha y Recordatorio
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp, horizontal = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = "🍎 $manzanas", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = TextDark)
                    Text(text = "Manzanas", fontSize = 12.sp, color = Color.Gray)
                }

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(32.dp)
                        .background(Color(0xFFECEFF1))
                )

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = "🔥 $rachaDias d", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = TextDark)
                    Text(text = "Racha", fontSize = 12.sp, color = Color.Gray)
                }

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(32.dp)
                        .background(Color(0xFFECEFF1))
                )

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (horaEstudio.isNotBlank()) "⏰ $horaEstudio" else "⏰ Sin aviso",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = BluePrimary
                    )
                    Text(
                        text = if (diasEstudio.isNotEmpty()) diasEstudio.joinToString("·") else "Configurar",
                        fontSize = 11.sp,
                        color = Color.Gray
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Gráfica semanal
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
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
                .padding(horizontal = 24.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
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

        // Mis archivos subidos (con contadores de likes y dislikes)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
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