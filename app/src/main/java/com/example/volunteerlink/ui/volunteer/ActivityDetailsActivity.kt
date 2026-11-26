package com.example.volunteerlink.ui.volunteer

import android.R
import android.os.Bundle
import android.view.MenuItem
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.volunteerlink.data.SessionManager
import com.example.volunteerlink.databinding.ActivityActivityDetailsBinding
import com.example.volunteerlink.model.ActivityItem
import com.example.volunteerlink.model.ActivityStatus
import com.example.volunteerlink.model.Role
import com.example.volunteerlink.model.User
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class ActivityDetailsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityActivityDetailsBinding
    private lateinit var activityItem: ActivityItem

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityActivityDetailsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Activity Details"
        binding.toolbar.setNavigationOnClickListener {
            finish()
        }

        @Suppress("DEPRECATION")
        val receivedActivity =
            intent.getSerializableExtra("activity_item") as? ActivityItem

        if (receivedActivity == null) {
            Toast.makeText(
                this,
                "Activity details could not be loaded.",
                Toast.LENGTH_LONG
            ).show()
            finish()
            return
        }

        activityItem = receivedActivity

        ensureUserSessionLoaded()
        displayActivityDetails()
        checkExistingRegistration()

        binding.btnRequestJoin.setOnClickListener {
            joinActivity()
        }
    }

    private fun ensureUserSessionLoaded() {
        val firebaseUser = auth.currentUser ?: return
        if (SessionManager.currentUser == null) {
            db.collection("users")
                .document(firebaseUser.uid)
                .get()
                .addOnSuccessListener { doc ->
                    if (doc.exists()) {
                        val firstName = doc.getString("firstName") ?: ""
                        val lastName = doc.getString("lastName") ?: ""
                        val email = doc.getString("email") ?: firebaseUser.email ?: ""
                        val phone = doc.getString("phone") ?: ""
                        val roleText = doc.getString("role") ?: "VOLUNTEER"
                        val role = try { Role.valueOf(roleText) } catch (_: Exception) { Role.VOLUNTEER }

                        SessionManager.currentUser = User(
                            firebaseUser.uid, firstName, lastName, email, role, phone
                        )
                        checkUserRole()
                    }
                }
        } else {
            checkUserRole()
        }
    }

    private fun checkUserRole() {
        val user = SessionManager.currentUser ?: return
        if (user.role == Role.COORDINATOR) {
            binding.btnRequestJoin.isEnabled = false
            binding.btnRequestJoin.text = "Coordinators Cannot Join"
        }
    }

    private fun checkExistingRegistration() {
        val firebaseUser = auth.currentUser ?: return
        val registrationId = "${firebaseUser.uid}_${activityItem.activityId}"

        db.collection("registrations")
            .document(registrationId)
            .get()
            .addOnSuccessListener { document ->
                if (document != null && document.exists()) {
                    val status = document.getString("status") ?: "PENDING"
                    when (status) {
                        "ACCEPTED" -> {
                            binding.btnRequestJoin.isEnabled = false
                            binding.btnRequestJoin.text = "Accepted"
                        }
                        "PENDING" -> {
                            binding.btnRequestJoin.isEnabled = false
                            binding.btnRequestJoin.text = "Request Submitted"
                        }
                        "DECLINED" -> {
                            binding.btnRequestJoin.isEnabled = false
                            binding.btnRequestJoin.text = "Request Declined"
                        }
                    }
                }
            }
            .addOnFailureListener {
                // Ignore if document does not exist yet
            }
    }

    private fun displayActivityDetails() {
        binding.tvTitle.text = activityItem.title
        binding.tvCoordinator.text = "Coordinator: ${activityItem.coordinatorName}"
        binding.tvDescription.text = activityItem.description
        binding.tvSchedule.text = "Date: ${activityItem.date}\nTime: ${activityItem.startTime} - ${activityItem.endTime}"
        binding.tvLocation.text = "Location: ${activityItem.location}"
        binding.tvDeadline.text = "Registration Deadline: ${activityItem.registrationDeadline}"
        binding.tvSlots.text = "Participants: ${activityItem.acceptedCount} / ${activityItem.maxParticipants}"
        binding.chipStatus.text = activityItem.status.name

        when (activityItem.status) {
            ActivityStatus.OPEN -> {
                binding.btnRequestJoin.isEnabled = true
                binding.btnRequestJoin.text = "Join Activity"
            }
            ActivityStatus.FULL -> {
                binding.btnRequestJoin.isEnabled = false
                binding.btnRequestJoin.text = "Activity Full"
            }
            ActivityStatus.CANCELLED -> {
                binding.btnRequestJoin.isEnabled = false
                binding.btnRequestJoin.text = "Activity Cancelled"
            }
            ActivityStatus.COMPLETED -> {
                binding.btnRequestJoin.isEnabled = false
                binding.btnRequestJoin.text = "Activity Completed"
            }
        }
    }

    private fun joinActivity() {
        val firebaseUser = auth.currentUser
        if (firebaseUser == null) {
            Toast.makeText(this, "Please log in first.", Toast.LENGTH_LONG).show()
            return
        }

        val userId = firebaseUser.uid
        val activityId = activityItem.activityId

        if (activityId.isBlank()) {
            Toast.makeText(this, "Activity ID is missing.", Toast.LENGTH_LONG).show()
            return
        }

        if (SessionManager.currentUser?.role == Role.COORDINATOR) {
            Toast.makeText(this, "Coordinators cannot join activities as volunteers.", Toast.LENGTH_LONG).show()
            return
        }

        if (activityItem.status != ActivityStatus.OPEN) {
            Toast.makeText(this, "This activity is not open for registration.", Toast.LENGTH_LONG).show()
            return
        }

        if (activityItem.acceptedCount >= activityItem.maxParticipants) {
            Toast.makeText(this, "This activity is already full.", Toast.LENGTH_LONG).show()
            return
        }

        val registrationId = "${userId}_${activityId}"
        val registrationRef = db.collection("registrations").document(registrationId)

        binding.btnRequestJoin.isEnabled = false

        val volunteerName = SessionManager.currentUser?.fullName
            ?: firebaseUser.displayName
            ?: "Volunteer"

        val registrationData = hashMapOf(
            "registrationId" to registrationId,
            "userId" to userId,
            "volunteerId" to userId,
            "volunteerName" to volunteerName,
            "activityId" to activityId,
            "activityTitle" to activityItem.title,
            "activityDate" to activityItem.date,
            "startTime" to activityItem.startTime,
            "endTime" to activityItem.endTime,
            "coordinatorId" to activityItem.coordinatorId,
            "status" to "PENDING",
            "requestedAt" to System.currentTimeMillis()
        )

        registrationRef.set(registrationData)
            .addOnSuccessListener {
                binding.btnRequestJoin.isEnabled = false
                binding.btnRequestJoin.text = "Request Submitted"
                Toast.makeText(this, "Join request submitted successfully!", Toast.LENGTH_LONG).show()
            }
            .addOnFailureListener { exception ->
                binding.btnRequestJoin.isEnabled = true
                Toast.makeText(this, exception.message ?: "Failed to join activity.", Toast.LENGTH_LONG).show()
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
