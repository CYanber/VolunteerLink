
package com.example.volunteerlink.data

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

object FirestoreActivityRepository {

    private val db = FirebaseFirestore.getInstance()

    private val activitiesCollection =
        db.collection("activities")

    fun saveActivity(
        activityId: String,
        activityData: HashMap<String, Any>
    ) {
        activitiesCollection
            .document(activityId)
            .set(activityData)
    }

    fun getActivities(
        onSuccess: (List<HashMap<String, Any>>) -> Unit,
        onError: (Exception) -> Unit
    ) {
        activitiesCollection
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener { documents ->

                val activities = documents.mapNotNull { document ->
                    document.data as? HashMap<String, Any>
                }

                onSuccess(activities)
            }
            .addOnFailureListener { exception ->
                onError(exception)
            }
    }

    fun getOpenActivities(
        onSuccess: (List<HashMap<String, Any>>) -> Unit,
        onError: (Exception) -> Unit
    ) {
        activitiesCollection
            .whereEqualTo("status", "OPEN")
            .get()
            .addOnSuccessListener { documents ->

                val activities = documents.mapNotNull { document ->
                    document.data as? HashMap<String, Any>
                }

                onSuccess(activities)
            }
            .addOnFailureListener { exception ->
                onError(exception)
            }
    }
}
