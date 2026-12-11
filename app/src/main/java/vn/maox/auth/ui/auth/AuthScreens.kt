package vn.maox.auth.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import vn.maox.auth.ui.BackBar
import vn.maox.auth.ui.ErrorText
import vn.maox.auth.ui.Field
import vn.maox.auth.ui.FormColumn
import vn.maox.auth.ui.Hint
import vn.maox.auth.ui.LinkButton
import vn.maox.auth.ui.NoticeText
import vn.maox.auth.ui.PrimaryButton
import vn.maox.auth.ui.SecondaryButton
import vn.maox.auth.ui.Title

@Composable
fun LoginScreen(
    vm: LoginViewModel,
    notice: String?,
    onSignup: () -> Unit,
    onForgot: () -> Unit,
    onUnverified: (String) -> Unit,
) = FormColumn {
    Spacer(Modifier.height(48.dp))
    Title("Đăng nhập")
    NoticeText(notice)
    Field("Email", vm.email, { vm.email = it }, keyboard = KeyboardType.Email)
    Field("Mật khẩu", vm.password, { vm.password = it }, password = true, imeAction = ImeAction.Done)
    ErrorText(vm.error)
    PrimaryButton("Đăng nhập", { vm.submit(onUnverified) }, loading = vm.loading)
    LinkButton("Quên mật khẩu?", onForgot)
    LinkButton("Chưa có tài khoản? Đăng ký", onSignup)
}

@Composable
fun SignupScreen(vm: SignupViewModel, onBack: () -> Unit, onDone: (String, Boolean) -> Unit) = FormColumn {
    BackBar(onBack)
    Title("Đăng ký")
    Field("Họ và tên", vm.name, { vm.name = it })
    Field("Email", vm.email, { vm.email = it }, keyboard = KeyboardType.Email)
    Field("Mật khẩu", vm.password, { vm.password = it }, password = true)
    Field("Nhập lại mật khẩu", vm.confirm, { vm.confirm = it }, password = true, imeAction = ImeAction.Done)
    ErrorText(vm.error)
    PrimaryButton("Tạo tài khoản", { vm.submit(onDone) }, loading = vm.loading)
}

@Composable
fun VerifyEmailScreen(vm: VerifyEmailViewModel, onBack: () -> Unit, onVerified: () -> Unit) = FormColumn {
    BackBar(onBack)
    Title("Xác minh email")
    Hint("Nhập mã 6 số đã gửi tới ${vm.email}.")
    Field("Mã xác minh", vm.code, vm::onCode, keyboard = KeyboardType.NumberPassword, imeAction = ImeAction.Done)
    NoticeText(vm.info)
    ErrorText(vm.error)
    PrimaryButton("Xác minh", { vm.submit(onVerified) }, loading = vm.loading)
    LinkButton(
        if (vm.cooldown > 0) "Gửi lại mã (${vm.cooldown}s)" else "Gửi lại mã",
        vm::resend,
        enabled = vm.cooldown == 0 && !vm.loading,
    )
}

@Composable
fun ForgotPasswordScreen(vm: ForgotPasswordViewModel, onBack: () -> Unit, onDone: () -> Unit) = FormColumn {
    BackBar(onBack)
    Title("Quên mật khẩu")
    when (vm.step) {
        ForgotPasswordViewModel.Step.EMAIL -> {
            Hint("Nhập email, chúng tôi gửi mã xác minh.")
            Field("Email", vm.email, { vm.email = it }, keyboard = KeyboardType.Email, imeAction = ImeAction.Done)
            ErrorText(vm.error)
            PrimaryButton("Gửi mã", vm::sendCode, loading = vm.loading)
        }
        ForgotPasswordViewModel.Step.CODE -> {
            Hint("Nếu email ${vm.email} có tài khoản, mã 6 số đã được gửi tới.")
            Field("Mã xác minh", vm.code, vm::onCode, keyboard = KeyboardType.NumberPassword, imeAction = ImeAction.Done)
            ErrorText(vm.error)
            PrimaryButton("Tiếp tục", vm::checkCode, loading = vm.loading)
            LinkButton(
                if (vm.cooldown > 0) "Gửi lại mã (${vm.cooldown}s)" else "Gửi lại mã",
                vm::sendCode,
                enabled = vm.cooldown == 0 && !vm.loading,
            )
        }
        ForgotPasswordViewModel.Step.NEW_PASSWORD -> {
            Field("Mật khẩu mới", vm.password, { vm.password = it }, password = true)
            Field("Nhập lại mật khẩu mới", vm.confirm, { vm.confirm = it }, password = true, imeAction = ImeAction.Done)
            ErrorText(vm.error)
            PrimaryButton("Đặt lại mật khẩu", { vm.reset(onDone) }, loading = vm.loading)
        }
    }
}

@Composable
fun ChangePasswordScreen(vm: ChangePasswordViewModel) = FormColumn {
    Spacer(Modifier.height(32.dp))
    Title("Đổi mật khẩu")
    Hint("Tài khoản của bạn cần đổi mật khẩu trước khi tiếp tục.")
    Field("Mật khẩu hiện tại", vm.old, { vm.old = it }, password = true)
    Field("Mật khẩu mới", vm.password, { vm.password = it }, password = true)
    Field("Nhập lại mật khẩu mới", vm.confirm, { vm.confirm = it }, password = true, imeAction = ImeAction.Done)
    ErrorText(vm.error)
    PrimaryButton("Cập nhật", vm::submit, loading = vm.loading)
    SecondaryButton("Đăng xuất", vm::logout, enabled = !vm.loading)
}
