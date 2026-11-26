
package com.example.volunteerlink.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.android.gms.tasks.Task
import com.google.firebase.firestore.DocumentSnapshot

object FirestoreRegistrationRepository {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    private val registrations =
        db.collection("registrations")

    // Join an activity
    fun joinActivity(
        activityId: String,
        activityTitle: String
    ): Task<Void> {

        val currentUser = auth.currentUser
            ?: throw Exception("Please log in first.")

        val userId = currentUser.uid

        // Use a fixed document ID to prevent duplicate registration
        val registrationId = "${userId}_${activityId}"

        val registrationData = hashMapOf(
            "registrationId" to registrationId,
            "userId" to userId,
            "activityId" to activityId,
            "activityTitle" to activityTitle,
            "status" to "PENDING",
            "registeredAt" to System.currentTimeMillis()
        )

        return registrations
            .document(registrationId)
            .get()
            .continueWithTask { task ->

                if (!task.isSuccessful) {
                    throw task.exception
                        ?: Exception("Could not check registration.")
                }

                if (task.result.exists()) {
                    throw Exception(
                        "You have already joined this activity."
                    )
                }

                registrations
                    .document(registrationId)
                    .set(registrationData)
            }
    }

    // Get the current volunteer's registrations
    fun getMyRegistrations():
            Task<List<DocumentSnapshot>> {

        val currentUser = auth.currentUser
            ?: throw Exception("Please log in first.")

        return registrations
            .whereEqualTo("userId", currentUser.uid)
            .orderBy(
                "registeredAt",
                Query.Direction.DESCENDING
            )
            .get()
            .continueWith { task ->

                if (!task.isSuccessful) {
                    throw task.exception
                        ?: Exception("Could not load registrations.")
                }

                task.result.documents
            }
    }

    // Cancel a registration
    fun cancelRegistration(
        activityId: String
    ): Task<Void> {

        val currentUser = auth.currentUser
            ?: throw Exception("Please log in first.")

        val registrationId =
            "${currentUser.uid}_${activityId}"

        return registrations
            .document(registrationId)
            .delete()
    }
}
