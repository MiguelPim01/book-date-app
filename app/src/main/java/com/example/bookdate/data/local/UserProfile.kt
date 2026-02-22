package com.example.bookdate.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_profile")
data class UserProfile(
    @PrimaryKey val id: Int = 1,
    val name: String,
    val email: String,
    val bio: String? = "",
    val photoUri: String? = null,
    val gender: String? = null,
    val sexualPreference: String? = null,
    val cep: String? = null,
    val address: String? = null,
    val maxDistance: Int = 50
)