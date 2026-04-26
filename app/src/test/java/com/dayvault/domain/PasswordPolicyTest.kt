package com.dayvault.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test

class PasswordPolicyTest {
    @Test
    fun acceptsVisibleEnglishKeyboardCharactersUpToThirteen() {
        PasswordPolicy.requireValid("Abc123!@#_-+=".toCharArray())
    }

    @Test
    fun rejectsPasswordsLongerThanThirteenCharacters() {
        val error = validationErrorFor("abcdefghijklmn")

        assertEquals("密码不能超过13位", error.message)
    }

    @Test
    fun rejectsNonEnglishKeyboardCharacters() {
        val error = validationErrorFor("abc中文!")

        assertEquals("密码只能使用英文、数字和英文符号", error.message)
    }

    @Test
    fun rejectsWhitespaceCharacters() {
        val error = validationErrorFor("abc def")

        assertEquals("密码只能使用英文、数字和英文符号", error.message)
    }

    @Test
    fun filterForInputRemovesInvalidCharactersAndCapsLength() {
        val filtered = PasswordPolicy.filterForInput("abc中文DEF123!@#456")

        assertEquals("abcDEF123!@#4", filtered)
    }

    private fun validationErrorFor(password: String): IllegalArgumentException {
        return try {
            PasswordPolicy.requireValid(password.toCharArray())
            fail("Expected password validation to fail")
            throw AssertionError("unreachable")
        } catch (error: IllegalArgumentException) {
            error
        }
    }
}
