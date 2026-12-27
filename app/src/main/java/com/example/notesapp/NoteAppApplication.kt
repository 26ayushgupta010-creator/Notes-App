package com.example.notesapp

import android.app.Application
import com.google.firebase.FirebaseApp

class NoteAppApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        FirebaseApp.initializeApp(this)
    }
}
