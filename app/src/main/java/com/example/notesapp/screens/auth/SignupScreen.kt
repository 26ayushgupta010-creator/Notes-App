package com.example.notesapp.screens.auth

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import com.example.notesapp.auth.authviewmodel.AuthViewModel

@Composable
fun SignupScreen(
    modifier: Modifier = Modifier,
    viewModel: AuthViewModel,
    navHostController: NavHostController
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AuthFormContent(
        modifier = modifier,
        title = "Create account",
        subtitle = "Start keeping your notes and photos in one place.",
        email = email,
        onEmailChange = {
            email = it
            errorMessage = null
        },
        password = password,
        onPasswordChange = {
            password = it
            errorMessage = null
        },
        primaryButtonLabel = "Create account",
        loadingLabel = "Creating account...",
        isLoading = isLoading,
        errorMessage = errorMessage,
        onPrimaryClick = {
            isLoading = true
            errorMessage = null
            viewModel.signup(email, password) { success, error ->
                isLoading = false
                if (success) {
                    navHostController.navigate("notes") {
                        popUpTo("login") { inclusive = true }
                    }
                } else {
                    errorMessage = error ?: "Couldn't create your account."
                }
            }
        },
        footerPrompt = "Already have an account?",
        footerActionLabel = "Sign in",
        onFooterActionClick = { navHostController.popBackStack() }
    )
}
