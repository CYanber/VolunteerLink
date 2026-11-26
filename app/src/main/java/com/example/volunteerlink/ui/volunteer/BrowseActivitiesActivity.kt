package com.example.volunteerlink.ui.volunteer

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.volunteerlink.databinding.ActivityBrowseActivitiesBinding
import com.example.volunteerlink.model.ActivityItem
import com.example.volunteerlink.model.ActivityStatus
import com.example.volunteerlink.ui.adapters.ActivityAdapter
import com.example.volunteerlink.ui.profile.ProfileActivity
import com.google.firebase.firestore.FirebaseFirestore

class BrowseActivitiesActivity : AppCompatActivity() {

    private lateinit var binding: ActivityBrowseActivitiesBinding
    private lateinit var adapter: ActivityAdapter

    private var allActivities = listOf<ActivityItem>()

    private val db = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityBrowseActivitiesBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupRecyclerView()
        setupButtons()
        setupSearch()
    }

    private fun setupRecyclerView() {
        adapter = ActivityAdapter(emptyList()) { activity ->

            val intent = Intent(
                this,
                ActivityDetailsActivity::class.java
            )

            intent.putExtra("activity_item", activity)

            startActivity(intent)
        }

        binding.rvBrowseActivities.layoutManager =
            LinearLayoutManager(this)

        binding.rvBrowseActivities.adapter = adapter
    }

    private fun setupButtons() {
        binding.btnMyAssignments.setOnClickListener {
            startActivity(
                Intent(
                    this,
                    MyAssignmentsActivity::class.java
                )
            )
        }

        binding.btnProfile.setOnClickListener {
            startActivity(
                Intent(
                    this,
                    ProfileActivity::class.java
                )
            )
        }
    }

    private fun setupSearch() {
        binding.etSearch.addTextChangedListener(
            object : TextWatcher {

                override fun beforeTextChanged(
                    s: CharSequence?,
                    start: Int,
                    count: Int,
                    after: Int
                ) {
                }

                override fun onTextChanged(
                    s: CharSequence?,
                    start: Int,
                    before: Int,
                    count: Int
                ) {
                    filterActivities(s.toString())
                }

                override fun afterTextChanged(s: Editable?) {
                }
            }
        )
    }

    override fun onResume() {
        super.onResume()
        loadActivitiesFromFirestore()
    }

    private fun loadActivitiesFromFirestore() {

        db.collection("activities")
            .whereEqualTo("status", "OPEN")
            .get()
            .addOnSuccessListener { documents ->

                val activityList = documents.mapNotNull { document ->

                    try {
                        val data = document.data

                        val activityId =
                            data["activityId"]?.toString()
                                ?: document.id

                        val title =
                            data["title"]?.toString() ?: ""

                        val description =
                            data["description"]?.toString() ?: ""

                        val location =
                            data["location"]?.toString() ?: ""

                        val date =
                            data["date"]?.toString() ?: ""

                        val startTime =
                            data["startTime"]?.toString() ?: ""

                        val endTime =
                            data["endTime"]?.toString() ?: ""

                        val registrationDeadline =
                            data["registrationDeadline"]?.toString() ?: ""

                        val maxParticipants =
                            (data["maxParticipants"] as? Number)?.toInt() ?: 0

                        val acceptedCount =
                            (data["acceptedCount"] as? Number)?.toInt() ?: 0

                        val statusString =
                            data["status"]?.toString() ?: "OPEN"

                        val status =
                            try {
                                ActivityStatus.valueOf(statusString)
                            } catch (e: Exception) {
                                ActivityStatus.OPEN
                            }

                        val coordinatorId =
                            data["coordinatorId"]?.toString() ?: ""

                        val coordinatorName =
                            data["coordinatorName"]?.toString() ?: ""

                        val createdAt =
                            (data["createdAt"] as? Number)?.toLong()
                                ?: System.currentTimeMillis()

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
                }

                allActivities = activityList

                filterActivities(
                    binding.etSearch.text.toString()
                )
            }
            .addOnFailureListener { exception ->

                Toast.makeText(
                    this,
                    "Failed to load activities: ${exception.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    private fun filterActivities(query: String) {

        val searchText = query.lowercase().trim()

        val filteredActivities = if (searchText.isEmpty()) {
            allActivities
        } else {
            allActivities.filter { activity ->

                activity.title.lowercase().contains(searchText) ||
                        activity.location.lowercase().contains(searchText) ||
                        activity.description.lowercase().contains(searchText)
            }
        }

        adapter.updateData(filteredActivities)
    }
}
