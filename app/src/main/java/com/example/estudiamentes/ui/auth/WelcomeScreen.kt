package com.example.estudiamentes.ui.auth

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun WelcomeScreen(
    onStartClick: () -> Unit
) {
    val skyBlueTop = Color(0xFFB5D8FF)
    val skyBlueMid = Color(0xFFE3F1FF)
    val brandBlue = Color(0xFF4299FF)
    val darkNavy = Color(0xFF1E3A5F)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        skyBlueTop,
                        skyBlueMid,
                        Color.White
                    )
                )
            )
            .padding(horizontal = 28.dp, vertical = 48.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "EstudiaMentes",
                    fontSize = 40.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = brandBlue,
                    letterSpacing = (-0.5).sp
                )

                Spacer(modifier = Modifier.height(24.dp))

                EstudiaMentesLogo(
                    modifier = Modifier.size(210.dp),
                    color = brandBlue
                )

                Spacer(modifier = Modifier.height(28.dp))

                Text(
                    text = "¡Bienvenido a tu espacio de estudio!",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = darkNavy,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Organiza tus sesiones, comparte apuntes y estudia acompañado cada día.",
                    fontSize = 14.sp,
                    color = darkNavy.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
            }

            Button(
                onClick = onStartClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = brandBlue,
                    contentColor = Color.White
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
            ) {
                Text(
                    text = "Comenzar",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun EstudiaMentesLogo(
    modifier: Modifier = Modifier,
    color: Color = Color(0xFF4299FF)
) {
    val transition = rememberInfiniteTransition(label = "logo_glasses_animation")

    val pulseScale by transition.animateFloat(
        initialValue = 0.985f,
        targetValue = 1.02f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "brain_pulse"
    )

    val glassesOffsetYFraction by transition.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 3600
                0f at 0 using FastOutSlowInEasing
                0.022f at 550 using FastOutSlowInEasing
                -0.012f at 1050 using FastOutSlowInEasing
                0.008f at 1450 using FastOutSlowInEasing
                0f at 1800 using FastOutSlowInEasing
                0f at 3600
            },
            repeatMode = RepeatMode.Restart
        ),
        label = "glasses_offset_y"
    )

    val glassesTiltDeg by transition.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 3600
                0f at 0 using FastOutSlowInEasing
                -4.5f at 550 using FastOutSlowInEasing
                3.5f at 1050 using FastOutSlowInEasing
                -1.5f at 1450 using FastOutSlowInEasing
                0f at 1800 using FastOutSlowInEasing
                0f at 3600
            },
            repeatMode = RepeatMode.Restart
        ),
        label = "glasses_tilt"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeWidth = w * 0.026f
        val stroke = Stroke(
            width = strokeWidth,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )

        val centerX = w * 0.5f
        val centerY = h * 0.52f

        with(drawContext.canvas) {
            save()
            translate(centerX, centerY)
            scale(pulseScale, pulseScale)
            translate(-centerX, -centerY)

            val stemPath = Path().apply {
                moveTo(centerX, h * 0.28f)
                quadraticTo(centerX + w * 0.01f, h * 0.17f, centerX + w * 0.07f, h * 0.12f)
            }
            drawPath(stemPath, color = color, style = stroke)

            val leftLeaf = Path().apply {
                moveTo(centerX + w * 0.015f, h * 0.19f)
                quadraticTo(centerX - w * 0.08f, h * 0.19f, centerX - w * 0.13f, h * 0.11f)
                quadraticTo(centerX - w * 0.03f, h * 0.11f, centerX + w * 0.015f, h * 0.19f)
                close()
            }
            drawPath(leftLeaf, color = color, style = stroke)

            drawLine(
                color = color,
                start = Offset(centerX + w * 0.01f, h * 0.185f),
                end = Offset(centerX - w * 0.08f, h * 0.14f),
                strokeWidth = strokeWidth * 0.7f,
                cap = StrokeCap.Round
            )

            val rightLeaf = Path().apply {
                moveTo(centerX + w * 0.035f, h * 0.16f)
                quadraticTo(centerX + w * 0.06f, h * 0.07f, centerX + w * 0.18f, h * 0.06f)
                quadraticTo(centerX + w * 0.16f, h * 0.16f, centerX + w * 0.035f, h * 0.16f)
                close()
            }
            drawPath(rightLeaf, color = color, style = stroke)

            drawLine(
                color = color,
                start = Offset(centerX + w * 0.04f, h * 0.155f),
                end = Offset(centerX + w * 0.13f, h * 0.10f),
                strokeWidth = strokeWidth * 0.7f,
                cap = StrokeCap.Round
            )

            val leftBrain = Path().apply {
                moveTo(centerX - w * 0.015f, h * 0.28f)
                cubicTo(
                    centerX - w * 0.14f, h * 0.20f,
                    centerX - w * 0.27f, h * 0.28f,
                    centerX - w * 0.25f, h * 0.42f
                )
                cubicTo(
                    centerX - w * 0.36f, h * 0.46f,
                    centerX - w * 0.37f, h * 0.65f,
                    centerX - w * 0.25f, h * 0.71f
                )
                cubicTo(
                    centerX - w * 0.27f, h * 0.86f,
                    centerX - w * 0.08f, h * 0.92f,
                    centerX - w * 0.015f, h * 0.81f
                )
                lineTo(centerX - w * 0.015f, h * 0.28f)
            }
            drawPath(leftBrain, color = color, style = stroke)

            val rightBrain = Path().apply {
                moveTo(centerX + w * 0.015f, h * 0.28f)
                cubicTo(
                    centerX + w * 0.14f, h * 0.20f,
                    centerX + w * 0.27f, h * 0.28f,
                    centerX + w * 0.25f, h * 0.42f
                )
                cubicTo(
                    centerX + w * 0.36f, h * 0.46f,
                    centerX + w * 0.37f, h * 0.65f,
                    centerX + w * 0.25f, h * 0.71f
                )
                cubicTo(
                    centerX + w * 0.27f, h * 0.86f,
                    centerX + w * 0.08f, h * 0.92f,
                    centerX + w * 0.015f, h * 0.81f
                )
                lineTo(centerX + w * 0.015f, h * 0.28f)
            }
            drawPath(rightBrain, color = color, style = stroke)

            drawArc(
                color = color,
                startAngle = 140f,
                sweepAngle = 130f,
                useCenter = false,
                topLeft = Offset(w * 0.26f, h * 0.33f),
                size = Size(w * 0.14f, h * 0.13f),
                style = stroke
            )
            drawArc(
                color = color,
                startAngle = 30f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(w * 0.23f, h * 0.61f),
                size = Size(w * 0.15f, h * 0.13f),
                style = stroke
            )

            drawArc(
                color = color,
                startAngle = 270f,
                sweepAngle = 130f,
                useCenter = false,
                topLeft = Offset(w * 0.60f, h * 0.33f),
                size = Size(w * 0.14f, h * 0.13f),
                style = stroke
            )
            drawArc(
                color = color,
                startAngle = 10f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(w * 0.62f, h * 0.61f),
                size = Size(w * 0.15f, h * 0.13f),
                style = stroke
            )

            restore()
        }

        val lensRadius = w * 0.115f
        val lensY = h * 0.56f
        val leftLensCenter = Offset(centerX - w * 0.155f, lensY)
        val rightLensCenter = Offset(centerX + w * 0.155f, lensY)
        val pivot = Offset(centerX, lensY)

        translate(left = 0f, top = h * glassesOffsetYFraction) {
            rotate(degrees = glassesTiltDeg, pivot = pivot) {
                drawCircle(
                    color = color,
                    radius = lensRadius,
                    center = leftLensCenter,
                    style = stroke
                )
                drawCircle(
                    color = color,
                    radius = lensRadius,
                    center = rightLensCenter,
                    style = stroke
                )

                val bridgePath = Path().apply {
                    moveTo(centerX - w * 0.04f, lensY - h * 0.01f)
                    quadraticTo(centerX, lensY - h * 0.035f, centerX + w * 0.04f, lensY - h * 0.01f)
                }
                drawPath(bridgePath, color = color, style = stroke)

                drawLine(
                    color = color,
                    start = Offset(leftLensCenter.x - lensRadius, lensY - h * 0.01f),
                    end = Offset(w * 0.17f, lensY - h * 0.03f),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = color,
                    start = Offset(rightLensCenter.x + lensRadius, lensY - h * 0.01f),
                    end = Offset(w * 0.83f, lensY - h * 0.03f),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round
                )

                drawArc(
                    color = color,
                    startAngle = 190f,
                    sweepAngle = 75f,
                    useCenter = false,
                    topLeft = Offset(leftLensCenter.x - lensRadius * 0.62f, lensY - lensRadius * 0.62f),
                    size = Size(lensRadius * 1.24f, lensRadius * 1.24f),
                    style = stroke
                )
                drawArc(
                    color = color,
                    startAngle = 190f,
                    sweepAngle = 75f,
                    useCenter = false,
                    topLeft = Offset(rightLensCenter.x - lensRadius * 0.62f, lensY - lensRadius * 0.62f),
                    size = Size(lensRadius * 1.24f, lensRadius * 1.24f),
                    style = stroke
                )
            }
        }
    }
}