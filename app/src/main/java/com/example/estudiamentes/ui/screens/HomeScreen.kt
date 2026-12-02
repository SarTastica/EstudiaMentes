package com.example.estudiamentes.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.estudiamentes.data.StudyStats
import com.example.estudiamentes.data.StudyStatsRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.util.Calendar
import java.util.Locale

private val HomeBackground = Color(0xFFF5F7FA)
private val HomeBlue = Color(0xFF5A9BFF)
private val HomeDark = Color(0xFF1A1F36)
private val HomeMint = Color(0xFF70D4B8)
private val HomeLightBlue = Color(0xFFE8F1FF)

private val weekDays = listOf("L", "M", "X", "J", "V", "S", "D")
private val weekDayCodes = listOf("L", "M", "X", "J", "V", "S", "D")

private fun formatStudyTime(totalSeconds: Long): String {
    val totalMinutes = (totalSeconds + 59) / 60

    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60

    return when {
        hours > 0 -> "${hours}h ${minutes} min"
        else -> "${minutes} min"
    }
}

private fun formatHoursLabel(hours: Double): String {
    return if (hours % 1.0 == 0.0) {
        hours.toInt().toString()
    } else {
        String.format(Locale.getDefault(), "%.1f", hours)
    }
}

private fun decodeHomeBase64Bitmap(raw: String?): Bitmap? {
    if (raw.isNullOrBlank() || raw.startsWith("http")) return null
    return try {
        val clean = raw.replace("\\s".toRegex(), "")
        val bytes = Base64.decode(clean, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    } catch (_: Exception) {
        null
    }
}

private fun currentDayCode(): String {
    return when (Calendar.getInstance().get(Calendar.DAY_OF_WEEK)) {
        Calendar.MONDAY -> "L"
        Calendar.TUESDAY -> "M"
        Calendar.WEDNESDAY -> "X"
        Calendar.THURSDAY -> "J"
        Calendar.FRIDAY -> "V"
        Calendar.SATURDAY -> "S"
        Calendar.SUNDAY -> "D"
        else -> ""
    }
}

@Composable
fun HomeScreen(
    paddingValues: PaddingValues = PaddingValues(0.dp),
    onContinue: () -> Unit = {},
    onNavigateToProfile: () -> Unit = {}
) {
    var displayName by remember { mutableStateOf("Usuario") }
    var photoValue by remember { mutableStateOf<String?>(null) }
    var stats by remember { mutableStateOf<StudyStats?>(null) }

    val uid = FirebaseAuth.getInstance().currentUser?.uid

    DisposableEffect(uid) {
        if (uid == null) {
            displayName = "Usuario"
            photoValue = null
            stats = null
            return@DisposableEffect onDispose {}
        }

        val userListener = FirebaseFirestore.getInstance()
            .collection("users")
            .document(uid)
            .addSnapshotListener { document, _ ->
                if (document != null && document.exists()) {
                    val nombreGenerico = document.getString("nombre")?.trim()
                    val nameFallback = document.getString("name")?.trim()
                    val userFallback = document.getString("username")?.trim()

                    displayName = when {
                        !nombreGenerico.isNullOrBlank() -> nombreGenerico
                        !nameFallback.isNullOrBlank() -> nameFallback
                        !userFallback.isNullOrBlank() -> userFallback
                        else -> "Usuario"
                    }
                    photoValue = document.getString("foto")
                }
            }

        StudyStatsRepository().obtenerEstadisticas { resultado ->
            stats = resultado
        }

        onDispose {
            userListener.remove()
        }
    }

    val avatarBitmap = remember(photoValue) { decodeHomeBase64Bitmap(photoValue) }

    val segundosHoy = stats?.segundosHoy ?: 0L
    val horasObjetivo = stats?.horasPorDia ?: 0.0
    val diasSeleccionados = stats?.diasEstudio
        ?.map { it.uppercase() }
        ?.toSet()
        ?: emptySet()

    val codigoHoy = currentDayCode()
    val hoyTieneObjetivo = codigoHoy in diasSeleccionados

    val objetivoDiarioSegundos = if (hoyTieneObjetivo) {
        (horasObjetivo * 3600).toLong()
    } else {
        0L
    }

    val progresoDiario = if (objetivoDiarioSegundos > 0L) {
        (segundosHoy.toFloat() / objetivoDiarioSegundos)
            .coerceIn(0f, 1f)
    } else {
        0f
    }

    val segundosRestantes = (objetivoDiarioSegundos - segundosHoy)
        .coerceAtLeast(0L)

    val segundosPorDia = stats?.segundosPorDia ?: List(7) { 0L }
    val totalSemanal = segundosPorDia.sum()

    val diasConObjetivo = weekDayCodes.count { it in diasSeleccionados }
    val objetivoSemanalSegundos =
        (horasObjetivo * 3600 * diasConObjetivo).toLong()

    val progresoSemanal = if (objetivoSemanalSegundos > 0L) {
        (totalSemanal.toFloat() / objetivoSemanalSegundos)
            .coerceIn(0f, 1f)
    } else {
        0f
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HomeBackground)
            .padding(paddingValues)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {

        // 1. SALUDO Y FOTO DE PERFIL
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Hola, $displayName",
                fontSize = 30.sp,
                fontWeight = FontWeight.ExtraBold,
                color = HomeDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(HomeBlue)
                    .clickable { onNavigateToProfile() },
                contentAlignment = Alignment.Center
            ) {
                if (avatarBitmap != null) {
                    Image(
                        bitmap = avatarBitmap.asImageBitmap(),
                        contentDescription = "Foto de perfil",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else if (!photoValue.isNullOrBlank()) {
                    AsyncImage(
                        model = photoValue,
                        contentDescription = "Foto de perfil",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Text(
                        text = displayName.firstOrNull()?.uppercaseChar()?.toString() ?: "U",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }

        // 2. ESTUDIO DE HOY
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(
                containerColor = HomeLightBlue
            ),
            elevation = CardDefaults.cardElevation(4.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {

                // Círculo de progreso diario
                Box(
                    modifier = Modifier.size(116.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawArc(
                            color = Color(0xFFC9DFFF),
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(
                                width = 11.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        )

                        drawArc(
                            color = HomeBlue,
                            startAngle = -90f,
                            sweepAngle = 360f * progresoDiario,
                            useCenter = false,
                            style = Stroke(
                                width = 11.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        )
                    }

                    Text(
                        text = formatStudyTime(segundosHoy),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = HomeDark
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Estudio de hoy",
                        fontSize = 19.sp,
                        color = HomeDark,
                        fontWeight = FontWeight.Medium
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "Tiempo restante:",
                        fontSize = 12.sp,
                        color = Color(0xFF52627A)
                    )

                    Text(
                        text = if (!hoyTieneObjetivo) {
                            "Día libre"
                        } else {
                            formatStudyTime(segundosRestantes)
                        },
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF304967)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = onContinue,
                        shape = RoundedCornerShape(30.dp),
                        contentPadding = PaddingValues(
                            horizontal = 18.dp,
                            vertical = 7.dp
                        ),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFC9DFFF),
                            contentColor = Color(0xFF1756A9)
                        )
                    ) {
                        Text(
                            text = "Continuar",
                            fontSize = 12.sp
                        )
                    }
                }

                Text(
                    text = "📚",
                    fontSize = 32.sp
                )
            }
        }

        // 3. RENDIMIENTO SEMANAL
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color.White
            ),
            elevation = CardDefaults.cardElevation(4.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Rendimiento semanal",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = HomeDark
                    )

                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(HomeLightBlue)
                            .padding(horizontal = 11.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = "${formatStudyTime(totalSemanal)} / " +
                                    "${formatStudyTime(objetivoSemanalSegundos)}",
                            fontSize = 10.sp,
                            color = Color(0xFF1756A9)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Barra del objetivo semanal
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(9.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFE1F8F8))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progresoSemanal)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(HomeMint)
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Barras de tiempo real por día
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    weekDays.forEachIndexed { index, day ->
                        val segundosDia = segundosPorDia.getOrElse(index) { 0L }

                        val objetivoDia = (horasObjetivo * 3600).toLong()

                        val progresoDia = if (objetivoDia > 0L) {
                            (segundosDia.toFloat() / objetivoDia)
                                .coerceIn(0f, 1f)
                        } else {
                            0f
                        }

                        val diaSeleccionado =
                            weekDayCodes[index] in diasSeleccionados

                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(19.dp)
                                    .height(72.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFE2F4FF))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .fillMaxHeight(progresoDia)
                                        .clip(CircleShape)
                                        .background(
                                            if (diaSeleccionado) {
                                                HomeMint
                                            } else {
                                                Color(0xFFC9DFFF)
                                            }
                                        )
                                )
                            }

                            Spacer(modifier = Modifier.height(7.dp))

                            Text(
                                text = day,
                                fontSize = 12.sp,
                                color = HomeDark,
                                fontWeight = if (diaSeleccionado) {
                                    FontWeight.Bold
                                } else {
                                    FontWeight.Normal
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Objetivo semanal: " +
                            "${diasConObjetivo} días × ${formatHoursLabel(horasObjetivo)} h",
                    fontSize = 11.sp,
                    color = Color(0xFF52627A)
                )
            }
        }

        // 4. TO-DO Y NOTAS
        TodoNotesSection()
    }
}