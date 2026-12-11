package vn.maox.auth.data

import okhttp3.Authenticator
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import vn.maox.auth.BuildConfig

class Network(private val session: SessionManager) {
    private fun retrofit(client: OkHttpClient) = Retrofit.Builder()
        .baseUrl(BuildConfig.API_BASE_URL)
        .client(client)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    private fun logging() = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BASIC
        redactHeader("Authorization")
    }

    private val bare = OkHttpClient.Builder().addInterceptor(logging()).build()
    private val refreshApi = retrofit(bare).create(RefreshApi::class.java)
    private val lock = Any()

    private val authenticator = object : Authenticator {
        override fun authenticate(route: Route?, response: Response): Request? {
            // Đăng nhập/đăng ký... tự trả 401 của riêng nó, không refresh.
            if (response.request.url.encodedPath.contains("/auth/")) return null
            if (generateSequence(response.priorResponse) { it.priorResponse }.count() >= 1) return null // đã thử lại một lần
            synchronized(lock) {
                val sent = response.request.header("Authorization")?.removePrefix("Bearer ")
                val current = session.accessToken
                // Luồng khác vừa refresh xong: dùng token mới, khỏi refresh lần nữa.
                if (current != null && current != sent) return retry(response, current)
                val rt = session.refreshToken ?: return null
                val r = refreshApi.refresh(RefreshBody(rt)).execute() // lỗi mạng: IOException, phiên giữ nguyên
                val body = r.body()
                if (r.isSuccessful && body != null) {
                    session.save(body)
                    return retry(response, body.accessToken)
                }
                if (r.code() in 400..499) session.clear() // refresh token bị từ chối/thu hồi: về đăng nhập
                return null
            }
        }

        private fun retry(response: Response, token: String): Request =
            response.request.newBuilder().header("Authorization", "Bearer $token").build()
    }

    private val client = OkHttpClient.Builder()
        .addInterceptor { chain ->
            val token = session.accessToken
            chain.proceed(
                if (token == null) chain.request()
                else chain.request().newBuilder().header("Authorization", "Bearer $token").build(),
            )
        }
        .authenticator(authenticator)
        .addInterceptor(logging())
        .build()

    val api: AuthApi = retrofit(client).create(AuthApi::class.java)
}
