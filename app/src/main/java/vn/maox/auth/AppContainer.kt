package vn.maox.auth

import android.app.Application
import android.content.Context
import vn.maox.auth.data.AuthRepository
import vn.maox.auth.data.Network
import vn.maox.auth.data.SessionManager
import vn.maox.auth.data.TokenStore

class AppContainer(context: Context) {
    val session = SessionManager(TokenStore(context))
    val auth = AuthRepository(Network(session).api, session)
}

class MaoxApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
