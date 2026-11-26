
package com.example.volunteerlink.ui.coordinator

import android.R
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Bundle
import android.view.MenuItem
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.volunteerlink.data.SessionManager
import com.example.volunteerlink.databinding.ActivityCreateEditActivityBinding
import com.example.volunteerlink.model.ActivityItem
import com.example.volunteerlink.model.ActivityStatus
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.util.Calendar
import java.util.Locale
import java.util.UUID

class CreateEditActivityActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCreateEditActivityBinding

    private var editingActivity: ActivityItem? = null

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityCreateEditActivityBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Create / Edit Activity"

        setupPickers()

        @Suppress("DEPRECATION")
        editingActivity =
            intent.getSerializableExtra("activity_item") as? ActivityItem

        if (editingActivity != null) {
            loadActivityForEditing()
        }

        binding.btnSaveActivity.setOnClickListener {
            saveActivity()
        }
    }

    private fun loadActivityForEditing() {
        val activity = editingActivity ?: return

        binding.tvHeaderTitle.text = "Edit Activity"
        binding.btnSaveActivity.text = "Update Activity"

        binding.etTitle.setText(activity.title)
        binding.etDescription.setText(activity.description)
        binding.etLocation.setText(activity.location)
        binding.etDate.setText(activity.date)
        binding.etStartTime.setText(activity.startTime)
        binding.etEndTime.setText(activity.endTime)
        binding.etDeadline.setText(activity.registrationDeadline)
        binding.etMaxParticipants.setText(
            activity.maxParticipants.toString()
        )
    }

    private fun saveActivity() {
        val title = binding.etTitle.text.toString().trim()
        val description = binding.etDescription.text.toString().trim()
        val location = binding.etLocation.text.toString().trim()
        val date = binding.etDate.text.toString().trim()
        val startTime = binding.etStartTime.text.toString().trim()
        val endTime = binding.etEndTime.text.toString().trim()
        val deadline = binding.etDeadline.text.toString().trim()
        val maxParticipantsText =
            binding.etMaxParticipants.text.toString().trim()

        if (
            title.isEmpty() ||
            location.isEmpty() ||
            date.isEmpty() ||
            maxParticipantsText.isEmpty()
        ) {
            Toast.makeText(
                this,
                "Please fill in all required fields",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val maxParticipants =
            maxParticipantsText.toIntOrNull() ?: 0

        if (maxParticipants < 1 || maxParticipants > 500) {
            Toast.makeText(
                this,
                "Max participants must be between 1 and 500",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val firebaseUser = auth.currentUser

        if (firebaseUser == null) {
            Toast.makeText(
                this,
                "Please log in again.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val currentUser = SessionManager.currentUser

        if (currentUser == null) {
            Toast.makeText(
                this,
                "Session expired. Please log in again.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val activityId = editingActivity?.activityId
            ?: UUID.randomUUID().toString()

        val coordinatorId = firebaseUser.uid

        val coordinatorName =
            "${currentUser.firstName} ${currentUser.lastName}".trim()

        val acceptedCount =
            editingActivity?.acceptedCount ?: 0

        val existingStatus =
            editingActivity?.status ?: ActivityStatus.OPEN

        val activityStatus =
            if (acceptedCount >= maxParticipants) {
                ActivityStatus.FULL
            } else if (existingStatus == ActivityStatus.FULL) {
                ActivityStatus.OPEN
            } else {
                existingStatus
            }

        val createdAt =
            editingActivity?.createdAt ?: System.currentTimeMillis()

        val activityItem = ActivityItem(
            activityId = activityId,
            title = title,
            description = description,
            location = location,
            date = date,
            startTime = startTime,
            endTime = endTime,
            registrationDeadline = deadline,
            maxParticipants = maxParticipants,
            acceptedCount = acceptedCount,
            status = activityStatus,
            coordinatorId = coordinatorId,
            coordinatorName = coordinatorName,
            createdAt = createdAt
        )

        saveActivityToFirestore(activityItem)
    }

    private fun saveActivityToFirestore(activity: ActivityItem) {
        binding.btnSaveActivity.isEnabled = false

        val activityData = hashMapOf(
            "activityId" to activity.activityId,
            "title" to activity.title,
            "description" to activity.description,
            "location" to activity.location,
            "date" to activity.date,
            "startTime" to activity.startTime,
            "endTime" to activity.endTime,
            "registrationDeadline" to activity.registrationDeadline,
            "maxParticipants" to activity.maxParticipants,
            "acceptedCount" to activity.acceptedCount,
            "status" to activity.status.name,
            "coordinatorId" to activity.coordinatorId,
            "coordinatorName" to activity.coordinatorName,
            "createdAt" to activity.createdAt
        )

        db.collection("activities")
            .document(activity.activityId)
            .set(activityData)
            .addOnSuccessListener {
                binding.btnSaveActivity.isEnabled = true

                val message = if (editingActivity == null) {
                    "Activity created successfully!"
                } else {
                    "Activity updated successfully!"
                }

                Toast.makeText(
                    this,
                    message,
                    Toast.LENGTH_LONG
                ).show()

                finish()
            }
            .addOnFailureListener { exception ->
                binding.btnSaveActivity.isEnabled = true

                Toast.makeText(
                    this,
                    "Failed to save activity: ${exception.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    private fun setupPickers() {

        // Date picker
        binding.etDate.isFocusable = false
        binding.etDate.isClickable = true

        binding.etDate.setOnClickListener {
            showDatePicker { dateString ->
                binding.etDate.setText(dateString)
            }
        }

        // Registration deadline picker
        binding.etDeadline.isFocusable = false
        binding.etDeadline.isClickable = true

        binding.etDeadline.setOnClickListener {
            showDatePicker { dateString ->
                binding.etDeadline.setText(dateString)
            }
        }

        // Start time picker
        binding.etStartTime.isFocusable = false
        binding.etStartTime.isClickable = true

        binding.etStartTime.setOnClickListener {
            showTimePicker { timeString ->
                binding.etStartTime.setText(timeString)
            }
        }

        // End time picker
        binding.etEndTime.isFocusable = false
        binding.etEndTime.isClickable = true

        binding.etEndTime.setOnClickListener {
            showTimePicker { timeString ->
                binding.etEndTime.setText(timeString)
            }
        }
    }

    private fun showDatePicker(
        onDateSelected: (String) -> Unit
    ) {
        val calendar = Calendar.getInstance()

        DatePickerDialog(
            this,
            { _, year, month, dayOfMonth ->

                val formattedDate = String.format(
                    Locale.getDefault(),
                    "%04d-%02d-%02d",
                    year,
                    month + 1,
                    dayOfMonth
                )

                onDateSelected(formattedDate)
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun showTimePicker(
        onTimeSelected: (String) -> Unit
    ) {
        val calendar = Calendar.getInstance()

        val hour = calendar.get(Calendar.HOUR_OF_DAY)
        val minute = calendar.get(Calendar.MINUTE)

        TimePickerDialog(
            this,
            { _, selectedHour, selectedMinute ->

                val amPm =
                    if (selectedHour < 12) "AM" else "PM"

                val hour12 = when {
                    selectedHour == 0 -> 12
                    selectedHour > 12 -> selectedHour - 12
                    else -> selectedHour
                }

                val formattedTime = String.format(
                    Locale.getDefault(),
                    "%02d:%02d %s",
                    hour12,
                    selectedMinute,
                    amPm
                )

                onTimeSelected(formattedTime)
            },
            hour,
            minute,
            false
        ).show()
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == R.id.home) {
            finish()
            return true
        }

        return super.onOptionsItemSelected(item)
    }
}
