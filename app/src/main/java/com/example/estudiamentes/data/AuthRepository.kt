package com.example.estudiamentes.data

import android.app.Activity
import com.google.firebase.auth.AuthCredential
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.OAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage

class AuthRepository {

    private val firebaseAuth: FirebaseAuth = FirebaseAuth.getInstance()
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
    private val storage: FirebaseStorage = FirebaseStorage.getInstance()

    private fun traducirErrorFirebase(exception: Exception?): String {
        return when (exception) {
            is FirebaseAuthUserCollisionException ->
                "Este correo ya está registrado con Google o contraseña. Inicia sesión con ese método primero."
            is FirebaseAuthInvalidCredentialsException ->
                "El correo o la contraseña no son correctos."
            is FirebaseAuthInvalidUserException ->
                "No existe ninguna cuenta registrada con este correo."
            is FirebaseAuthRecentLoginRequiredException ->
                "Por seguridad, verifica de nuevo tus credenciales para continuar."
            else -> exception?.localizedMessage ?: "Ha ocurrido un error de autenticación."
        }
    }

    fun tienePasswordProveedor(): Boolean {
        val user = firebaseAuth.currentUser ?: return false
        return user.providerData.any { it.providerId == EmailAuthProvider.PROVIDER_ID }
    }

    fun proveedorSocialId(): String? {
        val user = firebaseAuth.currentUser ?: return null
        return user.providerData
            .map { it.providerId }
            .firstOrNull { it == "google.com" || it == "facebook.com" }
    }

    fun sendPasswordResetEmail(
        email: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        firebaseAuth.sendPasswordResetEmail(email.trim())
            .addOnSuccessListener {
                onResult(true, null)
            }
            .addOnFailureListener { e ->
                onResult(false, traducirErrorFirebase(e))
            }
    }

    fun confirmPasswordReset(
        oobCode: String,
        newPassword: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        firebaseAuth.confirmPasswordReset(oobCode.trim(), newPassword)
            .addOnSuccessListener {
                onResult(true, null)
            }
            .addOnFailureListener { e ->
                onResult(false, traducirErrorFirebase(e))
            }
    }

    fun eliminarCuentaConEmailYPassword(
        emailConfirmado: String,
        password: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        val user = firebaseAuth.currentUser
        if (user == null) {
            onResult(false, "No hay ninguna sesión activa.")
            return
        }

        val emailReal = user.email?.trim() ?: ""
        val emailEscrito = emailConfirmado.trim()

        if (emailEscrito.isBlank() || !emailEscrito.equals(emailReal, ignoreCase = true)) {
            onResult(false, "El correo electrónico no coincide con el de esta cuenta.")
            return
        }

        if (password.isBlank()) {
            onResult(false, "Introduce tu contraseña para confirmar.")
            return
        }

        val credential = EmailAuthProvider.getCredential(emailReal, password)
        user.reauthenticate(credential)
            .addOnSuccessListener {
                borrarDatosYUsuario(user, onResult)
            }
            .addOnFailureListener { e ->
                onResult(false, traducirErrorFirebase(e))
            }
    }

    fun eliminarCuentaConProveedorSocial(
        activity: Activity,
        providerId: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        val user = firebaseAuth.currentUser
        if (user == null) {
            onResult(false, "No hay ninguna sesión activa.")
            return
        }

        val provider = OAuthProvider.newBuilder(providerId).build()
        user.startActivityForReauthenticateWithProvider(activity, provider)
            .addOnSuccessListener {
                borrarDatosYUsuario(user, onResult)
            }
            .addOnFailureListener { e ->
                onResult(false, traducirErrorFirebase(e))
            }
    }

    private fun borrarDatosYUsuario(
        user: FirebaseUser,
        onResult: (Boolean, String?) -> Unit
    ) {
        val uid = user.uid
        firestore.collection("users").document(uid).delete()
            .addOnCompleteListener {
                storage.reference.child("profile_photos/$uid.jpg").delete()
                user.delete()
                    .addOnSuccessListener {
                        firebaseAuth.signOut()
                        onResult(true, null)
                    }
                    .addOnFailureListener { e ->
                        onResult(false, traducirErrorFirebase(e))
                    }
            }
    }

