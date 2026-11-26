package com.example.volunteerlink.ui.coordinator

import android.R
import android.content.Intent
import android.os.Bundle
import android.view.MenuItem
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.volunteerlink.databinding.ActivityManageActivityBinding
import com.example.volunteerlink.model.ActivityItem
import com.example.volunteerlink.model.ActivityStatus
import com.example.volunteerlink.model.AttendanceStatus
import com.example.volunteerlink.model.Registration
import com.example.volunteerlink.model.RegistrationStatus
import com.example.volunteerlink.ui.adapters.RequestAdapter
import com.example.volunteerlink.ui.adapters.RosterAdapter
import com.google.android.material.tabs.TabLayout
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class ManageActivityActivity : AppCompatActivity() {
    private lateinit var binding: ActivityManageActivityBinding
    private lateinit var activityItem: ActivityItem
    private lateinit var requestAdapter: RequestAdapter
    private lateinit var rosterAdapter: RosterAdapter
    private var currentTab = 0 // 0: Requests, 1: Roster

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private var allRegistrations = listOf<Registration>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityManageActivityBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Manage Activity"

        @Suppress("DEPRECATION")
        activityItem = intent.getSerializableExtra("activity_item") as? ActivityItem ?: finish().let { return }

        binding.tvActivityTitle.text = activityItem.title
        updateSlotsInfo()

        binding.tabLayout.addTab(binding.tabLayout.newTab().setText("Pending Requests"))
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText("Accepted Roster"))

        requestAdapter = RequestAdapter(emptyList(),
            onAccept = { reg -> acceptRequest(reg) },
            onDecline = { reg -> declineRequest(reg) }
        )

        rosterAdapter = RosterAdapter(emptyList()) { reg, attendance ->
            updateAttendance(reg, attendance)
        }

        binding.rvManageList.layoutManager = LinearLayoutManager(this)
        binding.rvManageList.adapter = requestAdapter

        binding.tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                currentTab = tab?.position ?: 0
                displayTabContent()
            }
            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })

        binding.btnEdit.setOnClickListener {
            val intent = Intent(this, CreateEditActivityActivity::class.java)
            intent.putExtra("activity_item", activityItem)
            startActivity(intent)
        }

        binding.btnCancelActivity.setOnClickListener {
            toggleActivityStatus()
        }
    }

    override fun onResume() {
        super.onResume()
        refreshActivityState()
    }

    private fun refreshActivityState() {
        db.collection("activities")
            .document(activityItem.activityId)
            .get()
            .addOnSuccessListener { doc ->
                if (doc.exists()) {
                    val data = doc.data
                    if (data != null) {
                        val title = data["title"]?.toString() ?: activityItem.title
                        val description = data["description"]?.toString() ?: activityItem.description
                        val location = data["location"]?.toString() ?: activityItem.location
                        val date = data["date"]?.toString() ?: activityItem.date
                        val startTime = data["startTime"]?.toString() ?: activityItem.startTime
                        val endTime = data["endTime"]?.toString() ?: activityItem.endTime
                        val deadline = data["registrationDeadline"]?.toString() ?: activityItem.registrationDeadline
                        val maxParticipants = (data["maxParticipants"] as? Number)?.toInt() ?: activityItem.maxParticipants
                        val acceptedCount = (data["acceptedCount"] as? Number)?.toInt() ?: activityItem.acceptedCount
                        val statusString = data["status"]?.toString() ?: activityItem.status.name
                        val status = try { ActivityStatus.valueOf(statusString) } catch (_: Exception) { activityItem.status }

                        activityItem = ActivityItem(
                            activityId = activityItem.activityId,
                            title = title,
                            description = description,
                            location = location,
                            date = date,
                            startTime = startTime,
                            endTime = endTime,
                            registrationDeadline = deadline,
                            maxParticipants = maxParticipants,
                            acceptedCount = acceptedCount,
                            status = status,
                            coordinatorId = activityItem.coordinatorId,
                            coordinatorName = activityItem.coordinatorName,
                            createdAt = activityItem.createdAt
                        )
                    }
                }
                binding.tvActivityTitle.text = activityItem.title
                updateSlotsInfo()
                loadRegistrationsFromFirestore()
            }
            .addOnFailureListener {
                loadRegistrationsFromFirestore()
            }
    }

    private fun updateSlotsInfo() {
        binding.tvSlotsInfo.text = "Slots: ${activityItem.acceptedCount}/${activityItem.maxParticipants} | Status: ${activityItem.status.name}"
        if (activityItem.status == ActivityStatus.CANCELLED) {
            binding.btnCancelActivity.text = "Reopen Activity"
        } else {
            binding.btnCancelActivity.text = "Cancel Activity"
        }
    }

    private fun loadRegistrationsFromFirestore() {
        val coordId = auth.currentUser?.uid ?: return

        db.collection("registrations")
            .whereEqualTo("coordinatorId", coordId)
            .get()
            .addOnSuccessListener { documents ->
                allRegistrations = documents.mapNotNull { doc ->
                    try {
                        val data = doc.data
                        val actId = data["activityId"]?.toString() ?: ""
                        if (actId != activityItem.activityId) return@mapNotNull null

                        val regId = data["registrationId"]?.toString() ?: doc.id
                        val volId = data["volunteerId"]?.toString() ?: data["userId"]?.toString() ?: ""
                        val volName = data["volunteerName"]?.toString() ?: "Volunteer"
                        val actTitle = data["activityTitle"]?.toString() ?: ""
                        val actDate = data["activityDate"]?.toString() ?: ""
                        val sTime = data["startTime"]?.toString() ?: ""
                        val eTime = data["endTime"]?.toString() ?: ""
                        val coordinatorId = data["coordinatorId"]?.toString() ?: ""
                        val statusString = data["status"]?.toString() ?: "PENDING"
                        val status = try { RegistrationStatus.valueOf(statusString) } catch (_: Exception) { RegistrationStatus.PENDING }
                        val attendanceString = data["attendance"]?.toString()
                        val attendance = if (attendanceString != null) {
                            try { AttendanceStatus.valueOf(attendanceString) } catch (_: Exception) { null }
                        } else null
                        val reqAt = (data["requestedAt"] as? Number)?.toLong() ?: (data["registeredAt"] as? Number)?.toLong() ?: System.currentTimeMillis()
                        val decAt = (data["decidedAt"] as? Number)?.toLong()

                        Registration(
                            registrationId = regId,
                            activityId = actId,
                            volunteerId = volId,
                            volunteerName = volName,
                            activityTitle = actTitle,
                            activityDate = actDate,
                            startTime = sTime,
                            endTime = eTime,
                            coordinatorId = coordinatorId,
                            status = status,
                            attendance = attendance,
                            requestedAt = reqAt,
                            decidedAt = decAt
                        )
                    } catch (_: Exception) {
                        null
                    }
                }
                displayTabContent()
            }
            .addOnFailureListener { exception ->
                Toast.makeText(this, "Failed to load requests: ${exception.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun displayTabContent() {
        if (currentTab == 0) {
            binding.tvSectionHeader.text = "Pending Requests"
            val pending = allRegistrations.filter { it.status == RegistrationStatus.PENDING }
            binding.rvManageList.adapter = requestAdapter
            requestAdapter.updateData(pending)
        } else {
            binding.tvSectionHeader.text = "Accepted Roster"
            val accepted = allRegistrations.filter { it.status == RegistrationStatus.ACCEPTED }
            binding.rvManageList.adapter = rosterAdapter
            rosterAdapter.updateData(accepted)
        }
    }

    private fun acceptRequest(reg: Registration) {
        val regRef = db.collection("registrations").document(reg.registrationId)
        val actRef = db.collection("activities").document(activityItem.activityId)

        db.runTransaction { transaction ->
            val actSnap = transaction.get(actRef)
            val currentAccepted = (actSnap.getLong("acceptedCount") ?: 0L).toInt()
            val maxParticipants = (actSnap.getLong("maxParticipants") ?: 0L).toInt()

            if (currentAccepted >= maxParticipants) {
                throw Exception("Activity is already full.")
            }

            val newAccepted = currentAccepted + 1
            val newStatus = if (newAccepted >= maxParticipants) "FULL" else "OPEN"

            transaction.update(regRef, "status", "ACCEPTED", "decidedAt", System.currentTimeMillis())
            transaction.update(actRef, "acceptedCount", newAccepted, "status", newStatus)
            null
        }.addOnSuccessListener {
            Toast.makeText(this, "Volunteer accepted!", Toast.LENGTH_SHORT).show()
            refreshActivityState()
        }.addOnFailureListener { e ->
            Toast.makeText(this, e.message ?: "Failed to accept volunteer", Toast.LENGTH_SHORT).show()
        }
    }

    private fun declineRequest(reg: Registration) {
        db.collection("registrations")
            .document(reg.registrationId)
            .update(
                "status", "DECLINED",
                "decidedAt", System.currentTimeMillis()
            )
            .addOnSuccessListener {
                Toast.makeText(this, "Volunteer declined", Toast.LENGTH_SHORT).show()
                refreshActivityState()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Failed to decline: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun updateAttendance(reg: Registration, attendance: AttendanceStatus) {
        db.collection("registrations")
            .document(reg.registrationId)
            .update("attendance", attendance.name)
            .addOnSuccessListener {
                Toast.makeText(this, "Attendance marked as ${attendance.name}", Toast.LENGTH_SHORT).show()
                loadRegistrationsFromFirestore()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Failed to update attendance: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun toggleActivityStatus() {
        val newStatus = if (activityItem.status == ActivityStatus.CANCELLED) {
            if (activityItem.acceptedCount >= activityItem.maxParticipants) "FULL" else "OPEN"
        } else {
            "CANCELLED"
        }

        db.collection("activities")
            .document(activityItem.activityId)
            .update("status", newStatus)
            .addOnSuccessListener {
                val msg = if (newStatus == "CANCELLED") "Activity cancelled" else "Activity reopened"
                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
                refreshActivityState()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Failed to update activity: ${e.message}", Toast.LENGTH_SHORT).show()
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
