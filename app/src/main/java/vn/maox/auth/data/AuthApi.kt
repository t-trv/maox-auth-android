package vn.maox.auth.data

import retrofit2.Call
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

interface AuthApi {
    @POST("api/v1/auth/login") suspend fun login(@Body b: LoginBody): TokenOut
    @POST("api/v1/auth/signup") suspend fun signup(@Body b: SignupBody): SignupOut
    @POST("api/v1/auth/verify-email") suspend fun verifyEmail(@Body b: VerifyBody)
    @POST("api/v1/auth/resend-otp") suspend fun resendOtp(@Body b: EmailBody)
    @POST("api/v1/auth/forgot-password") suspend fun forgotPassword(@Body b: EmailBody)
    @POST("api/v1/auth/check-reset-code") suspend fun checkResetCode(@Body b: VerifyBody)
    @POST("api/v1/auth/reset-password") suspend fun resetPassword(@Body b: ResetBody)
    @POST("api/v1/auth/logout") suspend fun logout(@Body b: LogoutBody)
    @GET("api/v1/me") suspend fun me(): Me
    @POST("api/v1/me/password") suspend fun changePassword(@Body b: PasswordBody)
}

/** Gọi bằng client trần (không interceptor/authenticator) để không tự đệ quy khi refresh. */
interface RefreshApi {
    @POST("api/v1/auth/refresh") fun refresh(@Body b: RefreshBody): Call<TokenOut>
}
