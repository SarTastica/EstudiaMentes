
package com.example.estudiamentes.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.estudiamentes.data.StudyStats
import com.example.estudiamentes.data.StudyStatsRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlin.math.ceil

@Composable
fun ProfileScreen(
    paddingValues: PaddingValues = PaddingValues(0.dp),
    onEditProfile: () -> Unit = {},
    onLogout: () -> Unit
) {
    var username by remember { mutableStateOf("Cargando...") }
    var photoUrl by remember { mutableStateOf<String?>(null) }
    var stats by remember { mutableStateOf<StudyStats?>(null) }

    val uid = FirebaseAuth.getInstance().currentUser?.uid

    LaunchedEffect(uid) {
        if (uid != null) {
            FirebaseFirestore.getInstance()
                .collection("users")
                .document(uid)
                .get()
                .addOnSuccessListener { document ->
                    if (document.exists()) {
                        username = document.getString("username") ?: "Usuario"
                        photoUrl = document.getString("foto")
                    } else {
                        username = "Usuario"
                    }
                }
                .addOnFailureListener {
                    username = "Usuario"
                }

            StudyStatsRepository().obtenerEstadisticas { resultado ->
                stats = resultado
            }
        } else {
            username = "Usuario"
            stats = null
        }
    }

    val dailyHours = stats?.segundosPorDia?.map {
        it / 3600f
    } ?: List(7) { 0f }

    val dailyGoal = stats?.horasPorDia?.toFloat() ?: 0f

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF5F7FA))
            .padding(paddingValues)
    ) {

        // Título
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

        // Botones
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 8.dp),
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
                    color = TextDark
                )
            }
        }

        // Avatar y nombre
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(80.dp)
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
                        modifier = Modifier.size(50.dp),
                        tint = BluePrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = username,
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextDark
            )
        }

        Spacer(modifier = Modifier.height(32.dp))

        // Estadísticas
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color.White
            ),
            elevation = CardDefaults.cardElevation(
                defaultElevation = 2.dp
            )
        ) {
            Column(
                modifier = Modifier.padding(20.dp)
            ) {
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
    }
}

@Composable
fun WeeklyStudyChart(
    dailyHours: List<Float>,
    dailyGoal: Float
) {
    val days = listOf("L", "M", "X", "J", "V", "S", "D")

    // La escala se adapta al objetivo y al máximo estudiado.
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
            // Eje Y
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
                            .offset(
                                y = 210.dp * yPosition - 8.dp
                            )
                    )
                }
            }

            // Gráfica
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                val rightSpace = 12.dp.toPx()
                val chartWidth = size.width - rightSpace
                val chartHeight = size.height

                // Líneas horizontales del eje Y
                for (hour in 0..numberOfHours) {
                    val y = chartHeight * (1f - hour / maxHours)

                    drawLine(
                        color = notebookBlue,
                        start = Offset(0f, y),
                        end = Offset(chartWidth, y),
                        strokeWidth = 1.5.dp.toPx()
                    )
                }

                // Línea horizontal del objetivo diario
                if (dailyGoal > 0f && dailyGoal <= maxHours) {
                    val goalY = chartHeight *
                            (1f - dailyGoal / maxHours)

                    drawLine(
                        color = Color(0xFF70D4B8),
                        start = Offset(0f, goalY),
                        end = Offset(chartWidth, goalY),
                        strokeWidth = 2.dp.toPx()
                    )
                }

                // Puntos correspondientes a las horas reales
                val points = dailyHours.take(7).mapIndexed { index, hours ->
                    val x = chartWidth * index / 6f
                    val y = chartHeight *
                            (1f - hours.coerceIn(0f, maxHours) / maxHours)

                    Offset(x, y)
                }

                // Línea azul que conecta los puntos
                val path = Path().apply {
                    points.forEachIndexed { index, point ->
                        if (index == 0) {
                            moveTo(point.x, point.y)
                        } else {
                            lineTo(point.x, point.y)
                        }
                    }
                }

                if (points.size > 1) {
                    drawPath(
                        path = path,
                        color = chartColor,
                        style = Stroke(
                            width = 2.5.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    )
                }

                // Puntos amarillos
                points.forEach { point ->
                    drawCircle(
                        color = pointYellow,
                        radius = 6.dp.toPx(),
                        center = point
                    )

                    drawCircle(
                        color = chartColor,
                        radius = 6.dp.toPx(),
                        center = point,
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                }
            }
        }

        // Eje X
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

        // Leyenda
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(pointYellow)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "Horas estudiadas",
                    fontSize = 11.sp,
                    color = TextDark
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(16.dp)
                        .height(3.dp)
                        .background(Color(0xFF70D4B8))
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "Objetivo diario",
                    fontSize = 11.sp,
                    color = TextDark
                )
            }
        }
    }
}
