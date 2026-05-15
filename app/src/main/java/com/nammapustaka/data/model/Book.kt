package com.nammapustaka.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "books")
data class Book(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val firebaseId: String? = null,
    val title: String,
    val author: String,
    val category: String,
    val description: String,
    val descriptionKannada: String = "",
    val totalPages: Int = 0,
    val isAvailable: Boolean = true,
    val borrowedBy: String? = null,
    val borrowedById: String? = null,
    val studentClass: String? = null,
    val borrowedDate: Long? = null,
    val dueDate: Long? = null,
    val qrCode: String = "",
    val qrCodeUrl: String? = null,
    val coverImageUri: String = "",
    val addedDate: Long = System.currentTimeMillis()
)
