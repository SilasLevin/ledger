package com.workbuddy.ledger.core.common

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

object Money {
    private val formatter = DecimalFormat("#,##0.00", DecimalFormatSymbols(Locale.CHINA))

    fun parse(value: String, allowNegative: Boolean = false): Long {
        val decimal = value.trim().toBigDecimalOrNull()
            ?: throw IllegalArgumentException("请输入有效金额")
        require(decimal.scale() <= 2) { "金额最多保留两位小数" }
        require(allowNegative || decimal >= BigDecimal.ZERO) { "金额不能为负数" }
        return decimal.movePointRight(2).longValueExact()
    }

    fun parsePositive(value: String): Long = parse(value).also {
        require(it > 0) { "金额必须大于零" }
    }

    fun format(cents: Long, withSymbol: Boolean = false): String {
        val formatted = formatter.format(BigDecimal.valueOf(cents, 2))
        return if (withSymbol) "¥$formatted" else formatted
    }

    fun toInput(cents: Long): String = BigDecimal.valueOf(cents, 2)
        .setScale(2, RoundingMode.UNNECESSARY)
        .stripTrailingZeros()
        .toPlainString()
}
