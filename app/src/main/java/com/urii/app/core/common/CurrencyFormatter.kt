package com.urii.app.core.common

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

object CurrencyFormatter {
    private val symbols = DecimalFormatSymbols(Locale.forLanguageTag("vi-VN")).apply {
        groupingSeparator = '.'
        decimalSeparator = ','
    }

    private val formatter = DecimalFormat("#,##0", symbols)

    fun formatVnd(amount: Long): String = "${formatter.format(amount)}₫"

    fun formatVnd(amount: Double): String = formatVnd(amount.toLong())

    fun formatVnd(amount: Int): String = formatVnd(amount.toLong())
}
