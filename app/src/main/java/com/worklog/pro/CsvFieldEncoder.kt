package com.worklog.pro

/**
 * Encodes untrusted values as safe CSV cells for spreadsheet applications.
 * Prefixes an apostrophe when the first non-whitespace character could start a formula.
 */
object CsvFieldEncoder {
    private val formulaPrefixes = setOf('=', '+', '-', '@', '\t', '\r', '\n')

    fun encode(value: String): String {
        val firstMeaningful = value.firstOrNull { !it.isWhitespace() }
        val safeValue = if (firstMeaningful != null && firstMeaningful in formulaPrefixes) "'" + value else value
        return "\"" + safeValue.replace("\"", "\"\"") + "\""
    }
}