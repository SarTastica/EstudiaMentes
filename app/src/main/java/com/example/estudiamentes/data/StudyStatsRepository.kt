package com.example.estudiamentes.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class StudyStats(
    val segundosHoy: Long = 0L,
    val segundosPorDia: List<Long> = List(7) { 0L },
    val horasPorDia: Double = 0.0,
    val diasEstudio: List<String> = emptyList()
)

class StudyStatsRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {

    fun obtenerEstadisticas(
        onResult: (StudyStats?) -> Unit
    ) {
        val uid = auth.currentUser?.uid

        if (uid == null) {
            onResult(null)
            return
        }

        val userRef = db.collection("users").document(uid)

        userRef.get()
            .addOnSuccessListener { userDocument ->

                val horasObjetivo =
                    userDocument.getDouble("horasPorDia") ?: 0.0

                val diasSeleccionados =
                    userDocument.get("diasEstudio") as? List<String>
                        ?: emptyList()

                val calendario = Calendar.getInstance()
                val formato = SimpleDateFormat(
                    "yyyy-MM-dd",
                    Locale.getDefault()
                )

                val hoy = formato.format(Date())

                // Obtener el lunes de esta semana.
                calendario.firstDayOfWeek = Calendar.MONDAY
                calendario.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
                calendario.set(Calendar.HOUR_OF_DAY, 0)
                calendario.set(Calendar.MINUTE, 0)
                calendario.set(Calendar.SECOND, 0)
                calendario.set(Calendar.MILLISECOND, 0)

                val fechasSemana = (0..6).map { desplazamiento ->
                    val fecha = calendario.clone() as Calendar
                    fecha.add(Calendar.DAY_OF_YEAR, desplazamiento)
                    formato.format(fecha.time)
                }

                userRef.collection("sesionesEstudio")
                    .get()
                    .addOnSuccessListener { sesiones ->

                        val segundosPorFecha = mutableMapOf<String, Long>()

                        for (sesion in sesiones.documents) {
                            val fecha = sesion.getString("fecha")
                                ?: continue

                            val segundos = sesion.getLong("segundos")
                                ?: sesion.getDouble("segundos")?.toLong()
                                ?: 0L

                            segundosPorFecha[fecha] =
                                (segundosPorFecha[fecha] ?: 0L) + segundos
                        }

                        val segundosHoy =
                            segundosPorFecha[hoy] ?: 0L

                        val segundosSemana = fechasSemana.map { fecha ->
                            segundosPorFecha[fecha] ?: 0L
                        }

                        onResult(
                            StudyStats(
                                segundosHoy = segundosHoy,
                                segundosPorDia = segundosSemana,
                                horasPorDia = horasObjetivo,
                                diasEstudio = diasSeleccionados
                            )
                        )
                    }
                    .addOnFailureListener {
                        onResult(null)
                    }
            }
            .addOnFailureListener {
                onResult(null)
            }
    }
}
