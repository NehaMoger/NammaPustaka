package com.nammapustaka.data.model

import com.google.firebase.Timestamp

data class BorrowRecord(
    val id: String = "",
    val bookId: String = "",
    val bookTitle: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val studentClass: String = "",
    val studentSection: String = "",
    val rollNumber: String = "",
    val borrowDate: Timestamp? = null,
    val dueDate: Timestamp? = null,
    val returnedDate: Timestamp? = null,
    val pagesRead: Int = 0,
    val status: String = "Active" // "Active", "Returned"
)
