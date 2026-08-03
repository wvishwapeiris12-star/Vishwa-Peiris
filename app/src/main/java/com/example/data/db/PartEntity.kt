package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "parts")
data class PartEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val nameSinhala: String = "",
    val defaultPrice: Double,
    val category: String = "General",
    val code: String = "",
    val isPopular: Boolean = true
)
