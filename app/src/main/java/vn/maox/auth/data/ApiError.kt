package vn.maox.auth.data

import com.google.gson.JsonParser
import retrofit2.HttpException
import java.io.IOException

/** Lỗi đã chuẩn hoá: `message` là tiếng Việt, hiển thị thẳng cho người dùng. */
class ApiException(val code: String, message: String) : Exception(message)

const val NETWORK = "NETWORK"

suspend fun <T> apiCall(block: suspend () -> T): T = try {
    block()
} catch (e: HttpException) {
    throw parse(e)
} catch (_: IOException) {
    throw ApiException(NETWORK, "Không kết nối được máy chủ. Kiểm tra mạng rồi thử lại.")
}

// Server luôn trả {"detail": {"code", "message"}} với message tiếng Việt.
private fun parse(e: HttpException): ApiException {
    val detail = runCatching {
        JsonParser.parseString(e.response()?.errorBody()?.string()).asJsonObject.getAsJsonObject("detail")
    }.getOrNull()
    val code = detail?.get("code")?.asString ?: "HTTP_${e.code()}"
    val msg = detail?.get("message")?.asString
    return when {
        code == "VALIDATION_ERROR" -> ApiException(code, "Dữ liệu chưa hợp lệ, vui lòng kiểm tra lại.")
        msg != null -> ApiException(code, msg)
        else -> ApiException(code, "Có lỗi xảy ra (${e.code()}). Thử lại sau.")
    }
}
