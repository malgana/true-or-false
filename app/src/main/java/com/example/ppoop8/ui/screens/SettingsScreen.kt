package com.example.ppoop8.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ppoop8.api.ClaudeApiService
import com.example.ppoop8.api.ClaudeRequest
import com.example.ppoop8.api.Message
import com.example.ppoop8.data.ApiKeyManager
import kotlinx.coroutines.launch
import retrofit2.HttpException

class SettingsViewModel(private val apiKeyManager: ApiKeyManager) : ViewModel() {
    var apiKey by mutableStateOf(apiKeyManager.getApiKey() ?: "")
        private set
    
    var showApiKeyDialog by mutableStateOf(false)
        private set
    
    var isLoading by mutableStateOf(false)
        private set
    
    var errorMessage by mutableStateOf<String?>(null)
        private set
    
    var successMessage by mutableStateOf<String?>(null)
        private set
    
    fun updateApiKey(newKey: String) {
        apiKey = newKey
        errorMessage = null
    }
    
    fun showChangeApiKeyDialog() {
        apiKey = apiKeyManager.getApiKey() ?: ""
        showApiKeyDialog = true
        errorMessage = null
        successMessage = null
    }
    
    fun hideChangeApiKeyDialog() {
        showApiKeyDialog = false
        errorMessage = null
    }
    
    fun saveApiKey() {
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
                val trimmedKey = apiKey.trim()
                val apiService = ClaudeApiService.create(trimmedKey)
                val response = apiService.sendMessage(
                    ClaudeRequest(
                        maxTokens = 16,
                        messages = listOf(Message(role = "user", content = "Hi"))
                    )
                )
                
                // Если дошли сюда - ключ работает!
                apiKeyManager.saveApiKey(trimmedKey)
                successMessage = "✅ API ключ проверен и сохранён!"
                hideChangeApiKeyDialog()
                
            } catch (e: retrofit2.HttpException) {
                // HTTP ошибка от сервера - читаем тело ответа
                val errorBody = e.response()?.errorBody()?.string() ?: "no body"
                val code = e.code()
                
                errorMessage = when (code) {
                    401 -> "❌ Неверный ключ (401)\n$errorBody"
                    403 -> "❌ Доступ запрещён (403)\n$errorBody"
                    429 -> "❌ Лимит превышен (429)\n$errorBody"
                    else -> "❌ HTTP $code\n$errorBody"
                }
            } catch (e: Exception) {
                // Другие ошибки (сеть и т.д.)
                errorMessage = "❌ ${e.javaClass.simpleName}:\n${e.message}"
            } finally {
                isLoading = false
            }
        }
    }
    
    fun clearMessages() {
        errorMessage = null
        successMessage = null
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBackClick: () -> Unit
) {
    // Показываем Snackbar для сообщений
    val snackbarHostState = remember { SnackbarHostState() }
    
    LaunchedEffect(viewModel.successMessage) {
        viewModel.successMessage?.let { message ->
            snackbarHostState.showSnackbar(
                message = message,
                duration = SnackbarDuration.Short
            )
            viewModel.clearMessages()
        }
    }
    
    LaunchedEffect(viewModel.errorMessage) {
        viewModel.errorMessage?.let { message ->
            if (!viewModel.showApiKeyDialog) {
                snackbarHostState.showSnackbar(
                    message = message,
                    duration = SnackbarDuration.Long
                )
                viewModel.clearMessages()
            }
        }
    }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Настройки") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Назад"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Секция API ключа
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Key,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "API Ключ Claude",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Управление ключом доступа",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    Button(
                        onClick = { viewModel.showChangeApiKeyDialog() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Изменить API ключ")
                    }
                }
            }
            
            // Секция о приложении
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "О приложении",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Правда или Ложь v1.0",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = "Игра с Claude AI",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            
            // Информационная карточка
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
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "• API ключ хранится зашифрованным\n" +
                                "• Данные остаются только на вашем устройстве\n" +
                                "• Для игры требуется интернет соединение\n" +
                                "• Claude AI генерирует уникальные вопросы",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }
    }
    
    // Диалог изменения API ключа
    if (viewModel.showApiKeyDialog) {
        ChangeApiKeyDialog(
            viewModel = viewModel,
            onDismiss = { viewModel.hideChangeApiKeyDialog() },
            onSave = { viewModel.saveApiKey() }
        )
    }
}

@Composable
fun ChangeApiKeyDialog(
    viewModel: SettingsViewModel,
    onDismiss: () -> Unit,
    onSave: () -> Unit
) {
    var passwordVisible by remember { mutableStateOf(false) }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Key,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Изменить API ключ")
            }
        },
        text = {
            Column {
                Text(
                    text = "Введите новый API ключ Claude:",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
                
                OutlinedTextField(
                    value = viewModel.apiKey,
                    onValueChange = { viewModel.updateApiKey(it) },
                    label = { Text("API ключ") },
                    placeholder = { Text("sk-ant-api03-...") },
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
                                contentDescription = if (passwordVisible)
                                    "Скрыть ключ"
                                else
                                    "Показать ключ"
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
            }
        },
        confirmButton = {
            Button(
                onClick = onSave,
                enabled = !viewModel.isLoading
            ) {
                if (viewModel.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text("Сохранить")
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !viewModel.isLoading
            ) {
                Text("Отмена")
            }
        }
    )
}
