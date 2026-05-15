package com.nammapustaka.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class User(
    @PrimaryKey val uid: String = "",
    val name: String = "",
    val phone: String = "",
    val email: String = "",
    val role: String = "Student", // "Teacher" or "Student"
    val rollNumber: String = "",
    val className: String = "",
    val points: Int = 0,
    val badges: List<String> = emptyList(),
    val streak: Int = 0,
    val lastActiveDate: Long = 0
)
