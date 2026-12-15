package com.raparena.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "profile")
data class ProfileEntity(
    @PrimaryKey val id: Int = 1,
    val nickname: String = "MC Street",
    val avatarSeed: Int = 7,
    val level: Int = 1,
    val xp: Int = 0,
    val wins: Int = 0,
    val losses: Int = 0,
    val bestScore: Int = 0,
    val battles: Int = 0
)
