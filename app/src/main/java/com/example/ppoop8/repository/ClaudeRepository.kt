package com.example.ppoop8.repository

import com.example.ppoop8.api.ClaudeApiService
import com.example.ppoop8.api.ClaudeRequest
import com.example.ppoop8.api.Message
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ClaudeRepository(private val apiService: ClaudeApiService) {

    suspend fun generateQuestion(theme: String, previousQuestions: List<String> = emptyList()): Result<QuestionData> = withContext(Dispatchers.IO) {
        try {
            // Формируем список уже заданных вопросов
            val previousQuestionsText = if (previousQuestions.isNotEmpty()) {
                "\n\nУЖЕ ЗАДАННЫЕ ВОПРОСЫ (НЕ ПОВТОРЯЙ ИХ!):\n" + 
                previousQuestions.mapIndexed { index, q -> "${index + 1}. $q" }.joinToString("\n")
            } else {
                ""
            }
            
            // Выбираем случайный тип факта для разнообразия
            val factTypes = listOf(
                "исторический факт",
                "научный факт", 
                "факт из популярной культуры",
                "географический факт",
                "факт о животных или природе",
                "технологический факт",
                "спортивный факт",
                "необычный или забавный факт"
            )
            val randomType = factTypes.random()
            
            val prompt = """
                Придумай интересный $randomType в стиле игры "Правда или Ложь" на тему "$theme".
                
                Требования:
                1. Факт должен быть интересным и не очевидным
                2. Сделай так чтобы было сложно угадать правда это или ложь
                3. Факт должен быть понятен 14-летнему подростку
                4. ОБЯЗАТЕЛЬНО придумай НОВЫЙ факт, который отличается от всех предыдущих
                5. Факт должен быть связан с темой "$theme", но подходи к теме креативно
                6. Ответь СТРОГО в следующем формате (это важно!):
                
                ФАКТ: [текст факта]
                ОТВЕТ: [ПРАВДА или ЛОЖЬ]
                ОБЪЯСНЕНИЕ: [краткое объяснение почему это правда или ложь]
                
                Пример:
                ФАКТ: В Роблоксе можно получить бесплатные Робаксы просто войдя в игру каждый день
                ОТВЕТ: ЛОЖЬ
                ОБЪЯСНЕНИЕ: Роблокс не дает бесплатные Робаксы за ежедневный вход. Робаксы можно купить или получить через Premium подписку.
                $previousQuestionsText
                
                Теперь придумай свой УНИКАЛЬНЫЙ факт на тему "$theme":
            """.trimIndent()

            val request = ClaudeRequest(
                messages = listOf(
                    Message(role = "user", content = prompt)
                )
            )

            val response = apiService.sendMessage(request)
            val text = response.content.firstOrNull()?.text ?: throw Exception("Пустой ответ от Claude")

            // Парсим ответ
            val lines = text.lines().filter { it.isNotBlank() }
            val factLine = lines.find { it.startsWith("ФАКТ:") }?.substringAfter("ФАКТ:")?.trim()
            val answerLine = lines.find { it.startsWith("ОТВЕТ:") }?.substringAfter("ОТВЕТ:")?.trim()
            val explanationLine = lines.find { it.startsWith("ОБЪЯСНЕНИЕ:") }?.substringAfter("ОБЪЯСНЕНИЕ:")?.trim()

            if (factLine == null || answerLine == null || explanationLine == null) {
                throw Exception("Не удалось распарсить ответ от Claude")
            }

            val isTrue = answerLine.contains("ПРАВДА", ignoreCase = true)

            Result.success(
                QuestionData(
                    question = factLine,
                    isTrue = isTrue,
                    explanation = explanationLine
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

data class QuestionData(
    val question: String,
    val isTrue: Boolean,
    val explanation: String
)
