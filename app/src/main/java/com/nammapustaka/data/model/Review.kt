package com.nammapustaka.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "reviews")
data class Review(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val firebaseId: String? = null,
    val bookId: Int,
    val bookTitle: String,
    val studentName: String,
    val rating: Float,
    val reviewText: String,
    val reviewDate: Long = System.currentTimeMillis()
)
