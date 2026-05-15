package com.nammapustaka.data.model

data class ReviewDto(
    val id: String = "",
    val bookId: String = "",
    val userId: String = "",
    val userName: String = "",
    val rating: Float = 0f,
    val comment: String = "",
    val timestamp: Long = System.currentTimeMillis()
)
