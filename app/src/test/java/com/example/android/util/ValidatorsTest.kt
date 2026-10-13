package com.example.android.util

import com.example.android.util.Validators.PasswordError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ValidatorsTest {

    @Test
    fun strongPassword_passesAllRules() {
        assertNull(Validators.validatePassword("Saving#Cents1"))
    }

    @Test
    fun shortPassword_isRejectedFirst() {
        assertEquals(PasswordError.TOO_SHORT, Validators.validatePassword("Ab1!"))
    }

    @Test
    fun eachMissingCharacterType_isReported() {
        assertEquals(PasswordError.NO_UPPERCASE, Validators.validatePassword("saving#cents1"))
        assertEquals(PasswordError.NO_LOWERCASE, Validators.validatePassword("SAVING#CENTS1"))
        assertEquals(PasswordError.NO_DIGIT, Validators.validatePassword("Saving#Cents"))
        assertEquals(PasswordError.NO_SYMBOL, Validators.validatePassword("SavingCents1"))
    }
}
