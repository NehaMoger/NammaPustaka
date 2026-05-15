package com.nammapustaka.data.model

data class BookDto(
    val id: String = "",
    val title: String = "",
    val author: String = "",
    val description: String = "",
    val descriptionKannada: String = "",
    val category: String = "",
    val totalPages: Int = 0,
    val imageUrl: String = "",
    val status: String = "Available",
    val qrCodeUrl: String = "",
    val totalReviews: Int = 0,
    val averageRating: Double = 0.0
)
