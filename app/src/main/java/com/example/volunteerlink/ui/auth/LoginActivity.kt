package com.example.volunteerlink.ui.auth

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.volunteerlink.data.SessionManager
import com.example.volunteerlink.databinding.ActivityLoginBinding
import com.example.volunteerlink.model.Role
import com.example.volunteerlink.model.User
import com.example.volunteerlink.ui.coordinator.CoordinatorHomeActivity
import com.example.volunteerlink.ui.volunteer.BrowseActivitiesActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Check if user is already logged in
        val firebaseUser = auth.currentUser
        if (firebaseUser != null) {
            checkAutoLogin(firebaseUser.uid)
        }

        // Login button
        binding.btnLogin.setOnClickListener {
            loginUser()
        }

        // Register link
        binding.tvToRegister.setOnClickListener {
            startActivity(
                Intent(this, RegisterActivity::class.java)
            )
        }

        // Demo coordinator login
        binding.btnDemoCoord.setOnClickListener {
            binding.etEmail.setText("coordinator@example.com")
            binding.etPassword.setText("password123")
        }

        // Demo volunteer login
        binding.btnDemoVol.setOnClickListener {
            binding.etEmail.setText("volunteer@example.com")
            binding.etPassword.setText("password123")
        }
    }

    private fun checkAutoLogin(uid: String) {
        binding.btnLogin.isEnabled = false

        db.collection("users")
            .document(uid)
            .get()
            .addOnSuccessListener { document ->
                binding.btnLogin.isEnabled = true

                if (!document.exists()) {
                    auth.signOut()
                    return@addOnSuccessListener
                }

                val firstName = document.getString("firstName") ?: ""
                val lastName = document.getString("lastName") ?: ""
                val userEmail = document.getString("email") ?: ""
                val phone = document.getString("phone") ?: ""
                val roleText = document.getString("role") ?: "VOLUNTEER"

                val role = try {
                    Role.valueOf(roleText)
                } catch (_: Exception) {
                    Role.VOLUNTEER
                }

                val user = User(
                    uid,
                    firstName,
                    lastName,
                    userEmail,
                    role,
                    phone
                )

                SessionManager.currentUser = user
                openHomePage(role)
            }
            .addOnFailureListener {
                binding.btnLogin.isEnabled = true
            }
    }

    private fun loginUser() {
        val email = binding.etEmail.text.toString()
            .trim()
            .lowercase()

        val password = binding.etPassword.text.toString()

        if (email.isEmpty()) {
            binding.etEmail.error = "Enter your email"
            binding.etEmail.requestFocus()
            return
        }

        if (password.isEmpty()) {
            binding.etPassword.error = "Enter your password"
            binding.etPassword.requestFocus()
            return
        }

        binding.btnLogin.isEnabled = false

        auth.signInWithEmailAndPassword(email, password)
            .addOnSuccessListener { result ->

                val firebaseUser = result.user

                if (firebaseUser == null) {
                    binding.btnLogin.isEnabled = true
                    Toast.makeText(
                        this,
                        "Login failed. Please try again.",
                        Toast.LENGTH_SHORT
                    ).show()
                    return@addOnSuccessListener
                }

                val uid = firebaseUser.uid

                db.collection("users")
                    .document(uid)
                    .get()
                    .addOnSuccessListener { document ->

                        if (!document.exists()) {
                            binding.btnLogin.isEnabled = true

                            auth.signOut()

                            Toast.makeText(
                                this,
                                "Your user profile was not found in Firestore. Please contact the app coordinator.",
                                Toast.LENGTH_LONG
                            ).show()

                            return@addOnSuccessListener
                        }

                        val firstName =
                            document.getString("firstName") ?: ""

                        val lastName =
                            document.getString("lastName") ?: ""

                        val userEmail =
                            document.getString("email") ?: email

                        val phone =
                            document.getString("phone") ?: ""

                        val roleText =
                            document.getString("role") ?: "VOLUNTEER"

                        val role = try {
                            Role.valueOf(roleText)
                        } catch (_: Exception) {
                            Role.VOLUNTEER
                        }

                        val user = User(
                            uid,
                            firstName,
                            lastName,
                            userEmail,
                            role,
                            phone
                        )

                        SessionManager.currentUser = user

                        Toast.makeText(
                            this,
                            "Welcome, $firstName!",
                            Toast.LENGTH_SHORT
                        ).show()

                        openHomePage(role)
                    }
                    .addOnFailureListener { exception ->
                        binding.btnLogin.isEnabled = true

                        Toast.makeText(
                            this,
                            "Failed to load user profile: ${exception.message}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
            }
            .addOnFailureListener { exception ->
                binding.btnLogin.isEnabled = true

                Toast.makeText(
                    this,
                    "Login failed: ${exception.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    private fun openHomePage(role: Role) {
        val intent = if (role == Role.COORDINATOR) {
            Intent(this, CoordinatorHomeActivity::class.java)
        } else {
            Intent(this, BrowseActivitiesActivity::class.java)
        }

        intent.flags =
            Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK

        startActivity(intent)
        finish()
    }
}
