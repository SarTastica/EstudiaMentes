package com.example.estudiamentes.ui.auth

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.estudiamentes.ui.setup.ProfileSetupScreen
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

sealed class AuthScreen(val route: String) {
    object Welcome : AuthScreen("welcome")
    object Login : AuthScreen("login")
    object SignUp : AuthScreen("signup")
    object ForgotPassword : AuthScreen("forgot_password")
    object ResetPassword : AuthScreen("reset_password")
    object ProfileSetup : AuthScreen("profile_setup")
}

@Composable
fun AuthNavGraph(
    onAuthenticated: (String?) -> Unit,
    onStartRegister: () -> Unit = {},
    navController: NavHostController = rememberNavController()
) {
    val authViewModel: AuthViewModel = viewModel()
    val authState by authViewModel.authState.collectAsState()

    LaunchedEffect(Unit) {
        authViewModel.resetState()
    }

    LaunchedEffect(authState) {
        val state = authState
        val currentRoute = navController.currentBackStackEntry?.destination?.route

        if (state is AuthState.Success && currentRoute != AuthScreen.ForgotPassword.route && currentRoute != AuthScreen.ResetPassword.route) {
            val uid = FirebaseAuth.getInstance().currentUser?.uid
            if (state.perfilCompleto == true) {
                authViewModel.consumeSuccess()
                onAuthenticated(state.message)
            } else if (uid != null) {
                FirebaseFirestore.getInstance().collection("users").document(uid).get()
                    .addOnSuccessListener { doc ->
                        val tieneUsername = !doc.getString("username").isNullOrBlank()
                        val perfilListo = doc.getBoolean("perfilCompleto") == true || tieneUsername
                        authViewModel.consumeSuccess()
                        if (perfilListo) {
                            onAuthenticated(state.message)
                        } else {
                            onStartRegister()
                            navController.navigate(AuthScreen.ProfileSetup.route) {
                                popUpTo(AuthScreen.Welcome.route) {
                                    inclusive = false
                                }
                                launchSingleTop = true
                            }
                        }
                    }
                    .addOnFailureListener {
                        authViewModel.consumeSuccess()
                        onStartRegister()
                        navController.navigate(AuthScreen.ProfileSetup.route) {
                            launchSingleTop = true
                        }
                    }
            } else {
                authViewModel.consumeSuccess()
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = AuthScreen.Welcome.route
    ) {
        composable(AuthScreen.Welcome.route) {
            WelcomeScreen(
                onStartClick = {
                    authViewModel.resetState()
                    navController.navigate(AuthScreen.Login.route) {
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(AuthScreen.Login.route) {
            LoginScreen(
                authViewModel = authViewModel,
                onNavigateToSignUp = {
                    authViewModel.resetState()
                    onStartRegister()
                    navController.navigate(AuthScreen.SignUp.route)
                },
                onNavigateToForgotPassword = {
                    authViewModel.resetState()
                    navController.navigate(AuthScreen.ForgotPassword.route)
                }
            )
        }

        composable(AuthScreen.SignUp.route) {
            SignUpScreen(
                authViewModel = authViewModel,
                onNavigateToLogin = {
                    authViewModel.resetState()
                    navController.popBackStack()
                },
                onNavigateToSetup = {
                    navController.navigate(AuthScreen.ProfileSetup.route)
                }
            )
        }

        composable(AuthScreen.ForgotPassword.route) {
            ForgotPasswordScreen(
                authViewModel = authViewModel,
                onNavigateToLogin = {
                    authViewModel.resetState()
                    navController.popBackStack()
                }
            )
        }

        composable(AuthScreen.ResetPassword.route) {
            ResetPasswordScreen(
                authViewModel = authViewModel,
                onNavigateToLogin = {
                    authViewModel.resetState()
                    navController.navigate(AuthScreen.Login.route) {
                        popUpTo(AuthScreen.Login.route) {
                            inclusive = true
                        }
                    }
                }
            )
        }

        composable(AuthScreen.ProfileSetup.route) {
            ProfileSetupScreen(
                onFinish = {
                    onAuthenticated("Registro completado")
                }
            )
        }
    }
}
