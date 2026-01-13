package com.example.ppoop8.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ppoop8.api.ClaudeApiService
import com.example.ppoop8.api.ClaudeRequest
import com.example.ppoop8.api.Message
import com.example.ppoop8.data.ApiKeyManager
import kotlinx.coroutines.launch

class ApiKeyViewModel(private val apiKeyManager: ApiKeyManager) : ViewModel() {
    var apiKey by mutableStateOf("")
        private set
    
    var hasApiKey by mutableStateOf(false)
        private set
    
    var isLoading by mutableStateOf(false)
        private set
    
    var errorMessage by mutableStateOf<String?>(null)
        private set

    init {
        hasApiKey = apiKeyManager.hasApiKey()
    }

    fun updateApiKey(newKey: String) {
        apiKey = newKey
        errorMessage = null
    }

    fun deleteApiKey() {
        viewModelScope.launch {
            apiKeyManager.clearApiKey()
            updateApiKey("")
            hasApiKey = false
            errorMessage = "Ключ удален"
        }
    }

    fun saveApiKey(onSuccess: () -> Unit) {
        viewModelScope.launch {
            // Базовая проверка формата
            if (apiKey.isBlank()) {
                errorMessage = "Пожалуйста, введите API ключ"
                return@launch
            }
            
            if (!apiKey.startsWith("sk-ant-")) {
                errorMessage = "API ключ должен начинаться с 'sk-ant-'"
                return@launch
            }
            
            isLoading = true
            errorMessage = null
            
            try {
                // Полная проверка - отправляем тестовый запрос к Claude
                val apiService = ClaudeApiService.create(apiKey)
                val response = apiService.sendMessage(
                    request = ClaudeRequest(
                        model = "claude-sonnet-4-5-20250929",
                        maxTokens = 16,
                        messages = listOf(Message(role = "user", content = "Test"))
                    )
                )
                
                // Если дошли сюда - ключ работает!
                apiKeyManager.saveApiKey(apiKey)
                hasApiKey = true
                onSuccess()
                
            } catch (e: Exception) {
                // Обрабатываем разные типы ошибок
                // Выводим полную ошибку для отладки
                val fullError = "Тип: ${e.javaClass.simpleName}\nСообщение: ${e.message}\nПричина: ${e.cause?.message}"
                
                errorMessage = when {
                    e.message?.contains("401") == true || 
                    e.message?.contains("authentication") == true -> 
                        "❌ Неверный API ключ (401)\n\n$fullError"
                    
                    e.message?.contains("403") == true || 
                    e.message?.contains("forbidden") == true -> 
                        "❌ Доступ запрещён (403)\n\n" +
                        "Возможные причины:\n" +
                        "• Нет доступа к модели Claude\n" +
                        "• Ключ удалён/заблокирован\n" +
                        "• Закончились лимиты\n\n" +
                        "Детали:\n$fullError"
                    
                    e.message?.contains("429") == true -> 
                        "❌ Превышен лимит (429)\n\n$fullError"
                    
                    e.message?.contains("timeout") == true ||
                    e.message?.contains("Unable to resolve host") == true -> 
                        "❌ Нет интернета\n\n$fullError"
                    
                    else -> 
                        "❌ Ошибка проверки:\n\n$fullError"
                }
            } finally {
                isLoading = false
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ApiKeyScreen(
    viewModel: ApiKeyViewModel,
    onApiKeySaved: () -> Unit
) {
    var passwordVisible by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Настройка API ключа") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.Key,
                contentDescription = "API Key",
                modifier = Modifier.size(80.dp),
                tint = MaterialTheme.colorScheme.primary
            )

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "🤖 ПРАВДА ИЛИ ЛОЖЬ",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(32.dp))

            OutlinedTextField(
                value = viewModel.apiKey,
                onValueChange = { viewModel.updateApiKey(it) },
                label = { Text("API ключ Claude") },
                placeholder = { Text("sk-ant-...") },
                modifier = Modifier.fillMaxWidth(),
                visualTransformation = if (passwordVisible) 
                    VisualTransformation.None 
                else 
                    PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                trailingIcon = {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            imageVector = if (passwordVisible) 
                                Icons.Default.Visibility 
                            else 
                                Icons.Default.VisibilityOff,
                            contentDescription = "Показать/Скрыть"
                        )
                    }
                },
                isError = viewModel.errorMessage != null,
                supportingText = {
                    if (viewModel.errorMessage != null) {
                        Text(
                            text = viewModel.errorMessage!!,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                },
                singleLine = true
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Кнопка Сохранения (с автоматической проверкой)
            Button(
                onClick = { viewModel.saveApiKey(onApiKeySaved) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                enabled = !viewModel.isLoading && viewModel.apiKey.isNotBlank()
            ) {
                if (viewModel.isLoading) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 3.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Проверяю ключ...",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                } else {
                    Icon(
                        imageVector = Icons.Default.Save,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Проверить и сохранить",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }

            if (viewModel.hasApiKey) {
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedButton(
                    onClick = { viewModel.deleteApiKey() },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !viewModel.isLoading,
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Удалить ключ"
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Удалить ключ")
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "ℹ️ Информация:",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "• Ключ будет автоматически проверен\n" +
                                "• Отправится тестовый запрос к Claude AI\n" +
                                "• Ключ сохранится только если он работает\n" +
                                "• Ключ хранится зашифрованным на устройстве",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }
    }
}
