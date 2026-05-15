package com.nammapustaka.data.model

data class GroupedBook(
    val title: String,
    val author: String,
    val category: String,
    val description: String,
    val descriptionKannada: String,
    val totalPages: Int,
    val coverImageUri: String,
    val totalCopies: Int,
    val availableCopies: Int
)
