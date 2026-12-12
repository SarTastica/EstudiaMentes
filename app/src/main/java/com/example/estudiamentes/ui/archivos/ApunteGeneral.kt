package com.example.estudiamentes.ui.archivos

data class ApunteGeneral(
    val id: String = "",
    val titulo: String = "",
    val descripcion: String = "",
    val categoria: String = "",
    val etiqueta: String = "",
    val tipo: String = "",
    val url: String = "",
    val base64Data: String = "",
    val autorNombre: String = "",
    val autorId: String = "",
    val esPublico: Boolean = true,
    val likesIds: List<String> = emptyList(),
    val dislikesIds: List<String> = emptyList(),
    val timestamp: Long = 0L
)