package ru.mephi.schweppes.feature.redactor.ui.textredactor

import androidx.compose.foundation.HorizontalScrollbar
import androidx.compose.foundation.LocalScrollbarStyle
import androidx.compose.foundation.ScrollbarStyle
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun TextRedactor(
    modifier: Modifier,
    text: String,
    shape: Shape = TextRedactorDefaults.shape,
    colors: TextRedactorColors = TextRedactorDefaults.colors,
    textStyle: TextStyle = TextRedactorDefaults.textStyle,
    onTextEdited: (String) -> Unit,
) {
    val verticalScrollState = rememberScrollState()
    val horizontalScrollState = rememberScrollState()
    val lineCount = remember(text) {
        text.count { it == '\n' } + 1
    }
    var width by remember { mutableStateOf(0) }
    var lineNumberWidth by remember { mutableStateOf(0) }

    Box(
        modifier = modifier
            .clip(shape)
            .background(color = colors.backgroundColor)
            .onSizeChanged {
                width = it.width
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(end = 12.dp, bottom = 12.dp)
                .verticalScroll(verticalScrollState)
        ) {
            LineNumbers(
                lineCount = lineCount,
                textStyle = textStyle.copy(fontWeight = FontWeight.Bold),
                modifier = Modifier
                    .padding(horizontal = 12.dp, vertical = 12.dp)
                    .onSizeChanged {
                        lineNumberWidth = it.width
                    },
            )
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(horizontalScrollState)
            ) {
                VerticalDivider(modifier = Modifier.fillMaxHeight())

                BasicTextField(
                    value = text,
                    onValueChange = onTextEdited,
                    textStyle = textStyle.copy(color = colors.textColor),
                    cursorBrush = colors.cursorBrush,
                    visualTransformation = rememberSnepsSyntaxTransformation(colors.textColor),
                    modifier = Modifier
                        .widthIn(min = (width - lineNumberWidth).pxToDp - 40.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                )
            }
        }

        VerticalScrollbar(
            style = LocalScrollbarStyle.current.copy(
                unhoverColor = contentColorFor(colors.backgroundColor).copy(0.5f),
                hoverColor = contentColorFor(colors.backgroundColor)
            ),
            adapter = rememberScrollbarAdapter(verticalScrollState),
            modifier = Modifier.align(Alignment.CenterEnd),
        )

        HorizontalScrollbar(
            style = LocalScrollbarStyle.current.copy(
                unhoverColor = contentColorFor(colors.backgroundColor).copy(0.5f),
                hoverColor = contentColorFor(colors.backgroundColor)
            ),
            adapter = rememberScrollbarAdapter(horizontalScrollState),
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

private val Int.pxToDp: Dp
    @Composable
    get() = with(LocalDensity.current) { this@pxToDp.coerceAtLeast(0).toDp() }

@Composable
private fun LineNumbers(
    lineCount: Int,
    textStyle: TextStyle,
    modifier: Modifier = Modifier,
) {
    Text(
        text = (1..lineCount).joinToString(separator = "\n"),
        style = textStyle,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}
