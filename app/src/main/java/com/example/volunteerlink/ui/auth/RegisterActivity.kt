package com.example.volunteerlink.ui.auth

import android.R
import android.content.Intent
import android.os.Bundle
import android.view.MenuItem
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.volunteerlink.data.FirestoreUserRepository
import com.example.volunteerlink.data.SessionManager
import com.example.volunteerlink.databinding.ActivityRegisterBinding
import com.example.volunteerlink.model.Role
import com.example.volunteerlink.model.User
import com.example.volunteerlink.ui.coordinator.CoordinatorHomeActivity
import com.example.volunteerlink.ui.volunteer.BrowseActivitiesActivity
import com.google.firebase.auth.FirebaseAuth

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Register Account"

        binding.btnRegister.setOnClickListener {

            val firstName = binding.etFirstName.text.toString().trim()
            val lastName = binding.etLastName.text.toString().trim()
            val email = binding.etEmail.text.toString().trim().lowercase()
            val pass = binding.etPassword.text.toString()
            val phone = binding.etPhone.text.toString().trim()

            val role = if (binding.rbCoordinator.isChecked) {
                Role.COORDINATOR
            } else {
                Role.VOLUNTEER
            }

            if (firstName.isBlank() ||
                lastName.isBlank() ||
                email.isBlank() ||
                pass.isBlank()
            ) {
                Toast.makeText(
                    this,
                    "Please fill in all required fields.",
                    Toast.LENGTH_SHORT
                ).show()

                return@setOnClickListener
            }

            if (pass.length < 6) {
                Toast.makeText(
                    this,
                    "Password must be at least 6 characters.",
                    Toast.LENGTH_SHORT
                ).show()

                return@setOnClickListener
            }

            binding.btnRegister.isEnabled = false

            FirestoreUserRepository.registerUser(
                firstName,
                lastName,
                email,
                pass,
                role,
                phone
            ).addOnCompleteListener { task ->

                binding.btnRegister.isEnabled = true

                if (task.isSuccessful) {

                    val firebaseUid =
                        FirebaseAuth.getInstance().currentUser?.uid

                    if (firebaseUid == null) {
                        Toast.makeText(
                            this,
                            "Account created, but user ID was not found.",
                            Toast.LENGTH_LONG
                        ).show()

                        return@addOnCompleteListener
                    }

                    val user = User(
                        firebaseUid,
                        firstName,
                        lastName,
                        email,
                        role,
                        phone
                    )

                    SessionManager.currentUser = user

                    Toast.makeText(
                        this,
                        "Registration successful!",
                        Toast.LENGTH_LONG
                    ).show()

                    routeUser(user.role)

                } else {

                    val errorMessage =
                        task.exception?.localizedMessage
                            ?: "Registration failed."

                    Toast.makeText(
                        this,
                        errorMessage,
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }

        binding.tvBackToLogin.setOnClickListener {
            finish()
        }
    }

    private fun routeUser(role: Role) {

        val intent = when (role) {
            Role.COORDINATOR ->
                Intent(this, CoordinatorHomeActivity::class.java)

            Role.VOLUNTEER ->
                Intent(this, BrowseActivitiesActivity::class.java)
        }

        intent.flags =
            Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK

        startActivity(intent)
        finish()
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {

        if (item.itemId == R.id.home) {
            finish()
            return true
        }

        return super.onOptionsItemSelected(item)
    }
}
