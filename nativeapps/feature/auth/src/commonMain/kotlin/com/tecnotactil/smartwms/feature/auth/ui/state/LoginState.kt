package com.tecnotactil.smartwms.feature.auth.ui.state

import com.tecnotactil.smartwms.feature.auth.domain.entity.Credentials
import com.tecnotactil.smartwms.feature.auth.domain.entity.User
import com.tecnotactil.smartwms.feature.auth.domain.usecase.LoginUseCase
import com.tecnotactil.smartwms.infrastructure.api.toUserMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val username: String = "",
    val password: String = "",
    val loading: Boolean = false,
    val error: String? = null,
    val loggedInUser: User? = null,
)

class LoginState(
    private val loginUseCase: LoginUseCase,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) {
    private val _state = MutableStateFlow(LoginUiState())
    val state: StateFlow<LoginUiState> = _state.asStateFlow()

    fun onUsernameChange(value: String) {
        _state.update { it.copy(username = value, error = null) }
    }

    fun onPasswordChange(value: String) {
        _state.update { it.copy(password = value, error = null) }
    }

    fun submit() {
        val s = _state.value
        if (s.loading) return
        scope.launch {
            _state.update { it.copy(loading = true, error = null) }
            try {
                val result = loginUseCase.execute(
                    Credentials(username = s.username, password = s.password),
                )
                _state.update {
                    it.copy(loading = false, loggedInUser = result.user, password = "")
                }
            } catch (e: Throwable) {
                _state.update {
                    it.copy(
                        loading = false,
                        error = toUserMessage(e, "No se pudo iniciar sesión"),
                    )
                }
            }
        }
    }
}
