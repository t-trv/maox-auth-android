package vn.maox.auth.ui

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.lifecycle.viewmodel.initializer
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import vn.maox.auth.AppContainer
import vn.maox.auth.MaoxApp
import vn.maox.auth.data.SessionState
import vn.maox.auth.ui.auth.ChangePasswordScreen
import vn.maox.auth.ui.auth.ChangePasswordViewModel
import vn.maox.auth.ui.auth.ForgotPasswordScreen
import vn.maox.auth.ui.auth.ForgotPasswordViewModel
import vn.maox.auth.ui.auth.LoginScreen
import vn.maox.auth.ui.auth.LoginViewModel
import vn.maox.auth.ui.auth.SignupScreen
import vn.maox.auth.ui.auth.SignupViewModel
import vn.maox.auth.ui.auth.VerifyEmailScreen
import vn.maox.auth.ui.auth.VerifyEmailViewModel
import vn.maox.auth.ui.home.HomeScreen
import vn.maox.auth.ui.home.HomeViewModel

@Composable
private inline fun <reified VM : androidx.lifecycle.ViewModel> container(key: String? = null, crossinline create: (AppContainer) -> VM): VM {
    val app = LocalContext.current.applicationContext as MaoxApp
    return viewModel(key = key, factory = viewModelFactory { initializer { create(app.container) } })
}

/** Cổng vào: trạng thái phiên quyết định màn hình, không cần điều hướng tay sau khi đăng nhập/đăng xuất. */
@Composable
fun MaoxRoot(app: AppContainer) {
    val state by app.session.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { app.auth.restore() }
    MaoxTheme {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            when (val s = state) {
                SessionState.Loading -> Splash()
                SessionState.LoggedOut -> Box(Modifier.safeDrawingPadding()) { AuthNav() }
                is SessionState.LoggedIn -> Box(Modifier.safeDrawingPadding()) {
                    if (s.mustChangePassword) ChangePasswordScreen(container { ChangePasswordViewModel(it.auth) })
                    else HomeScreen(container { HomeViewModel(it.auth) })
                }
            }
        }
    }
}

@Composable
private fun Splash() = Box(Modifier.fillMaxSize().background(Color(0xFF777777)), Alignment.Center) {
    Text("Maox Auth", color = Color.White, style = MaterialTheme.typography.headlineMedium)
}

private val NOTICES = mapOf(
    "verified" to "Email đã được xác minh. Hãy đăng nhập.",
    "created" to "Tạo tài khoản thành công. Hãy đăng nhập.",
    "reset" to "Đã đặt lại mật khẩu. Hãy đăng nhập bằng mật khẩu mới.",
)

private const val LOGIN = "login?email={email}&notice={notice}"

private fun loginRoute(email: String = "", notice: String = "") = "login?email=${Uri.encode(email)}&notice=$notice"

@Composable
private fun AuthNav() {
    val nav = rememberNavController()
    val toLogin = { notice: String, email: String ->
        nav.navigate(loginRoute(email, notice)) { popUpTo(0) }
    }
    NavHost(nav, startDestination = LOGIN) {
        composable(
            LOGIN,
            arguments = listOf(
                navArgument("email") { type = NavType.StringType; defaultValue = "" },
                navArgument("notice") { type = NavType.StringType; defaultValue = "" },
            ),
        ) { e ->
            val email = e.arguments?.getString("email").orEmpty()
            LoginScreen(
                vm = container { LoginViewModel(it.auth, email) },
                notice = NOTICES[e.arguments?.getString("notice")],
                onSignup = { nav.navigate("signup") },
                onForgot = { nav.navigate("forgot") },
                onUnverified = { nav.navigate("verify?email=${Uri.encode(it)}") },
            )
        }
        composable("signup") {
            SignupScreen(
                vm = container { SignupViewModel(it.auth) },
                onBack = { nav.popBackStack() },
                onDone = { email, needVerify ->
                    if (needVerify) nav.navigate("verify?email=${Uri.encode(email)}") else toLogin("created", email)
                },
            )
        }
        composable("verify?email={email}", arguments = listOf(navArgument("email") { type = NavType.StringType })) { e ->
            val email = e.arguments?.getString("email").orEmpty()
            VerifyEmailScreen(
                vm = container(key = "verify:$email") { VerifyEmailViewModel(it.auth, email) },
                onBack = { nav.popBackStack() },
                onVerified = { toLogin("verified", email) },
            )
        }
        composable("forgot") {
            ForgotPasswordScreen(
                vm = container { ForgotPasswordViewModel(it.auth) },
                onBack = { nav.popBackStack() },
                onDone = { toLogin("reset", "") },
            )
        }
    }
}
