package com.urii.app.domain.validation

/**
 * Exact validation rules mirrored from `my-server-mongodb/controllers/authController.js`.
 */
object AuthValidators {
    const val PASSWORD_MIN_LENGTH = 8
    const val PASSWORD_MAX_BYTES = 72
    const val OTP_LENGTH = 6
    const val OTP_RESEND_SECONDS = 60

    private val EMAIL_REGEX = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
    private val OTP_REGEX = Regex("^\\d{6}$")
    private val UPPER_REGEX = Regex("[A-Z]")
    private val LOWER_REGEX = Regex("[a-z]")
    private val DIGIT_REGEX = Regex("[0-9]")

    fun validateName(name: String): String? =
        if (name.trim().isEmpty()) "Vui lòng nhập họ và tên." else null

    fun validateEmail(email: String): String? {
        val normalized = email.trim().lowercase()
        return if (!EMAIL_REGEX.matches(normalized)) "Vui lòng nhập địa chỉ email hợp lệ." else null
    }

    fun validateLoginPassword(password: String): String? {
        if (password.isEmpty()) return "Vui lòng nhập mật khẩu."
        if (password.toByteArray(Charsets.UTF_8).size > PASSWORD_MAX_BYTES) {
            return "Mật khẩu không được vượt quá $PASSWORD_MAX_BYTES byte."
        }
        return null
    }

    fun validateRegisterPassword(password: String): String? {
        if (password.length < PASSWORD_MIN_LENGTH) {
            return "Mật khẩu phải có tối thiểu $PASSWORD_MIN_LENGTH ký tự."
        }
        if (password.toByteArray(Charsets.UTF_8).size > PASSWORD_MAX_BYTES) {
            return "Mật khẩu không được vượt quá $PASSWORD_MAX_BYTES byte."
        }
        return null
    }

    fun validateResetPassword(password: String, confirmPassword: String): String? {
        if (
            password.length < PASSWORD_MIN_LENGTH ||
            password.toByteArray(Charsets.UTF_8).size > PASSWORD_MAX_BYTES ||
            !UPPER_REGEX.containsMatchIn(password) ||
            !LOWER_REGEX.containsMatchIn(password) ||
            !DIGIT_REGEX.containsMatchIn(password)
        ) {
            return "Mật khẩu mới phải có ít nhất 8 ký tự, gồm chữ hoa, chữ thường và chữ số."
        }
        if (password != confirmPassword) {
            return "Mật khẩu xác nhận không khớp."
        }
        return null
    }

    fun validateOtp(otp: String): String? =
        if (!OTP_REGEX.matches(otp.trim())) "Vui lòng nhập đủ mã OTP 6 chữ số." else null
}
