package com.example.ppoop8.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ppoop8.data.AppDatabase
import com.example.ppoop8.data.GameResult
import com.example.ppoop8.repository.ClaudeRepository
import com.example.ppoop8.repository.QuestionData
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

sealed class GameState {
    object Loading : GameState()
    data class Question(val data: QuestionData, val questionNumber: Int) : GameState()
    data class Answer(val data: QuestionData, val userAnswer: Boolean, val questionNumber: Int) : GameState()
    data class Finished(val correctAnswers: Int, val totalQuestions: Int) : GameState()
    data class Error(val message: String) : GameState()
}

class GameViewModel(
    private val repository: ClaudeRepository,
    private val database: AppDatabase,
    private val theme: GameTheme,
    val totalQuestions: Int = 10
) : ViewModel() {
    
    var gameState by mutableStateOf<GameState>(GameState.Loading)
        private set
    
    var currentQuestionNumber by mutableIntStateOf(1)
        private set
    
    var correctAnswers by mutableIntStateOf(0)
        private set
    
    // История вопросов в текущей игре для предотвращения повторов
    private val questionHistory = mutableListOf<String>()
    
    init {
        loadNextQuestion()
    }
    
    fun loadNextQuestion() {
        gameState = GameState.Loading
        viewModelScope.launch {
            try {
                // Передаём историю вопросов для предотвращения повторов
                val result = repository.generateQuestion(theme.name, questionHistory)
                result.onSuccess { questionData ->
                    // Добавляем новый вопрос в историю
                    questionHistory.add(questionData.question)
                    gameState = GameState.Question(questionData, currentQuestionNumber)
                }.onFailure { error ->
                    gameState = GameState.Error("Ошибка: ${error.message}")
                }
            } catch (e: Exception) {
                gameState = GameState.Error("Ошибка загрузки вопроса: ${e.message}")
            }
        }
    }
    
    fun submitAnswer(userAnswer: Boolean) {
        val currentState = gameState
        if (currentState is GameState.Question) {
            val isCorrect = userAnswer == currentState.data.isTrue
            if (isCorrect) {
                correctAnswers++
            }
            gameState = GameState.Answer(currentState.data, userAnswer, currentQuestionNumber)
        }
    }
    
    fun nextQuestion() {
        if (currentQuestionNumber >= totalQuestions) {
            finishGame()
        } else {
            currentQuestionNumber++
            loadNextQuestion()
        }
    }
    
    private fun finishGame() {
        viewModelScope.launch {
            // Сохраняем результат в базу данных
            val result = GameResult(
                theme = theme.name,
                correctAnswers = correctAnswers,
                totalQuestions = totalQuestions
            )
            database.gameResultDao().insertGameResult(result)
            
            gameState = GameState.Finished(correctAnswers, totalQuestions)
        }
    }
    
    fun retryQuestion() {
        loadNextQuestion()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameScreen(
    viewModel: GameViewModel,
    theme: GameTheme,
    onBackClick: () -> Unit,
    onGameFinished: (correctAnswers: Int, totalQuestions: Int) -> Unit
) {
    val gameState = viewModel.gameState
    
    // Обработка завершения игры
    LaunchedEffect(gameState) {
        if (gameState is GameState.Finished) {
            delay(500)
            onGameFinished(gameState.correctAnswers, gameState.totalQuestions)
        }
    }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Text("${theme.emoji} ${theme.name}") 
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Выйти"
                        )
                    }
                },
                actions = {
                    Text(
                        text = "${viewModel.currentQuestionNumber}/${viewModel.totalQuestions}",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(end = 16.dp)
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when (gameState) {
                is GameState.Loading -> LoadingContent()
                is GameState.Question -> QuestionContent(
                    questionData = gameState.data,
                    questionNumber = gameState.questionNumber,
                    correctAnswers = viewModel.correctAnswers,
                    onAnswerSelected = viewModel::submitAnswer
                )
                is GameState.Answer -> AnswerContent(
                    questionData = gameState.data,
                    userAnswer = gameState.userAnswer,
                    onNextClick = viewModel::nextQuestion
                )
                is GameState.Error -> ErrorContent(
                    message = gameState.message,
                    onRetryClick = viewModel::retryQuestion,
                    onBackClick = onBackClick
                )
                is GameState.Finished -> {
                    // Это состояние обрабатывается через LaunchedEffect
                }
            }
        }
    }
}

