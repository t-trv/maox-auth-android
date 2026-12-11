package vn.maox.auth.ui.auth

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import vn.maox.auth.data.ApiException
import vn.maox.auth.data.AuthRepository

private const val MIN_PASSWORD = 8
private const val RESEND_SECONDS = 60

/** Chạy một thao tác gọi API: bật loading, bắt ApiException thành `error`. */
abstract class FormViewModel : ViewModel() {
    var loading by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)

    protected fun run(block: suspend () -> Unit) {
        viewModelScope.launch {
            loading = true
            error = null
            try { block() } catch (e: ApiException) { error = e.message } finally { loading = false }
        }
    }
}

private fun validEmail(s: String) = s.trim().matches(Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$"))

/** Đếm ngược cho nút "Gửi lại mã". */
abstract class OtpViewModel : FormViewModel() {
    var cooldown by mutableStateOf(0)
    private var timer: Job? = null

    protected fun startCooldown() {
        timer?.cancel()
        timer = viewModelScope.launch {
            cooldown = RESEND_SECONDS
            while (cooldown > 0) { delay(1000); cooldown-- }
        }
    }
}

class LoginViewModel(private val auth: AuthRepository, email: String) : FormViewModel() {
    var email by mutableStateOf(email)
    var password by mutableStateOf("")

    fun submit(onUnverified: (String) -> Unit) {
        if (!validEmail(email) || password.isEmpty()) { error = "Nhập email hợp lệ và mật khẩu"; return }
        run {
            try {
                auth.login(email, password)
            } catch (e: ApiException) {
                if (e.code == "EMAIL_NOT_VERIFIED") onUnverified(email.trim()) else throw e
            }
        }
    }
}

class SignupViewModel(private val auth: AuthRepository) : FormViewModel() {
    var name by mutableStateOf("")
    var email by mutableStateOf("")
    var password by mutableStateOf("")
    var confirm by mutableStateOf("")

    fun submit(onDone: (email: String, verificationRequired: Boolean) -> Unit) {
        error = when {
            name.isBlank() -> "Nhập họ và tên"
            !validEmail(email) -> "Email chưa hợp lệ"
            password.length < MIN_PASSWORD -> "Mật khẩu tối thiểu $MIN_PASSWORD ký tự"
            password != confirm -> "Mật khẩu nhập lại không khớp"
            else -> null
        }
        if (error != null) return
        run {
            val out = auth.signup(name, email, password, confirm)
            onDone(email.trim(), out.verificationRequired)
        }
    }
}

class VerifyEmailViewModel(private val auth: AuthRepository, val email: String) : OtpViewModel() {
    var code by mutableStateOf("")
    var info by mutableStateOf<String?>(null)

    fun onCode(v: String) { code = v.filter(Char::isDigit).take(6) }

    fun submit(onVerified: () -> Unit) {
        if (code.length != 6) { error = "Nhập đủ mã 6 số"; return }
        run { auth.verifyEmail(email, code); onVerified() }
    }

    fun resend() {
        info = null
        run { auth.resendOtp(email); info = "Đã gửi lại mã tới $email"; startCooldown() }
    }
}

class ForgotPasswordViewModel(private val auth: AuthRepository) : OtpViewModel() {
    enum class Step { EMAIL, CODE, NEW_PASSWORD }

    var step by mutableStateOf(Step.EMAIL)
    var email by mutableStateOf("")
    var code by mutableStateOf("")
    var password by mutableStateOf("")
    var confirm by mutableStateOf("")

    fun onCode(v: String) { code = v.filter(Char::isDigit).take(6) }

    fun sendCode() {
        if (!validEmail(email)) { error = "Email chưa hợp lệ"; return }
        // Server luôn trả thành công dù email có tồn tại hay không.
        run { auth.forgotPassword(email); step = Step.CODE; startCooldown() }
    }

    fun checkCode() {
        if (code.length != 6) { error = "Nhập đủ mã 6 số"; return }
        run { auth.checkResetCode(email, code); step = Step.NEW_PASSWORD }
    }

    fun reset(onDone: () -> Unit) {
        error = when {
            password.length < MIN_PASSWORD -> "Mật khẩu tối thiểu $MIN_PASSWORD ký tự"
            password != confirm -> "Mật khẩu nhập lại không khớp"
            else -> null
        }
        if (error != null) return
        run { auth.resetPassword(email, code, password); onDone() }
    }
}

class ChangePasswordViewModel(private val auth: AuthRepository) : FormViewModel() {
    var old by mutableStateOf("")
    var password by mutableStateOf("")
    var confirm by mutableStateOf("")

    fun submit() {
        error = when {
            old.isEmpty() -> "Nhập mật khẩu hiện tại"
            password.length < MIN_PASSWORD -> "Mật khẩu mới tối thiểu $MIN_PASSWORD ký tự"
            password != confirm -> "Mật khẩu nhập lại không khớp"
            else -> null
        }
        if (error != null) return
        run { auth.changePassword(old, password) }
    }

    fun logout() = run { auth.logout() }
}
