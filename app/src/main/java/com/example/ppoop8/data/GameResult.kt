package com.example.ppoop8.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "game_results")
data class GameResult(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val theme: String,
    val correctAnswers: Int,
    val totalQuestions: Int,
    val timestamp: Long = System.currentTimeMillis()
)
