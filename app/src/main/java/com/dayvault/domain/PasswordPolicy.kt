package com.dayvault.domain

object PasswordPolicy {
    const val MaxLength: Int = 13

    fun filterForInput(value: String): String =
        value.asSequence()
            .filter(::isAllowedCharacter)
            .take(MaxLength)
            .joinToString(separator = "")

    fun requireValid(password: CharArray) {
        require(password.isNotEmpty()) { "密码不能为空" }
        require(password.size <= MaxLength) { "密码不能超过13位" }
        require(password.all(::isAllowedCharacter)) { "密码只能使用英文、数字和英文符号" }
    }

    private fun isAllowedCharacter(char: Char): Boolean = char in '!'..'~'
}
