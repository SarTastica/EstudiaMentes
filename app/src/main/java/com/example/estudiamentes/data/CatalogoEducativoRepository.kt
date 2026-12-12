package com.example.estudiamentes.data

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import java.text.Normalizer

object CatalogoEducativoRepository {

    private val db: FirebaseFirestore get() = FirebaseFirestore.getInstance()

    val centrosCanariasBase = listOf(
        // Universidades de Canarias
        "Universidad de Las Palmas de Gran Canaria (ULPGC)",
        "Universidad de La Laguna (ULL)",
        "UNED Las Palmas",
        "UNED Tenerife",
        "Universidad Fernando Pessoa Canarias",
        "Universidad Europea de Canarias",
        // CIFP (Centros Integrados de Formación Profesional)
        "CIFP Cruz de Piedra",
        "CIFP San Cristóbal",
        "CIFP Tony Gallardo",
        "CIFP Villa de Agüimes",
        "CIFP Majada Marcial",
        "CIFP César Manrique",
        "CIFP La Laguna",
        "CIFP Los Gladiolos",
        "CIFP Virgen de Candelaria",
        "CIFP Zonzamas",
        // IES Gran Canaria
        "IES El Doctoral",
        "IES Vecindario",
        "IES José Zerpa",
        "IES Santa Lucía",
        "IES Josefina de la Torre",
        "IES Carrizal",
        "IES Ingenio",
        "IES Agüimes",
        "IES Joaquín Artiles",
        "IES Cruce de Arinaga",
        "IES Pérez Galdós",
        "IES Cairasco de Figueroa",
        "IES Alonso Quesada",
        "IES Politécnico Las Palmas",
        "IES Mesa y López",
        "IES Isabel de España",
        "IES Schamann",
        "IES Felo Monzón Grau-Bassas",
        "IES Guanarteme",
        "IES La Minilla",
        "IES Siete Palmas",
        "IES Tamaraceite",
        "IES El Rincón",
        "IES Jinámar",
        "IES Telde",
        "IES Lila",
        "IES Casas Nuevas",
        "IES José Arencibia Gil",
        "IES Guillermina Brito",
        "IES Arucas Domingo Rivero",
        "IES Bañaderos Cipriano Acosta",
        "IES Teror",
        "IES Santa Brígida",
        "IES Vega de San Mateo",
        "IES Guía",
        "IES Roque Amagro",
        "IES Saulo Torón",
        "IES Agaete Pepe Dámaso",
        "IES Amurga",
        "IES Faro de Maspalomas",
        "IES Tablero I Aguañac",
        "IES Arguineguín",
        "IES Mogán",
        // IES Tenerife y resto de islas
        "IES Canarias Cabrera Pinto",
        "IES La Laboral de La Laguna",
        "IES Padre Anchieta",
        "IES Viera y Clavijo",
        "IES Andrés Bello",
        "IES Teobaldo Power",
        "IES Poeta Viana",
        "IES Puerto de la Cruz Telesforo Bravo",
        "IES Los Cristianos",
        "IES Adeje",
        "IES Granadilla de Abona",
        "IES Blas Cabrera Felipe",
        "IES Arrecife",
        "IES Puerto del Rosario",
        "IES Santo Tomás de Aquino",
        "IES Eusebio Barreto Lorenzo",
        "IES Alonso Pérez Díaz",
        "IES San Sebastián de La Gomera",
        "IES Garoé"
    )

    val ramasInstituto = listOf(
        "Ciencias y Tecnología",
        "Ciencias de la Salud",
        "Ciencias Sociales",
        "Humanidades",
        "Artes",
        "General"
    )

    val carrerasUniversitarias = listOf(
        "Ingeniería Informática",
        "Ingeniería en Tecnologías de la Telecomunicación",
        "Ingeniería Industrial / Mecánica",
        "Ingeniería Civil",
        "Medicina",
        "Enfermería",
        "Fisioterapia",
        "Farmacia",
        "Psicología",
        "Derecho",
        "Administración y Dirección de Empresas (ADE)",
        "Economía",
        "Educación Primaria",
        "Educación Infantil",
        "Arquitectura",
        "Ciencias del Mar",
        "Veterinaria",
        "Biología",
        "Física",
        "Matemáticas",
        "Filología / Traducción e Interpretación",
        "Historia",
        "Periodismo / Comunicación",
        "Turismo"
    )

    val familiasCiclos = listOf(
        "Informática y Comunicaciones (DAM / DAW / ASIR)",
        "Sanidad",
        "Administración y Gestión",
        "Hostelería y Turismo",
        "Electricidad y Electrónica",
        "Actividades Físicas y Deportivas",
        "Servicios Socioculturales y a la Comunidad",
        "Comercio y Marketing"
    )

    fun obtenerRamasSegunCentro(centro: String, nivelEstudios: String): List<String> {
        val c = normalizarTexto(centro)
        val n = normalizarTexto(nivelEstudios)
        return when {
            c.contains("universidad") || c.contains("ulpgc") || c.contains("ull") ||
                    c.contains("uned") || n.contains("universidad") -> carrerasUniversitarias
            c.startsWith("cifp") || n.contains("ciclo") -> familiasCiclos
            else -> ramasInstituto
        }
    }

    fun normalizarTexto(texto: String): String {
        val sinTildes = Normalizer.normalize(texto.trim().lowercase(), Normalizer.Form.NFD)
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
        return sinTildes.replace(Regex("\\s+"), " ")
    }

    fun buscarCentros(query: String, onResult: (List<String>) -> Unit) {
        val cleanQuery = normalizarTexto(query)
        if (cleanQuery.isEmpty()) {
            onResult(emptyList())
            return
        }

        val coincidenciasLocales = centrosCanariasBase.filter {
            normalizarTexto(it).contains(cleanQuery)
        }

        db.collection("centers")
            .orderBy("searchKey")
            .startAt(cleanQuery)
            .endAt(cleanQuery + "\uf8ff")
            .limit(8)
            .get()
            .addOnSuccessListener { documents ->
                val remotos = documents.mapNotNull { it.getString("name") }
                val combinados = (coincidenciasLocales + remotos)
                    .distinctBy { normalizarTexto(it) }
                    .take(6)
                onResult(combinados)
            }
            .addOnFailureListener {
                onResult(coincidenciasLocales.take(6))
            }
    }

    fun registrarCentroSiNoExiste(nombreCentro: String) {
        val limpio = nombreCentro.trim()
        if (limpio.isBlank()) return
        val key = normalizarTexto(limpio)
        val docId = key.replace(Regex("[^a-z0-9]"), "_")

        db.collection("centers").document(docId)
            .set(
                mapOf(
                    "name" to limpio,
                    "searchKey" to key,
                    "region" to "Canarias",
                    "usos" to FieldValue.increment(1)
                ),
                SetOptions.merge()
            )
    }

    fun registrarAsignaturaSiNoExiste(nombreAsignatura: String) {
        val limpia = nombreAsignatura.trim()
        if (limpia.isBlank()) return
        val key = normalizarTexto(limpia)
        val docId = key.replace(Regex("[^a-z0-9]"), "_")

        db.collection("etiquetas_apuntes").document(docId)
            .set(
                mapOf(
                    "nombre" to limpia,
                    "searchKey" to key,
                    "usos" to FieldValue.increment(1)
                ),
                SetOptions.merge()
            )
    }
}