    fun register(
        email: String,
        password: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        firebaseAuth.createUserWithEmailAndPassword(email.trim(), password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val user = task.result?.user

                    if (user == null) {
                        firebaseAuth.signOut()
                        onResult(false, "No se ha podido obtener el usuario")
                        return@addOnCompleteListener
                    }

                    val userData = hashMapOf(
                        "correo" to email.trim(),
                        "foto" to null,
                        "perfilCompleto" to false
                    )

                    firestore.collection("users")
                        .document(user.uid)
                        .set(userData)
                        .addOnCompleteListener {
                            onResult(true, null)
                        }
                } else {
                    onResult(false, traducirErrorFirebase(task.exception))
                }
            }
    }

    fun login(
        email: String,
        password: String,
        onResult: (Boolean, Boolean?, String?) -> Unit
    ) {
        firebaseAuth.signInWithEmailAndPassword(email.trim(), password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val user = task.result?.user

                    if (user == null) {
                        firebaseAuth.signOut()
                        onResult(false, null, "No se ha podido obtener el usuario.")
                        return@addOnCompleteListener
                    }

                    firestore.collection("users")
                        .document(user.uid)
                        .get()
                        .addOnSuccessListener { document ->
                            val perfilCompleto = document.getBoolean("perfilCompleto") ?: false
                            onResult(true, perfilCompleto, null)
                        }
                        .addOnFailureListener {
                            onResult(true, false, null)
                        }
                } else {
                    onResult(false, null, traducirErrorFirebase(task.exception))
                }
            }
    }

    fun signInWithCredential(
        credential: AuthCredential,
        onResult: (Boolean, Boolean?, String?) -> Unit
    ) {
        val currentUser = firebaseAuth.currentUser
        if (currentUser != null) {
            currentUser.linkWithCredential(credential)
                .addOnSuccessListener { authResult ->
                    val user = authResult.user ?: currentUser
                    verificarOCrearUsuarioSocial(user, onResult)
                }
                .addOnFailureListener { e ->
                    onResult(false, null, traducirErrorFirebase(e))
                }
            return
        }

        firebaseAuth.signInWithCredential(credential)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val user = task.result?.user
                    if (user == null) {
                        firebaseAuth.signOut()
                        onResult(false, null, "No se ha podido obtener el usuario")
                        return@addOnCompleteListener
                    }
                    verificarOCrearUsuarioSocial(user, onResult)
                } else {
                    onResult(false, null, traducirErrorFirebase(task.exception))
                }
            }
    }

    fun signInWithOAuthProvider(
        activity: Activity,
        providerId: String,
        scopes: List<String> = emptyList(),
        customParameters: Map<String, String> = emptyMap(),
        onResult: (Boolean, Boolean?, String?) -> Unit
    ) {
        try {
            val providerBuilder = OAuthProvider.newBuilder(providerId)
            if (scopes.isNotEmpty()) {
                providerBuilder.setScopes(scopes)
            }
            if (customParameters.isNotEmpty()) {
                providerBuilder.addCustomParameters(customParameters)
            }
            val provider = providerBuilder.build()

            val pendingResultTask = firebaseAuth.pendingAuthResult
            if (pendingResultTask != null) {
                pendingResultTask
                    .addOnSuccessListener { authResult ->
                        val user = authResult.user
                        if (user != null) {
                            verificarOCrearUsuarioSocial(user, onResult)
                        } else {
                            onResult(false, null, "No se pudo obtener el usuario")
                        }
                    }
                    .addOnFailureListener { e ->
                        onResult(false, null, traducirErrorFirebase(e))
                    }
            } else {
                firebaseAuth.startActivityForSignInWithProvider(activity, provider)
                    .addOnSuccessListener { authResult ->
                        val user = authResult.user
                        if (user != null) {
                            verificarOCrearUsuarioSocial(user, onResult)
                        } else {
                            onResult(false, null, "No se pudo obtener el usuario")
                        }
                    }
                    .addOnFailureListener { e ->
                        onResult(false, null, traducirErrorFirebase(e))
                    }
            }
        } catch (e: Exception) {
            onResult(false, null, traducirErrorFirebase(e))
        }
    }

    private fun verificarOCrearUsuarioSocial(
        user: FirebaseUser,
        onResult: (Boolean, Boolean?, String?) -> Unit
    ) {
        val userDocRef = firestore.collection("users").document(user.uid)
        userDocRef.get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    val perfilCompleto = document.getBoolean("perfilCompleto") ?: false
                    onResult(true, perfilCompleto, null)
                } else {
                    val userData = hashMapOf(
                        "correo" to (user.email ?: ""),
                        "name" to (user.displayName ?: ""),
                        "foto" to user.photoUrl?.toString(),
                        "perfilCompleto" to false
                    )
                    userDocRef.set(userData)
                        .addOnSuccessListener {
                            onResult(true, false, null)
                        }
                        .addOnFailureListener {
                            onResult(true, false, null)
                        }
                }
            }
            .addOnFailureListener {
                onResult(true, false, null)
            }
    }
}
