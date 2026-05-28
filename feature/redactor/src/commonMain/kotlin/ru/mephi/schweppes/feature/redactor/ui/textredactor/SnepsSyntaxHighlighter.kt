package ru.mephi.schweppes.feature.redactor.ui.textredactor

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

@Composable
internal fun rememberSnepsSyntaxTransformation(
    textColor: Color,
): VisualTransformation {
    val colors = MaterialTheme.colorScheme
    return remember(textColor, colors) {
        SnepsSyntaxTransformation(
            defaultStyle = SpanStyle(color = textColor),
            commandStyle = SpanStyle(color = colors.primary, fontWeight = FontWeight.SemiBold),
            variableStyle = SpanStyle(color = colors.tertiary, fontWeight = FontWeight.Medium),
            stringStyle = SpanStyle(color = colors.secondary),
            commentStyle = SpanStyle(color = colors.onSurfaceVariant.copy(alpha = 0.72f), fontStyle = FontStyle.Italic),
            parenStyle = SpanStyle(color = colors.outline, fontWeight = FontWeight.SemiBold),
            numberStyle = SpanStyle(color = colors.error),
        )
    }
}

private class SnepsSyntaxTransformation(
    private val defaultStyle: SpanStyle,
    private val commandStyle: SpanStyle,
    private val variableStyle: SpanStyle,
    private val stringStyle: SpanStyle,
    private val commentStyle: SpanStyle,
    private val parenStyle: SpanStyle,
    private val numberStyle: SpanStyle,
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText =
        TransformedText(highlight(text.text), OffsetMapping.Identity)

    private fun highlight(source: String): AnnotatedString {
        val builder = AnnotatedString.Builder(source)
        builder.addStyle(defaultStyle, 0, source.length)

        var index = 0
        while (index < source.length) {
            when (val char = source[index]) {
                ';' -> {
                    val end = source.indexOf('\n', startIndex = index)
                        .takeIf { it >= 0 }
                        ?: source.length
                    builder.addStyle(commentStyle, index, end)
                    index = end
                }
                '"' -> {
                    val end = stringEnd(source, index)
                    builder.addStyle(stringStyle, index, end)
                    index = end
                }
                '(', ')' -> {
                    builder.addStyle(parenStyle, index, index + 1)
                    if (char == '(') {
                        val commandRange = commandRangeAfterOpenParen(source, index + 1)
                        if (commandRange != null) {
                            builder.addStyle(commandStyle, commandRange.start, commandRange.end)
                        }
                    }
                    index++
                }
                else -> {
                    if (char.isTokenStart()) {
                        val end = tokenEnd(source, index)
                        val token = source.substring(index, end)
                        val style = when {
                            token.isSnepsVariable() -> variableStyle
                            token.isSnepsNumber() -> numberStyle
                            token.lowercase() in embeddedKeywords -> commandStyle
                            else -> null
                        }
                        if (style != null) builder.addStyle(style, index, end)
                        index = end
                    } else {
                        index++
                    }
                }
            }
        }

        return builder.toAnnotatedString()
    }

    private fun stringEnd(source: String, start: Int): Int {
        var index = start + 1
        while (index < source.length) {
            val char = source[index]
            if (char == '\\') {
                index += 2
                continue
            }
            index++
            if (char == '"') break
        }
        return index.coerceAtMost(source.length)
    }

    private fun commandRangeAfterOpenParen(source: String, start: Int): TextRange? {
        var index = start
        while (index < source.length && source[index].isWhitespace()) index++
        if (index >= source.length || !source[index].isTokenStart()) return null

        val end = tokenEnd(source, index)
        val token = source.substring(index, end).lowercase()
        return if (token in commands) TextRange(index, end) else null
    }

    private fun tokenEnd(source: String, start: Int): Int {
        var index = start
        while (index < source.length && source[index].isTokenPart()) index++
        return index
    }

    private fun Char.isTokenStart(): Boolean =
        !isWhitespace() && this != '(' && this != ')' && this != ';' && this != '"'

    private fun Char.isTokenPart(): Boolean =
        !isWhitespace() && this != '(' && this != ')' && this != ';' && this != '"'

    private fun String.isSnepsVariable(): Boolean =
        firstOrNull() in setOf('$', '*', '?', '#')

    private fun String.isSnepsNumber(): Boolean =
        isNotEmpty() && all { it.isDigit() }
}

private val commands = setOf(
    "define",
    "undefine",
    "define-frame",
    "undefine-frame",
    "list-frames",
    "describe-frame",
    "define-path",
    "undefine-path",
    "assert",
    "adopt",
    "add",
    "build",
    "deduce",
    "deducetrue",
    "deducefalse",
    "deducewh",
    "deducewhnot",
    "find",
    "findassert",
    "findconstant",
    "findbase",
    "findvariable",
    "findpattern",
    "describe",
    "full-describe",
    "dump",
    "surface",
    "show",
    "resetnet",
    "erase",
    "silent-erase",
    "intext",
    "demo",
    "lisp",
    "perform",
)

private val embeddedKeywords = setOf(
    "forall",
    "exists",
    "pevb",
    "min",
    "max",
    "thresh",
    "threshmax",
    "emin",
    "emax",
    "etot",
    "ant",
    "&ant",
    "cq",
    "dcq",
    "arg",
    "default",
    "if",
    "when",
    "vars",
    "suchthat",
    "do",
    "condition",
    "then",
    "else",
    "action",
    "act",
    "plan",
    "goal",
    "precondition",
    "effect",
)

private data class TextRange(
    val start: Int,
    val end: Int
)
