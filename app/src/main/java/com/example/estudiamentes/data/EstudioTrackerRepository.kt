package com.example.estudiamentes.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class EstudioTrackerRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {

    fun registrarSesionEstudio(
        segundosEstudiados: Long,
        modo: String,
        detalle: String = "",
        groupId: String? = null,
        onComplete: ((Boolean) -> Unit)? = null
    ) {
        val uid = auth.currentUser?.uid

        if (uid == null || segundosEstudiados <= 0L) {
            onComplete?.invoke(false)
            return
        }

        val hoy = SimpleDateFormat(
            "yyyy-MM-dd",
            Locale.getDefault()
        ).format(Date())

        val minutosExactos = segundosEstudiados / 60.0
        val horasExactas = segundosEstudiados / 3600.0

        val sesionData = hashMapOf(
            "segundos" to segundosEstudiados,
            "minutos" to minutosExactos,
            "horas" to horasExactas,
            "modo" to modo,
            "detalle" to detalle,
            "groupId" to (groupId ?: ""),
            "fecha" to hoy,
            "timestamp" to System.currentTimeMillis()
        )

        val userRef = db.collection("users").document(uid)

        userRef.collection("sesionesEstudio")
            .add(sesionData)
            .addOnSuccessListener {
                userRef.set(
                    mapOf(
                        "segundosEstudioTotal" to FieldValue.increment(segundosEstudiados),
                        "horasEstudioTotal" to FieldValue.increment(horasExactas),
                        "ultimaFechaEstudio" to hoy
                    ),
                    SetOptions.merge()
                )

                if (!groupId.isNullOrBlank()) {
                    actualizarHorasEnSala(uid, groupId, horasExactas)
                }

                onComplete?.invoke(true)
            }
            .addOnFailureListener {
                onComplete?.invoke(false)
            }
    }

    private fun actualizarHorasEnSala(
        uid: String,
        groupId: String,
        horasAnadir: Double
    ) {
        val miembroRef = db.collection("groups")
            .document(groupId)
            .collection("members")
            .document(uid)

        miembroRef.set(
            mapOf(
                "studyHours" to FieldValue.increment(horasAnadir)
            ),
            SetOptions.merge()
        )
    }
}
