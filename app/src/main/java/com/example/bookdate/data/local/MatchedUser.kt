package com.example.bookdate.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "matched_users")
data class MatchedUser(
    @PrimaryKey val id: String,
    val name: String,
    val age: Int,
    val genres: String,
    val photoUrl: String = "",
    val phone: String = "27 99999-9999",
    val gender: String = "Outro",
    val distanceKm: Int = 0
)