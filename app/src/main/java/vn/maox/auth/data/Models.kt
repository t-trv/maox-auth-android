package vn.maox.auth.data

import com.google.gson.annotations.SerializedName

data class LoginBody(val login: String, val password: String)
data class SignupBody(
    val email: String,
    val password: String,
    @SerializedName("password_confirm") val passwordConfirm: String,
    val name: String,
)
data class EmailBody(val email: String)
data class VerifyBody(val email: String, val code: String)
data class ResetBody(val email: String, val code: String, @SerializedName("new_password") val newPassword: String)
data class RefreshBody(@SerializedName("refresh_token") val refreshToken: String)
data class LogoutBody(@SerializedName("refresh_token") val refreshToken: String?)
data class PasswordBody(
    @SerializedName("old_password") val oldPassword: String,
    @SerializedName("new_password") val newPassword: String,
)

data class TokenOut(
    @SerializedName("access_token") val accessToken: String,
    @SerializedName("refresh_token") val refreshToken: String,
    @SerializedName("expires_in") val expiresIn: Long,
    @SerializedName("must_change_password") val mustChangePassword: Boolean,
)

data class SignupOut(
    @SerializedName("user_id") val userId: String,
    @SerializedName("verification_required") val verificationRequired: Boolean,
)

data class Me(
    val id: String,
    val email: String,
    val name: String,
    @SerializedName("must_change_password") val mustChangePassword: Boolean,
    @SerializedName("avatar_url") val avatarUrl: String?,
)
