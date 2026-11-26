package com.example.volunteerlink.model

import java.io.Serializable

data class User(
    val uid: String,
    val firstName: String,
    val lastName: String,
    val email: String,
    val role: Role,
    val phone: String = "",
    val createdAt: Long = System.currentTimeMillis()
) : Serializable {
    val fullName: String
        get() = "$firstName $lastName".trim()
}
