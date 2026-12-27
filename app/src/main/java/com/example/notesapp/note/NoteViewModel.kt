package com.example.notesapp.note

import android.net.Uri
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.example.notesapp.model.Note
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.storage.FirebaseStorage
import java.util.UUID

class NoteViewModel : ViewModel() {

    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()
    private val storage = FirebaseStorage.getInstance()

    val notes = mutableStateListOf<Note>()

    var isLoadingNotes by mutableStateOf(false)
        private set

    private var notesListener: ListenerRegistration? = null
    private var listeningUserId: String? = null

    fun addNote(
        note: Note,
        imageUri: Uri?,
        onComplete: (Boolean, String?) -> Unit
    ) {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            onComplete(false, "Please sign in again to save notes.")
            return
        }

        val enrichedNote = note.copy(
            userId = uid,
            timestamp = System.currentTimeMillis()
        )

        if (imageUri != null) {
            val ref = storage.reference.child("images/$uid/${UUID.randomUUID()}")
            ref.putFile(imageUri)
                .addOnSuccessListener {
                    ref.downloadUrl
                        .addOnSuccessListener { uri ->
                            saveToFirestoreAndMirror(
                                enrichedNote.copy(imageUrl = uri.toString()),
                                onComplete
                            )
                        }
                        .addOnFailureListener { e ->
                            Log.e("Firebase", "Download URL failed: ${e.message}")
                            onComplete(false, e.localizedMessage ?: "Couldn't get image link.")
                        }
                }
                .addOnFailureListener { e ->
                    Log.e("Firebase", "Image upload failed: ${e.message}")
                    onComplete(false, e.localizedMessage ?: "Image upload failed.")
                }
        } else {
            saveToFirestoreAndMirror(enrichedNote, onComplete)
        }
    }

    private fun saveToFirestoreAndMirror(
        note: Note,
        onComplete: (Boolean, String?) -> Unit
    ) {
        val docRef = firestore.collection("notes").document()
        val pushedNote = note.copy(id = docRef.id)

        docRef.set(pushedNote)
            .addOnSuccessListener {
                // Best-effort mirror to Realtime Database if configured in google-services.json
                runCatching {
                    FirebaseDatabase.getInstance().reference
                        .child("notes")
                        .child(pushedNote.userId)
                        .child(docRef.id)
                        .setValue(pushedNote)
                        .addOnFailureListener { e ->
                            Log.w("Firebase", "Realtime DB mirror skipped: ${e.message}")
                        }
                }.onFailure { e ->
                    Log.w("Firebase", "Realtime DB unavailable: ${e.message}")
                }
                onComplete(true, null)
            }
            .addOnFailureListener { e ->
                Log.e("Firebase", "Firestore save failed: ${e.message}")
                onComplete(false, e.localizedMessage ?: "Couldn't save your note.")
            }
    }

    fun deleteNote(
        note: Note,
        onComplete: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        if (note.id.isEmpty()) {
            onComplete(false, "Invalid note.")
            return
        }

        firestore.collection("notes").document(note.id)
            .delete()
            .addOnSuccessListener {
                if (note.imageUrl.isNotEmpty()) {
                    runCatching {
                        storage.getReferenceFromUrl(note.imageUrl)
                            .delete()
                            .addOnFailureListener { e ->
                                Log.w("Firebase", "Image cleanup skipped: ${e.message}")
                            }
                    }
                }
                if (note.userId.isNotEmpty()) {
                    runCatching {
                        FirebaseDatabase.getInstance().reference
                            .child("notes")
                            .child(note.userId)
                            .child(note.id)
                            .removeValue()
                    }
                }
                onComplete(true, null)
            }
            .addOnFailureListener { e ->
                Log.e("Firebase", "Delete failed: ${e.message}")
                onComplete(false, e.localizedMessage ?: "Couldn't delete note.")
            }
    }

    fun listenToRealTimeNotes() {
        val uid = auth.currentUser?.uid ?: return
        if (notesListener != null && listeningUserId == uid) return

        clearListener()
        listeningUserId = uid
        isLoadingNotes = true

        notesListener = firestore.collection("notes")
            .whereEqualTo("userId", uid)
            .addSnapshotListener { snapshot, error ->
                isLoadingNotes = false
                if (error != null) {
                    Log.e("Firebase", "Listen failed: ${error.message}")
                    return@addSnapshotListener
                }
                val fetched = snapshot?.documents
                    ?.mapNotNull { doc ->
                        doc.toObject(Note::class.java)?.copy(id = doc.id)
                    }
                    ?.sortedByDescending { it.timestamp }
                    .orEmpty()

                notes.clear()
                notes.addAll(fetched)
            }
    }

    fun clearListener() {
        notesListener?.remove()
        notesListener = null
        listeningUserId = null
        notes.clear()
        isLoadingNotes = false
    }

    override fun onCleared() {
        super.onCleared()
        clearListener()
    }
}
