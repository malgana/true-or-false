package com.example.ppoop8.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface GameResultDao {
    @Insert
    suspend fun insertGameResult(result: GameResult)
    
    @Query("SELECT * FROM game_results ORDER BY timestamp DESC")
    fun getAllResults(): Flow<List<GameResult>>
    
    @Query("SELECT * FROM game_results WHERE theme = :theme ORDER BY timestamp DESC")
    fun getResultsByTheme(theme: String): Flow<List<GameResult>>
    
    @Query("SELECT COUNT(*) FROM game_results")
    fun getTotalGamesPlayed(): Flow<Int>
    
    @Query("SELECT AVG(CAST(correctAnswers AS FLOAT) / totalQuestions * 100) FROM game_results")
    fun getAverageAccuracy(): Flow<Float?>
}
