package com.example.data.repository

import com.example.data.db.GameSaveDao
import com.example.data.model.GameSave
import kotlinx.coroutines.flow.Flow

class GameRepository(private val gameSaveDao: GameSaveDao) {
    val gameSave: Flow<GameSave?> = gameSaveDao.getGameSave()

    suspend fun saveGame(gameSave: GameSave) {
        gameSaveDao.insertOrUpdate(gameSave)
    }
}
