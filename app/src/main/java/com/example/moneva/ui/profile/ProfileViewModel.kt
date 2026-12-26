package com.example.moneva.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.moneva.core.network.ApiResult
import com.example.moneva.core.session.SessionManager
import com.example.moneva.core.session.UserSession
import com.example.moneva.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileUiState(
    val isSubmittingPassword: Boolean = false,
    val oldPasswordError: String? = null,
    val newPasswordError: String? = null,
    val confirmPasswordError: String? = null,
    val generalPasswordError: String? = null,
    val message: String? = null,
    val closePasswordDialogSignal: Int = 0
)

class ProfileViewModel(
    private val authRepository: AuthRepository,
    sessionManager: SessionManager
) : ViewModel() {

    val session: StateFlow<UserSession?> = sessionManager.sessionFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    fun clearPasswordErrors() {
        _uiState.update {
            it.copy(
                oldPasswordError = null,
                newPasswordError = null,
                confirmPasswordError = null,
                generalPasswordError = null
            )
        }
    }

    fun consumeMessage() {
        _uiState.update { it.copy(message = null) }
    }

    fun changePassword(oldPassword: String, newPassword: String, confirmPassword: String) {
        var oldErr: String? = null
        var newErr: String? = null
        var confirmErr: String? = null

        if (oldPassword.isEmpty()) oldErr = "Kata sandi lama wajib diisi"
        if (newPassword.length < 8) newErr = "Kata sandi baru minimal 8 karakter"
        else if (newPassword.length > 72) newErr = "Kata sandi baru maksimal 72 karakter"
        else if (newPassword == oldPassword) newErr = "Kata sandi baru harus berbeda dari yang lama"
        if (confirmPassword != newPassword) confirmErr = "Konfirmasi kata sandi tidak sama"

        if (oldErr != null || newErr != null || confirmErr != null) {
            _uiState.update {
                it.copy(
                    oldPasswordError = oldErr,
                    newPasswordError = newErr,
                    confirmPasswordError = confirmErr,
                    generalPasswordError = null
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSubmittingPassword = true,
                    oldPasswordError = null,
                    newPasswordError = null,
                    confirmPasswordError = null,
                    generalPasswordError = null
                )
            }
            when (val result = authRepository.changePassword(oldPassword, newPassword)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmittingPassword = false,
                            message = "Kata sandi berhasil diperbarui",
                            closePasswordDialogSignal = it.closePasswordDialogSignal + 1
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isSubmittingPassword = false,
                            oldPasswordError = result.fieldErrors["oldPassword"],
                            newPasswordError = result.fieldErrors["newPassword"],
                            generalPasswordError = result.message
                        )
                    }
                }
            }
        }
    }

    fun logout(onDone: () -> Unit) {
        viewModelScope.launch {
            authRepository.logout()
            onDone()
        }
    }

    class Factory(
        private val authRepository: AuthRepository,
        private val sessionManager: SessionManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ProfileViewModel(authRepository, sessionManager) as T
        }
    }
}
