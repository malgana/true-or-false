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
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.window.Dialog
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
                val trimmedKey = apiKey.trim()
                val apiService = ClaudeApiService.create(trimmedKey)
                apiService.sendMessage(
                    ClaudeRequest(
                        maxTokens = 16,
                        messages = listOf(Message(role = "user", content = "Hi"))
                    )
                )

                apiKeyManager.saveApiKey(trimmedKey)
                successMessage = "✅ API ключ проверен и сохранён!"
                hideChangeApiKeyDialog()

            } catch (e: HttpException) {
                val errorBody = e.response()?.errorBody()?.string() ?: "no body"
                val code = e.code()

                errorMessage = when (code) {
                    401 -> "❌ Неверный ключ (401)\n$errorBody"
                    403 -> "❌ Доступ запрещён (403)\n$errorBody"
                    429 -> "❌ Лимит превышен (429)\n$errorBody"
                    else -> "❌ HTTP $code\n$errorBody"
                }
            } catch (e: Exception) {
                errorMessage = "❌ ${e.javaClass.simpleName}:\n${e.message}"
            } finally {
                isLoading = false
            }
        }
    }

    fun deleteApiKey() {
        viewModelScope.launch {
            apiKeyManager.clearApiKey()
            apiKey = ""
            successMessage = "🗑️ API ключ удален"
            hideChangeApiKeyDialog()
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

    if (viewModel.showApiKeyDialog) {
        ChangeApiKeyDialog(
            viewModel = viewModel,
            onDismiss = { viewModel.hideChangeApiKeyDialog() },
            onSave = { viewModel.saveApiKey() },
            onDelete = { viewModel.deleteApiKey() }
        )
    }
}

@Composable
fun ChangeApiKeyDialog(
    viewModel: SettingsViewModel,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit
) {
    var passwordVisible by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            tonalElevation = 6.dp,
            color = MaterialTheme.colorScheme.surface
        ) {
            Box {
                Column(
                    modifier = Modifier.padding(24.dp)
                ) {
                    // Отступ сверху для крестика
                    Spacer(modifier = Modifier.height(16.dp))

                    // Заголовок
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Key,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Изменить API ключ",
                            style = MaterialTheme.typography.headlineSmall
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                // Описание
                Text(
                    text = "Введите новый API ключ Claude или удалите текущий.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Поле ввода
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

                Spacer(modifier = Modifier.height(24.dp))

                // Кнопки внизу: Удалить слева, Сохранить справа
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Удалить - деструктивная кнопка слева
                    TextButton(
                        onClick = onDelete,
                        enabled = !viewModel.isLoading,
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Text("Удалить")
                    }

                    // Сохранить - основная кнопка справа
                    Button(
                        onClick = onSave,
                        enabled = !viewModel.isLoading && viewModel.apiKey.isNotBlank()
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
                }
                }

                // Крестик в правом верхнем углу в кружке
                Surface(
                    onClick = onDismiss,
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Закрыть",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
