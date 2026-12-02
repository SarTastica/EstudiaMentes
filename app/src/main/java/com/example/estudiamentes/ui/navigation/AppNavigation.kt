package com.example.estudiamentes.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.estudiamentes.ui.archivos.ArchivosScreen
import com.example.estudiamentes.ui.estudio.EstudioScreen
import com.example.estudiamentes.ui.screens.EditProfileScreen
import com.example.estudiamentes.ui.screens.HomeScreen
import com.example.estudiamentes.ui.screens.ProfileScreen

@Composable
fun AppNavigation(
    onLogout: () -> Unit = {}
) {
    val navController = rememberNavController()

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
        ?: BottomNavItem.Salas.route

    MainScaffold(
        currentRoute = currentRoute,
        onNavigate = { route ->
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    ) { paddingValues ->

        NavHost(
            navController = navController,
            startDestination = BottomNavItem.Salas.route
        ) {

            // HOME
            composable(BottomNavItem.Inicio.route) {
                HomeScreen(
                    paddingValues = paddingValues,
                    onContinue = {
                        navController.navigate(BottomNavItem.Estudio.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }

            // SALAS
            composable(BottomNavItem.Salas.route) {
                SalasNavigation(
                    paddingValues = paddingValues
                )
            }

            // ESTUDIO
            composable(BottomNavItem.Estudio.route) {
                EstudioScreen(
                    paddingValues = paddingValues
                )
            }

            // ARCHIVOS
            composable(BottomNavItem.Archivos.route) {
                ArchivosScreen(
                    paddingValues = paddingValues
                )
            }

            // PERFIL
            composable(BottomNavItem.Perfil.route) {
                ProfileScreen(
                    paddingValues = paddingValues,
                    onEditProfile = {
                        navController.navigate("edit_profile")
                    },
                    onLogout = onLogout
                )
            }

            // EDITAR PERFIL
            composable("edit_profile") {
                EditProfileScreen(
                    onCancel = {
                        navController.popBackStack()
                    },
                    onSave = { _, _, _ ->
                        navController.popBackStack()
                    },
                    onAccountDeleted = onLogout
                )
            }
        }
    }
}