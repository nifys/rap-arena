package com.raparena.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {
    @Query("SELECT * FROM profile WHERE id = 1")
    fun observeProfile(): Flow<ProfileEntity?>

    @Insert
    suspend fun insertProfile(profile: ProfileEntity)

    @Update
    suspend fun updateProfile(profile: ProfileEntity)

    @Insert
    suspend fun insertBattle(battle: BattleEntity)

    @Query("SELECT * FROM battles ORDER BY timestamp DESC LIMIT 30")
    fun observeBattles(): Flow<List<BattleEntity>>

    @Query("SELECT COUNT(*) FROM battles")
    suspend fun battleCount(): Int
}