@Composable
fun LoadingContent() {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(64.dp),
            strokeWidth = 6.dp
        )
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = "🤖 Claude думает...",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Придумываю интересный вопрос",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun QuestionContent(
    questionData: QuestionData,
    questionNumber: Int,
    correctAnswers: Int,
    onAnswerSelected: (Boolean) -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    
    LaunchedEffect(questionData) {
        visible = false
        delay(100)
        visible = true
    }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
    ) {
        // Счёт (фиксированный сверху)
        Card(
            modifier = Modifier.align(Alignment.CenterHorizontally),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer
            )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "✅ Правильно: $correctAnswers",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Text(
                    text = "❓ Вопрос: $questionNumber",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Прокручиваемая область с вопросом
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Вопрос
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn() + scaleIn(),
                exit = fadeOut() + scaleOut()
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "🤔",
                            style = MaterialTheme.typography.displayMedium
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = questionData.question,
                            style = MaterialTheme.typography.titleLarge,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Кнопки ответа в одну строку (фиксированные снизу)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = { onAnswerSelected(true) },
                modifier = Modifier
                    .weight(1f)
                    .height(64.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.tertiary
                )
            ) {
                Text(
                    text = "✅ ПРАВДА",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            
            Button(
                onClick = { onAnswerSelected(false) },
                modifier = Modifier
                    .weight(1f)
                    .height(64.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error
                )
            ) {
                Text(
                    text = "❌ ЛОЖЬ",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun AnswerContent(
    questionData: QuestionData,
    userAnswer: Boolean,
    onNextClick: () -> Unit
) {
    val isCorrect = userAnswer == questionData.isTrue
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(modifier = Modifier.height(16.dp))
        
        // Результат
        Text(
            text = if (isCorrect) "🎉" else "😔",
            style = MaterialTheme.typography.displayLarge
        )
        
        Text(
            text = if (isCorrect) "ПРАВИЛЬНО!" else "НЕПРАВИЛЬНО!",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = if (isCorrect) 
                MaterialTheme.colorScheme.tertiary 
            else 
                MaterialTheme.colorScheme.error
        )
        
        // Правильный ответ
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Column(
                modifier = Modifier.padding(20.dp)
            ) {
                Text(
                    text = "Правильный ответ:",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (questionData.isTrue) "✅ ПРАВДА" else "❌ ЛОЖЬ",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (questionData.isTrue)
                        MaterialTheme.colorScheme.tertiary
                    else
                        MaterialTheme.colorScheme.error
                )
            }
        }
        
        // Объяснение
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer
            )
        ) {
            Column(
                modifier = Modifier.padding(20.dp)
            ) {
                Text(
                    text = "💡 Объяснение:",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = questionData.explanation,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
        
        // Кнопка "Далее"
        Button(
            onClick = onNextClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary
            )
        ) {
            Text(
                text = "СЛЕДУЮЩИЙ ВОПРОС →",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun ErrorContent(
    message: String,
    onRetryClick: () -> Unit,
    onBackClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "😕",
            style = MaterialTheme.typography.displayLarge,
            modifier = Modifier.padding(bottom = 16.dp)
        )
        
        Text(
            text = "Упс! Что-то пошло не так",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.errorContainer
            )
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.padding(16.dp),
                textAlign = TextAlign.Center
            )
        }
        
        Spacer(modifier = Modifier.height(32.dp))
        
        Button(
            onClick = onRetryClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            Text(
                text = "🔄 ПОПРОБОВАТЬ СНОВА",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        OutlinedButton(
            onClick = onBackClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            Text(
                text = "← ВЕРНУТЬСЯ В МЕНЮ",
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}
