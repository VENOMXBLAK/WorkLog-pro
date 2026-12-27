package com.worklog.pro

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PinSecurityTest {
    @Test
    fun verifiesCorrectPinAndRejectsWrongPin() {
        val salt = PinSecurity.newSalt()
        val hash = PinSecurity.hash("4826", salt)

        assertTrue(PinSecurity.verify("4826", salt, hash))
        assertFalse(PinSecurity.verify("4827", salt, hash))
    }

    @Test
    fun eachSaltProducesDifferentHash() {
        val firstSalt = PinSecurity.newSalt()
        val secondSalt = PinSecurity.newSalt()

        assertNotEquals(firstSalt, secondSalt)
        assertNotEquals(PinSecurity.hash("4826", firstSalt), PinSecurity.hash("4826", secondSalt))
    }

    @Test
    fun rejectsEmptyInput() {
        assertFalse(PinSecurity.verify("", "00", "00"))
    }
}
