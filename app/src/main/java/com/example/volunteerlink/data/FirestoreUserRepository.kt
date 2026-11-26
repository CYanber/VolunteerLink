package com.example.volunteerlink.data

import com.example.volunteerlink.model.Role
import com.google.android.gms.tasks.Task
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

object FirestoreUserRepository {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    fun registerUser(
        firstName: String,
        lastName: String,
        email: String,
        password: String,
        role: Role,
        phone: String
    ): Task<Void> {

        return auth.createUserWithEmailAndPassword(
            email.trim().lowercase(),
            password
        ).continueWithTask { authTask ->

            if (!authTask.isSuccessful) {
                throw authTask.exception
                    ?: Exception("Firebase registration failed.")
            }

            val firebaseUser = authTask.result.user
                ?: throw Exception("Firebase user was not created.")

            val userData = hashMapOf(
                "uid" to firebaseUser.uid,
                "firstName" to firstName,
                "lastName" to lastName,
                "email" to email.trim().lowercase(),
                "role" to role.name,
                "phone" to phone,
                "createdAt" to System.currentTimeMillis()
            )

            db.collection("users")
                .document(firebaseUser.uid)
                .set(userData)
        }
    }
}
