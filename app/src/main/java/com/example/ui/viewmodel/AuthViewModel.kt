package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.BranchEntity
import com.example.data.repository.AppResult
import com.example.data.repository.BankQueueRepository
import com.example.security.UserSession
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val isInitializing: Boolean = true,
    val isLoading: Boolean = false,
    val isRegisterMode: Boolean = false,
    val errorMessage: String? = null
)

class AuthViewModel(private val repository: BankQueueRepository) : ViewModel() {
    val session: StateFlow<UserSession?> = repository.session
    val branches: StateFlow<List<BranchEntity>> = repository.branches
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.initialize()
            _uiState.update { it.copy(isInitializing = false) }
        }
    }

    fun toggleMode(registerMode: Boolean) {
        _uiState.update { it.copy(isRegisterMode = registerMode, errorMessage = null) }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun login(email: String, password: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val res = repository.login(email, password)) {
                is AppResult.Success -> _uiState.update { it.copy(isLoading = false, errorMessage = null) }
                is AppResult.Error -> _uiState.update { it.copy(isLoading = false, errorMessage = res.message) }
            }
        }
    }

    fun register(fullName: String, email: String, phone: String, password: String, defaultBranchId: Long?) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val res = repository.registerCustomer(fullName, email, phone, password, defaultBranchId)) {
                is AppResult.Success -> _uiState.update { it.copy(isLoading = false, errorMessage = null) }
                is AppResult.Error -> _uiState.update { it.copy(isLoading = false, errorMessage = res.message) }
            }
        }
    }

    fun logout() {
        repository.logout()
        _uiState.update { it.copy(errorMessage = null, isRegisterMode = false) }
    }
}
