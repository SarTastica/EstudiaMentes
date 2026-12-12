package com.example.estudiamentes.ui.auth

import android.app.Activity
import android.util.Patterns
import androidx.lifecycle.ViewModel
import com.example.estudiamentes.data.AuthRepository
import com.google.firebase.auth.AuthCredential
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AuthViewModel : ViewModel() {

    private val _authState = MutableStateFlow<AuthState>(AuthState.Idle)
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    private val authRepository = AuthRepository()

    fun login(email: String, password: String) {
        if (!validateEmailAndPassword(email, password)) return

        _authState.value = AuthState.Loading

        authRepository.login(email, password) { success, perfilCompleto, error ->
            if (success) {
                _authState.value = AuthState.Success(
                    message = "Inicio de sesión exitoso",
                    perfilCompleto = perfilCompleto
                )
            } else {
                _authState.value = AuthState.Error(
                    error ?: "No se ha podido iniciar sesión"
                )
            }
        }
    }

    fun signUp(email: String, password: String, confirmPassword: String) {
        if (!validateEmailAndPassword(email, password)) return

        if (password != confirmPassword) {
            _authState.value = AuthState.Error("Las contraseñas no coinciden")
            return
        }

        _authState.value = AuthState.Loading

        authRepository.register(email, password) { success, error ->
            if (success) {
                _authState.value = AuthState.Success(
                    message = "Cuenta creada correctamente",
                    perfilCompleto = false
                )
            } else {
                _authState.value = AuthState.Error(
                    error ?: "Ha ocurrido un error al registrarse"
                )
            }
        }
    }

    fun signInWithGoogle(activity: Activity?) {
        if (activity == null) {
            _authState.value = AuthState.Error("No se pudo iniciar la actividad de autenticación")
            return
        }
        _authState.value = AuthState.Loading
        authRepository.signInWithOAuthProvider(
            activity = activity,
            providerId = "google.com",
            scopes = listOf("email", "profile"),
            customParameters = mapOf("prompt" to "select_account")
        ) { success, perfilCompleto, error ->
            if (success) {
                _authState.value = AuthState.Success(
                    message = "Sesión iniciada con Google",
                    perfilCompleto = perfilCompleto
                )
            } else {
                _authState.value = AuthState.Error(error ?: "No se pudo iniciar sesión con Google")
            }
        }
    }

    fun signInWithFacebookCredential(credential: AuthCredential) {
        _authState.value = AuthState.Loading
        authRepository.signInWithCredential(credential) { success, perfilCompleto, error ->
            if (success) {
                _authState.value = AuthState.Success(
                    message = "Sesión iniciada con Facebook",
                    perfilCompleto = perfilCompleto
                )
            } else {
                _authState.value = AuthState.Error(error ?: "No se pudo iniciar sesión con Facebook")
            }
        }
    }

    fun onFacebookError(message: String) {
        _authState.value = AuthState.Error(message)
    }

    fun resetPassword(email: String) {
        if (email.isBlank() || !Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) {
            _authState.value = AuthState.Error("Introduce un correo electrónico válido")
            return
        }

        _authState.value = AuthState.Loading
        authRepository.sendPasswordResetEmail(email) { success, error ->
            if (success) {
                _authState.value = AuthState.Success(
                    message = "Hemos enviado un enlace a ${email.trim()}. Ábrelo desde tu correo para establecer la nueva contraseña."
                )
            } else {
                _authState.value = AuthState.Error(
                    error ?: "No se pudo enviar el correo de recuperación"
                )
            }
        }
    }

    fun confirmNewPassword(oobCode: String, newPassword: String, confirmPassword: String) {
        if (oobCode.isBlank()) {
            _authState.value = AuthState.Error("Introduce el código de verificación recibido en tu correo")
            return
        }
        if (newPassword.length < 6) {
            _authState.value = AuthState.Error("La contraseña debe tener al menos 6 caracteres")
            return
        }
        if (newPassword != confirmPassword) {
            _authState.value = AuthState.Error("Las contraseñas no coinciden")
            return
        }

        _authState.value = AuthState.Loading
        authRepository.confirmPasswordReset(oobCode, newPassword) { success, error ->
            if (success) {
                _authState.value = AuthState.Success(
                    message = "Contraseña actualizada correctamente. Ya puedes iniciar sesión."
                )
            } else {
                _authState.value = AuthState.Error(
                    error ?: "El enlace o código no es válido o ha caducado"
                )
            }
        }
    }

    fun resetState() {
        _authState.value = AuthState.Idle
    }

    private fun validateEmailAndPassword(
        email: String,
        password: String
    ): Boolean {
        if (email.isBlank() || password.isBlank()) {
            _authState.value = AuthState.Error("Por favor, rellena todos los campos")
            return false
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            _authState.value = AuthState.Error("El formato del correo no es válido")
            return false
        }

        if (password.length < 6) {
            _authState.value = AuthState.Error(
                "La contraseña debe tener al menos 6 caracteres"
            )
            return false
        }

        return true
    }

    fun consumeSuccess() {
        if (_authState.value is AuthState.Success) {
            _authState.value = AuthState.Idle
        }
    }
}
