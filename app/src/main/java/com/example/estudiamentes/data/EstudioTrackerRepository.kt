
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
        onComplete: ((Boolean) -> Unit)? = null
    ) {
        val uid = auth.currentUser?.uid

        if (uid == null || segundosEstudiados < 10L) {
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
            "fecha" to hoy,
            "timestamp" to System.currentTimeMillis()
        )

        val userRef = db.collection("users").document(uid)

        userRef.collection("sesionesEstudio")
            .add(sesionData)
            .addOnSuccessListener {

                // Actualizar estadísticas individuales
                userRef.set(
                    mapOf(
                        "segundosEstudioTotal" to
                                FieldValue.increment(segundosEstudiados),

                        "horasEstudioTotal" to
                                FieldValue.increment(horasExactas),

                        "ultimaFechaEstudio" to hoy
                    ),
                    SetOptions.merge()
                )

                // Actualizar horas en todos los grupos
                actualizarHorasEnSalas(uid, horasExactas)

                onComplete?.invoke(true)
            }
            .addOnFailureListener {
                onComplete?.invoke(false)
            }
    }

    private fun actualizarHorasEnSalas(
        uid: String,
        horasAñadir: Double
    ) {
        db.collection("groups")
            .whereArrayContains("memberIds", uid)
            .get()
            .addOnSuccessListener { snapshot ->

                if (snapshot.isEmpty) return@addOnSuccessListener

                val batch = db.batch()

                for (grupo in snapshot.documents) {
                    val miembroRef = grupo.reference
                        .collection("members")
                        .document(uid)

                    batch.set(
                        miembroRef,
                        mapOf(
                            "studyHours" to FieldValue.increment(horasAñadir)
                        ),
                        SetOptions.merge()
                    )
                }

                batch.commit()
            }
    }
}
