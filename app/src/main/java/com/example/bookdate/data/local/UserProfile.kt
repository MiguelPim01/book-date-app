package com.example.bookdate.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_profile")
data class UserProfile(
    @PrimaryKey val id: Int = 1, // ID fixo pois só existe 1 usuário logado no dispositivo
    val name: String,
    val email: String,
    val bio: String? = ""
)