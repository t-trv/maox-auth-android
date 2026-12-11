package vn.maox.auth.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

sealed interface SessionState {
    data object Loading : SessionState
    data object LoggedOut : SessionState
    data class LoggedIn(val mustChangePassword: Boolean) : SessionState
}

class SessionManager(private val store: TokenStore) {
    private val _state = MutableStateFlow<SessionState>(SessionState.Loading)
    val state: StateFlow<SessionState> = _state

    val accessToken get() = store.access
    val refreshToken get() = store.refresh
    val hasSession get() = store.refresh != null
    val storedMustChange get() = store.mustChangePassword

    /** Dùng cho cả đăng nhập lẫn refresh. */
    fun save(t: TokenOut) {
        store.save(t.accessToken, t.refreshToken, t.mustChangePassword)
        _state.value = SessionState.LoggedIn(t.mustChangePassword)
    }

    fun setPasswordChanged() {
        val a = store.access ?: return
        val r = store.refresh ?: return
        store.save(a, r, false)
        _state.value = SessionState.LoggedIn(false)
    }

    fun setLoggedIn(mustChange: Boolean) {
        val a = store.access
        val r = store.refresh
        if (a != null && r != null) store.save(a, r, mustChange)
        _state.value = SessionState.LoggedIn(mustChange)
    }

    fun clear() {
        store.clear()
        _state.value = SessionState.LoggedOut
    }
}
