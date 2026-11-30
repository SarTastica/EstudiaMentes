package com.example.estudiamentes.ui.navigation

import android.net.Uri
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.estudiamentes.data.EstudioTrackerRepository
import com.example.estudiamentes.ui.screens.CreateSalaScreen
import com.example.estudiamentes.ui.screens.SalaEstandarScreen
import com.example.estudiamentes.ui.screens.SalasScreen
import com.example.estudiamentes.ui.screens.SearchSalaScreen
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

private object SalasRoutes {
    const val INICIO = "salas_inicio"
    const val BUSCAR = "buscar_sala"
    const val CREAR = "crear_sala"
    const val SALA_ESTANDAR = "sala_estandar"
}

@Composable
fun SalasNavigation(paddingValues: PaddingValues) {

    val navController = rememberNavController()
    val trackerRepository = remember { EstudioTrackerRepository() }

    NavHost(
        navController = navController,
        startDestination = SalasRoutes.INICIO,
        modifier = Modifier.padding(paddingValues)
    ) {

        composable(SalasRoutes.INICIO) {
            SalasScreen(
                paddingValues = PaddingValues(0.dp),
                onBuscarSala = { navController.navigate(SalasRoutes.BUSCAR) },
                onCrearSala = { navController.navigate(SalasRoutes.CREAR) },
                onEntrarSala = { groupId ->
                    navController.navigate("${SalasRoutes.SALA_ESTANDAR}/$groupId")
                }
            )
        }

        composable(SalasRoutes.BUSCAR) {
            SearchSalaScreen(
                onBack = {
                    navController.popBackStack()
                },
                onSalaUnida = { groupId ->
                    navController.navigate(
                        "${SalasRoutes.SALA_ESTANDAR}/${Uri.encode(groupId)}"
                    ) {
                        popUpTo(SalasRoutes.INICIO)
                    }
                }
            )
        }

        composable(SalasRoutes.CREAR) {
            CreateSalaScreen(
                onBack = {
                    navController.popBackStack()
                },
                onSalaCreada = { groupId ->
                    navController.navigate(
                        "${SalasRoutes.SALA_ESTANDAR}/${Uri.encode(groupId)}"
                    ) {
                        popUpTo(SalasRoutes.INICIO)
                    }
                }
            )
        }

        composable(
            route = "${SalasRoutes.SALA_ESTANDAR}/{groupId}",
            arguments = listOf(
                navArgument("groupId") {
                    type = NavType.StringType
                }
            )
        ) { backStackEntry ->

            val groupId = backStackEntry.arguments
                ?.getString("groupId")
                ?: ""

            var nombreSala by remember(groupId) {
                mutableStateOf("Cargando sala...")
            }

            var esAdmin by remember(groupId) {
                mutableStateOf(false)
            }

            LaunchedEffect(groupId) {
                if (groupId.isNotBlank()) {
                    FirebaseFirestore.getInstance()
                        .collection("groups")
                        .document(groupId)
                        .get()
                        .addOnSuccessListener { document ->
                            if (document.exists()) {
                                nombreSala = document.getString("name")
                                    ?: "Mi sala"

                                val adminId = document.getString("adminId")
                                val usuarioActual =
                                    FirebaseAuth.getInstance().currentUser?.uid

                                esAdmin = adminId != null &&
                                        adminId == usuarioActual
                            } else {
                                nombreSala = "Sala no encontrada"
                                esAdmin = false
                            }
                        }
                        .addOnFailureListener {
                            nombreSala = "Error al cargar la sala"
                            esAdmin = false
                        }
                }
            }

            DisposableEffect(groupId) {
                val tiempoEntradaMillis = System.currentTimeMillis()
                onDispose {
                    val segundosEnSala = (System.currentTimeMillis() - tiempoEntradaMillis) / 1000L
                    if (groupId.isNotBlank() && segundosEnSala >= 10L) {
                        val etiquetaSala = if (
                            nombreSala.isNotBlank() &&
                            nombreSala != "Cargando sala..." &&
                            nombreSala != "Sala no encontrada" &&
                            nombreSala != "Error al cargar la sala"
                        ) {
                            nombreSala
                        } else {
                            groupId
                        }

                        trackerRepository.registrarSesionEstudio(
                            segundosEstudiados = segundosEnSala,
                            modo = "SALA",
                            detalle = etiquetaSala
                        )

                        val uid = FirebaseAuth.getInstance().currentUser?.uid
                        if (!uid.isNullOrBlank()) {
                            val horasAñadir = segundosEnSala / 3600.0
                            FirebaseFirestore.getInstance()
                                .collection("groups")
                                .document(groupId)
                                .collection("members")
                                .document(uid)
                                .update("studyHours", FieldValue.increment(horasAñadir))
                        }
                    }
                }
            }

            SalaEstandarScreen(
                groupId = groupId,
                nombreSala = nombreSala,
                esAdmin = esAdmin,
                onBack = {
                    navController.popBackStack()
                },
                onOpcionesClick = {
                }
            )
        }
    }
}