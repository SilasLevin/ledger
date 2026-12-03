package com.workbuddy.ledger.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class MoneyTest {
    @Test fun parsesExactDecimalToCents() {
        assertEquals(1234, Money.parse("12.34"))
        assertEquals(1230, Money.parse("12.3"))
        assertEquals(-500, Money.parse("-5", allowNegative = true))
    }

    @Test fun rejectsExcessPrecisionAndInvalidAmounts() {
        assertThrows(IllegalArgumentException::class.java) { Money.parse("0.001") }
        assertThrows(IllegalArgumentException::class.java) { Money.parse("-1") }
        assertThrows(IllegalArgumentException::class.java) { Money.parsePositive("0") }
        assertThrows(IllegalArgumentException::class.java) { Money.parse("not-a-number") }
    }

    @Test fun detectsOverflow() {
        assertThrows(ArithmeticException::class.java) { Money.parse("999999999999999999") }
    }

    @Test fun formatsWithoutUsingFloatingPoint() {
        assertEquals("1,234.50", Money.format(123450))
        assertEquals("¥0.05", Money.format(5, withSymbol = true))
        assertEquals("12.34", Money.toInput(1234))
        assertEquals("12", Money.toInput(1200))
    }
}
