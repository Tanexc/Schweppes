package ru.mephi.schweppes.feature.redactor.ui.textredactor

import androidx.compose.foundation.HorizontalScrollbar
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

@Composable
fun TextRedactor(
    modifier: Modifier,
    shape: Shape= TextRedactorDefaults.shape,
    colors: TextRedactorColors = TextRedactorDefaults.colors,
    textStyle: TextStyle= TextRedactorDefaults.textStyle,
    onTextEdited: (String) -> Unit
) {
    var text by remember { mutableStateOf("") }

    LaunchedEffect(text) {
        delay(5000)
        onTextEdited(text)
    }

    val verticalScrollState = rememberScrollState()
    val horizontalScrollState = rememberScrollState()
    val lineCount = remember(text) {
        text.count { it == '\n' } + 1
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(color = colors.backgroundColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(end = 12.dp, bottom = 12.dp)
                .horizontalScroll(horizontalScrollState)
                .verticalScroll(verticalScrollState)
        ) {
            LineNumbers(
                lineCount = lineCount,
                textStyle = textStyle.copy(fontWeight = FontWeight.Bold),
                modifier = Modifier
                    .padding(horizontal = 12.dp, vertical = 12.dp),
            )

            VerticalDivider(modifier = Modifier.fillMaxHeight())

            BasicTextField(
                value = text,
                onValueChange = { text = it },
                textStyle = textStyle.copy(color = colors.textColor),
                cursorBrush = colors.cursorBrush,
                modifier = Modifier
                    .widthIn(min = 720.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
            )
        }

        VerticalScrollbar(
            adapter = rememberScrollbarAdapter(verticalScrollState),
            modifier = Modifier.align(Alignment.CenterEnd),
        )

        HorizontalScrollbar(
            adapter = rememberScrollbarAdapter(horizontalScrollState),
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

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