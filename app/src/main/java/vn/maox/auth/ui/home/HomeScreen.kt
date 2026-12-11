package vn.maox.auth.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import vn.maox.auth.data.ApiException
import vn.maox.auth.data.AuthRepository
import vn.maox.auth.data.Me
import vn.maox.auth.ui.ErrorText
import vn.maox.auth.ui.Hint
import vn.maox.auth.ui.SecondaryButton
import vn.maox.auth.ui.Title

/** Tạm thời: chỉ để kiểm chứng phiên đăng nhập. Màn Tổng quan thật làm ở M2. */
class HomeViewModel(private val auth: AuthRepository) : ViewModel() {
    var me by mutableStateOf<Me?>(null)
    var error by mutableStateOf<String?>(null)

    init {
        viewModelScope.launch { try { me = auth.me() } catch (e: ApiException) { error = e.message } }
    }

    fun logout() { viewModelScope.launch { auth.logout() } }
}

@Composable
fun HomeScreen(vm: HomeViewModel) {
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Title("Xin chào, ${vm.me?.name ?: "…"}")
        vm.me?.let { Hint(it.email) }
        ErrorText(vm.error)
        Text("Màn Tổng quan sẽ làm ở M2.", style = MaterialTheme.typography.bodyMedium)
        SecondaryButton("Đăng xuất", vm::logout)
    }
}
