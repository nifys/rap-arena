package com.raparena.data

import android.content.Context
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ProfileStore(context: Context) {
    private val dao = AppDatabase.create(context).dao()
    val profile: Flow<ProfileEntity?> = dao.observeProfile()
    val battles: Flow<List<BattleEntity>> = dao.observeBattles()

    fun ensureProfile() {
        CoroutineScope(Dispatchers.IO).launch {
            if (dao.observeProfile().first() == null) dao.insertProfile(ProfileEntity())
        }
    }

    suspend fun updateProfile(profile: ProfileEntity) = dao.updateProfile(profile)

    suspend fun recordBattle(mode: String, opponent: String, player: Int, enemy: Int) {
        val won = player > enemy
        dao.insertBattle(BattleEntity(
            timestamp = System.currentTimeMillis(), mode = mode, opponent = opponent,
            playerScore = player, opponentScore = enemy, won = won
        ))
        val current = dao.observeProfile().first() ?: ProfileEntity()
        val xpGain = if (won) 120 + player / 10 else 45 + player / 20
        val totalXp = current.xp + xpGain
        val level = 1 + totalXp / 500
        dao.updateProfile(current.copy(
            level = level, xp = totalXp,
            wins = current.wins + if (won) 1 else 0,
            losses = current.losses + if (won) 0 else 1,
            bestScore = maxOf(current.bestScore, player),
            battles = current.battles + 1
        ))
    }
}
