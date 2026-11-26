package com.example.volunteerlink.ui.volunteer

import android.R
import android.os.Bundle
import android.view.MenuItem
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.volunteerlink.data.SessionManager
import com.example.volunteerlink.databinding.ActivityMyAssignmentsBinding
import com.example.volunteerlink.model.AttendanceStatus
import com.example.volunteerlink.model.Registration
import com.example.volunteerlink.model.RegistrationStatus
import com.example.volunteerlink.ui.adapters.AssignmentAdapter
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class MyAssignmentsActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMyAssignmentsBinding
    private lateinit var adapter: AssignmentAdapter

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMyAssignmentsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "My Assignments"

        adapter = AssignmentAdapter(emptyList()) { reg ->
            cancelRegistrationInFirestore(reg)
        }

        binding.rvAssignments.layoutManager = LinearLayoutManager(this)
        binding.rvAssignments.adapter = adapter
    }

    override fun onResume() {
        super.onResume()
        loadAssignments()
    }

    private fun loadAssignments() {
        val volId = auth.currentUser?.uid ?: SessionManager.currentUser?.uid ?: return

        db.collection("registrations")
            .whereEqualTo("userId", volId)
            .get()
            .addOnSuccessListener { documents ->
                val list = documents.mapNotNull { doc ->
                    try {
                        val data = doc.data
                        val regId = data["registrationId"]?.toString() ?: doc.id
                        val actId = data["activityId"]?.toString() ?: ""
                        val volunteerId = data["volunteerId"]?.toString() ?: data["userId"]?.toString() ?: ""
                        val volunteerName = data["volunteerName"]?.toString() ?: ""
                        val activityTitle = data["activityTitle"]?.toString() ?: ""
                        val activityDate = data["activityDate"]?.toString() ?: ""
                        val startTime = data["startTime"]?.toString() ?: ""
                        val endTime = data["endTime"]?.toString() ?: ""
                        val coordinatorId = data["coordinatorId"]?.toString() ?: ""
                        val statusString = data["status"]?.toString() ?: "PENDING"
                        val status = try { RegistrationStatus.valueOf(statusString) } catch (_: Exception) { RegistrationStatus.PENDING }
                        val attendanceString = data["attendance"]?.toString()
                        val attendance = if (attendanceString != null) {
                            try { AttendanceStatus.valueOf(attendanceString) } catch (_: Exception) { null }
                        } else null
                        val requestedAt = (data["requestedAt"] as? Number)?.toLong() ?: (data["registeredAt"] as? Number)?.toLong() ?: System.currentTimeMillis()
                        val decidedAt = (data["decidedAt"] as? Number)?.toLong()

                        Registration(
                            registrationId = regId,
                            activityId = actId,
                            volunteerId = volunteerId,
                            volunteerName = volunteerName,
                            activityTitle = activityTitle,
                            activityDate = activityDate,
                            startTime = startTime,
                            endTime = endTime,
                            coordinatorId = coordinatorId,
                            status = status,
                            attendance = attendance,
                            requestedAt = requestedAt,
                            decidedAt = decidedAt
                        )
                    } catch (_: Exception) {
                        null
                    }
                }.sortedByDescending { it.requestedAt }

                adapter.updateData(list)
            }
            .addOnFailureListener { exception ->
                Toast.makeText(this, "Failed to load assignments: ${exception.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun cancelRegistrationInFirestore(reg: Registration) {
        val regRef = db.collection("registrations").document(reg.registrationId)

        regRef.delete()
            .addOnSuccessListener {
                Toast.makeText(this, "Registration cancelled successfully", Toast.LENGTH_SHORT).show()
                loadAssignments()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Failed to cancel: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == R.id.home) {
            finish()
            return true
        }
        return super.onOptionsItemSelected(item)
    }
}
