package com.example.notesapp.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.notesapp.auth.authviewmodel.AuthViewModel
import com.example.notesapp.note.NoteViewModel
import com.example.notesapp.screens.NoteScreen
import com.example.notesapp.screens.auth.LoginScreen
import com.example.notesapp.screens.auth.SignupScreen

@Composable
fun NoteAppNav(modifier: Modifier = Modifier) {
    val navHostController = rememberNavController()
    val authViewModel: AuthViewModel = viewModel()
    val noteViewModel: NoteViewModel = viewModel()

    val startDestination = if (authViewModel.isLoggedIn) "notes" else "login"

    NavHost(
        navController = navHostController,
        startDestination = startDestination,
        modifier = modifier
    ) {
        composable("login") {
            LoginScreen(
                viewModel = authViewModel,
                navHostController = navHostController
            )
        }

        composable("signup") {
            SignupScreen(
                viewModel = authViewModel,
                navHostController = navHostController
            )
        }

        composable("notes") {
            NoteScreen(
                viewModel = noteViewModel,
                userEmail = authViewModel.currentUserEmail,
                onLogout = {
                    noteViewModel.clearListener()
                    authViewModel.logout()
                    navHostController.navigate("login") {
                        popUpTo("notes") { inclusive = true }
                    }
                }
            )
        }
    }
}
