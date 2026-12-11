package vn.maox.auth.data

class AuthRepository(private val api: AuthApi, private val session: SessionManager) {

    suspend fun login(email: String, password: String) {
        session.save(apiCall { api.login(LoginBody(email.trim(), password)) })
    }

    suspend fun signup(name: String, email: String, password: String, confirm: String): SignupOut =
        apiCall { api.signup(SignupBody(email.trim(), password, confirm, name.trim())) }

    suspend fun verifyEmail(email: String, code: String) = apiCall { api.verifyEmail(VerifyBody(email, code)) }
    suspend fun resendOtp(email: String) = apiCall { api.resendOtp(EmailBody(email)) }
    suspend fun forgotPassword(email: String) = apiCall { api.forgotPassword(EmailBody(email.trim())) }
    suspend fun checkResetCode(email: String, code: String) = apiCall { api.checkResetCode(VerifyBody(email.trim(), code)) }
    suspend fun resetPassword(email: String, code: String, newPassword: String) =
        apiCall { api.resetPassword(ResetBody(email.trim(), code, newPassword)) }

    suspend fun me(): Me = apiCall { api.me() }

    suspend fun changePassword(old: String, new: String) {
        apiCall { api.changePassword(PasswordBody(old, new)) }
        session.setPasswordChanged()
    }

    suspend fun logout() {
        val rt = session.refreshToken
        try { apiCall { api.logout(LogoutBody(rt)) } } catch (_: ApiException) { /* thu hồi không được cũng vẫn xoá phiên cục bộ */ }
        session.clear()
    }

    /** Mở app: có phiên đã lưu thì kiểm tra lại với server. Mất mạng thì vẫn cho vào (dùng phiên đã lưu). */
    suspend fun restore() {
        if (!session.hasSession) { session.clear(); return }
        try {
            session.setLoggedIn(apiCall { api.me() }.mustChangePassword)
        } catch (e: ApiException) {
            if (e.code == NETWORK) session.setLoggedIn(session.storedMustChange) else session.clear()
        }
    }
}
