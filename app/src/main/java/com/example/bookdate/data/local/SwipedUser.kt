package com.example.bookdate.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "swiped_users")
data class SwipedUser(
    @PrimaryKey val id: String
)