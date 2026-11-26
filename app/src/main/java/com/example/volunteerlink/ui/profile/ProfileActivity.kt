package com.example.volunteerlink.ui.profile

import android.R
import android.content.Intent
import android.os.Bundle
import android.view.MenuItem
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.volunteerlink.data.SessionManager
import com.example.volunteerlink.databinding.ActivityProfileBinding
import com.example.volunteerlink.model.Role
import com.example.volunteerlink.model.User
import com.example.volunteerlink.ui.auth.LoginActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class ProfileActivity : AppCompatActivity() {
    private lateinit var binding: ActivityProfileBinding
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "User Profile"

        displayUserProfile()

        binding.btnLogout.setOnClickListener {
            auth.signOut()
            SessionManager.logout()
            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
        }
    }

    private fun displayUserProfile() {
        val currentUser = SessionManager.currentUser
        if (currentUser != null) {
            bindUser(currentUser)
        } else {
            val firebaseUser = auth.currentUser
            if (firebaseUser != null) {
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

                            val user = User(firebaseUser.uid, firstName, lastName, email, role, phone)
                            SessionManager.currentUser = user
                            bindUser(user)
                        }
                    }
                    .addOnFailureListener {
                        Toast.makeText(this, "Failed to load profile", Toast.LENGTH_SHORT).show()
                    }
            }
        }
    }

    private fun bindUser(user: User) {
        binding.tvName.text = user.fullName
        binding.tvRole.text = "ROLE: ${user.role.name}"
        binding.tvEmail.text = "Email: ${user.email}"
        binding.tvPhone.text = "Phone: ${user.phone.ifEmpty { "Not provided" }}"
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == R.id.home) {
            finish()
            return true
        }
        return super.onOptionsItemSelected(item)
    }
}
