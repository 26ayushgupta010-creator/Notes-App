package com.example.notesapp.auth.authviewmodel

import androidx.lifecycle.ViewModel
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException

class AuthViewModel : ViewModel() {

    private val auth = FirebaseAuth.getInstance()

    val isLoggedIn: Boolean
        get() = auth.currentUser != null

    val currentUserEmail: String
        get() = auth.currentUser?.email.orEmpty()

    fun login(
        email: String,
        password: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        val trimmedEmail = email.trim()
        if (trimmedEmail.isEmpty() || password.isEmpty()) {
            onResult(false, "Please enter both your email and password.")
            return
        }

        auth.signInWithEmailAndPassword(trimmedEmail, password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    onResult(true, null)
                } else {
                    onResult(false, friendlyAuthError(task.exception, isSignup = false))
                }
            }
    }

    fun signup(
        email: String,
        password: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        val trimmedEmail = email.trim()
        when {
            trimmedEmail.isEmpty() || password.isEmpty() -> {
                onResult(false, "Please enter both an email and password.")
                return
            }
            password.length < 6 -> {
                onResult(false, "Use at least 6 characters for your password.")
                return
            }
        }

        auth.createUserWithEmailAndPassword(trimmedEmail, password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    onResult(true, null)
                } else {
                    onResult(false, friendlyAuthError(task.exception, isSignup = true))
                }
            }
    }

    fun logout() {
        auth.signOut()
    }

    private fun friendlyAuthError(exception: Exception?, isSignup: Boolean): String =
        when (exception) {
            is FirebaseAuthInvalidUserException -> "No account found with that email."
            is FirebaseAuthInvalidCredentialsException ->
                if (isSignup) "Please enter a valid email address."
                else "Email or password doesn't look right."
            is FirebaseAuthUserCollisionException -> "An account already exists for that email."
            is FirebaseNetworkException -> "No internet connection. Check your network and try again."
            else -> exception?.localizedMessage
                ?: if (isSignup) "Couldn't create your account." else "Couldn't sign you in."
        }
}
