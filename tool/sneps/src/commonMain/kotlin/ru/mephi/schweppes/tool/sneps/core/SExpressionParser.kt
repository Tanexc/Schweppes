package ru.mephi.schweppes.tool.sneps.core

internal sealed interface SExpression {
    val line: Int

    data class Symbol(val value: String, override val line: Int) : SExpression
    data class Text(val value: String, override val line: Int) : SExpression
    data class ListValue(val values: List<SExpression>, override val line: Int) : SExpression
}

internal class SExpressionParser(private val source: String) {
    private var index = 0
    private var line = 1

    fun parseAll(): List<SExpression> {
        val result = mutableListOf<SExpression>()
        skipWhitespaceAndComments()
        while (!eof()) {
            result += parseOne()
            skipWhitespaceAndComments()
        }
        return result
    }

    private fun parseOne(): SExpression {
        skipWhitespaceAndComments()
        return when (peek()) {
            '(' -> parseList()
            '"' -> parseText()
            else -> parseSymbol()
        }
    }

    private fun parseList(): SExpression.ListValue {
        val startLine = line
        expect('(')
        val values = mutableListOf<SExpression>()

        skipWhitespaceAndComments()
        while (!eof() && peek() != ')') {
            values += parseOne()
            skipWhitespaceAndComments()
        }
        expect(')')

        return SExpression.ListValue(values, startLine)
    }

    private fun parseText(): SExpression.Text {
        val startLine = line
        expect('"')
        val builder = StringBuilder()

        while (!eof() && peek() != '"') {
            val char = source[index++]
            if (char == '\n') line++
            if (char == '\\' && !eof()) {
                builder.append(source[index++])
            } else {
                builder.append(char)
            }
        }
        expect('"')

        return SExpression.Text(builder.toString(), startLine)
    }

    private fun parseSymbol(): SExpression.Symbol {
        val startLine = line
        val builder = StringBuilder()

        while (!eof()) {
            val char = peek()
            if (char.isWhitespace() || char == '(' || char == ')' || char == ';') break
            builder.append(source[index++])
        }

        if (builder.isEmpty()) error("Unexpected character '${peek()}'")
        return SExpression.Symbol(builder.toString(), startLine)
    }

    private fun skipWhitespaceAndComments() {
        var again: Boolean
        do {
            again = false
            while (!eof() && peek().isWhitespace()) {
                if (peek() == '\n') line++
                index++
            }
            if (!eof() && peek() == ';') {
                while (!eof() && peek() != '\n') index++
                again = true
            }
        } while (again)
    }

    private fun expect(char: Char) {
        if (eof() || source[index] != char) error("Expected '$char' at line $line")
        index++
    }

    private fun peek(): Char = source[index]
    private fun eof(): Boolean = index >= source.length
}

internal fun SExpression.symbol(): String? = (this as? SExpression.Symbol)?.value

internal fun SExpression.isTrueSymbol(): Boolean =
    symbol()?.lowercase() in setOf("t", "true", "yes")

internal fun SExpression.render(): String =
    when (this) {
        is SExpression.Symbol -> value
        is SExpression.Text -> "\"$value\""
        is SExpression.ListValue -> values.joinToString(prefix = "(", postfix = ")") { it.render() }
    }
