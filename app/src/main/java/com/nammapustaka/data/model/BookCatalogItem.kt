package com.nammapustaka.data.model

data class BookCatalogItem(
    val book: Book, // Representative book instance
    val totalCopies: Int,
    val availableCopies: Int
)
