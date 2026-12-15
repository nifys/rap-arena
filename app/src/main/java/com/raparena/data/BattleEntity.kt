package com.raparena.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "battles")
data class BattleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long,
    val mode: String,
    val opponent: String,
    val playerScore: Int,
    val opponentScore: Int,
    val won: Boolean
)
