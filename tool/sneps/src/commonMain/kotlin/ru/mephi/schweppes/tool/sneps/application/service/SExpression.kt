package ru.mephi.schweppes.tool.sneps.application.service

internal sealed interface SExpression {
    data class Symbol(val value: String) : SExpression
    data class Text(val value: String) : SExpression
    data class ListValue(val values: List<SExpression>) : SExpression
}

internal class SExpressionParser(private val source: String) {
    private var index = 0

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
        expect('(')
        val values = mutableListOf<SExpression>()
        skipWhitespaceAndComments()
        while (!eof() && peek() != ')') {
            values += parseOne()
            skipWhitespaceAndComments()
        }
        expect(')')
        return SExpression.ListValue(values)
    }

    private fun parseText(): SExpression.Text {
        expect('"')
        val builder = StringBuilder()
        while (!eof() && peek() != '"') {
            val char = source[index++]
            if (char == '\\' && !eof()) builder.append(source[index++]) else builder.append(char)
        }
        expect('"')
        return SExpression.Text(builder.toString())
    }

    private fun parseSymbol(): SExpression.Symbol {
        val builder = StringBuilder()
        while (!eof()) {
            val char = peek()
            if (char.isWhitespace() || char == '(' || char == ')' || char == ';') break
            builder.append(source[index++])
        }
        return SExpression.Symbol(builder.toString())
    }

    private fun skipWhitespaceAndComments() {
        var again: Boolean
        do {
            again = false
            while (!eof() && peek().isWhitespace()) index++
            if (!eof() && peek() == ';') {
                while (!eof() && peek() != '\n') index++
                again = true
            }
        } while (again)
    }

    private fun expect(char: Char) {
        if (eof() || source[index] != char) error("Expected '$char' at $index")
        index++
    }

    private fun peek(): Char = source[index]
    private fun eof(): Boolean = index >= source.length
}
