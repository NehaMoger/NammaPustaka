package com.nammapustaka.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "transactions")
data class Transaction(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val firebaseId: String? = null,
    val bookId: Int,
    val bookTitle: String,
    val studentName: String,
    val studentId: String,
    val studentClass: String,
    val studentSection: String = "",
    val rollNumber: String = "",
    val issueDate: Long = System.currentTimeMillis(),
    val dueDate: Long,
    val returnDate: Long? = null,
    val isReturned: Boolean = false,
    val pagesRead: Int = 0,
    val fineAmount: Double = 0.0
)
