package com.example.volunteerlink.ui.coordinator

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.volunteerlink.data.SessionManager
import com.example.volunteerlink.databinding.ActivityCoordinatorHomeBinding
import com.example.volunteerlink.model.ActivityItem
import com.example.volunteerlink.model.ActivityStatus
import com.example.volunteerlink.ui.adapters.ActivityAdapter
import com.example.volunteerlink.ui.profile.ProfileActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class CoordinatorHomeActivity : AppCompatActivity() {
    private lateinit var binding: ActivityCoordinatorHomeBinding
    private lateinit var adapter: ActivityAdapter

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCoordinatorHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        adapter = ActivityAdapter(emptyList()) { activity ->
            val intent = Intent(this, ManageActivityActivity::class.java)
            intent.putExtra("activity_item", activity)
            startActivity(intent)
        }

        binding.rvCoordinatorActivities.layoutManager = LinearLayoutManager(this)
        binding.rvCoordinatorActivities.adapter = adapter

        binding.fabCreateActivity.setOnClickListener {
            startActivity(Intent(this, CreateEditActivityActivity::class.java))
        }

        binding.btnProfile.setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        loadActivitiesFromFirestore()
    }

    private fun loadActivitiesFromFirestore() {
        val coordId = auth.currentUser?.uid ?: SessionManager.currentUser?.uid ?: return

        db.collection("activities")
            .whereEqualTo("coordinatorId", coordId)
            .get()
            .addOnSuccessListener { documents ->
                val activityList = documents.mapNotNull { document ->
                    try {
                        val data = document.data
                        val activityId = data["activityId"]?.toString() ?: document.id
                        val title = data["title"]?.toString() ?: ""
                        val description = data["description"]?.toString() ?: ""
                        val location = data["location"]?.toString() ?: ""
                        val date = data["date"]?.toString() ?: ""
                        val startTime = data["startTime"]?.toString() ?: ""
                        val endTime = data["endTime"]?.toString() ?: ""
                        val registrationDeadline = data["registrationDeadline"]?.toString() ?: ""
                        val maxParticipants = (data["maxParticipants"] as? Number)?.toInt() ?: 0
                        val acceptedCount = (data["acceptedCount"] as? Number)?.toInt() ?: 0
                        val statusString = data["status"]?.toString() ?: "OPEN"
                        val status = try { ActivityStatus.valueOf(statusString) } catch (_: Exception) { ActivityStatus.OPEN }
                        val coordinatorId = data["coordinatorId"]?.toString() ?: ""
                        val coordinatorName = data["coordinatorName"]?.toString() ?: ""
                        val createdAt = (data["createdAt"] as? Number)?.toLong() ?: System.currentTimeMillis()

                        ActivityItem(
                            activityId = activityId,
                            title = title,
                            description = description,
                            location = location,
                            date = date,
                            startTime = startTime,
                            endTime = endTime,
                            registrationDeadline = registrationDeadline,
                            maxParticipants = maxParticipants,
                            acceptedCount = acceptedCount,
                            status = status,
                            coordinatorId = coordinatorId,
                            coordinatorName = coordinatorName,
                            createdAt = createdAt
                        )
                    } catch (e: Exception) {
                        null
                    }
                }.sortedByDescending { it.createdAt }

                adapter.updateData(activityList)
            }
            .addOnFailureListener { exception ->
                Toast.makeText(this, "Failed to load activities: ${exception.message}", Toast.LENGTH_SHORT).show()
            }
    }
}
