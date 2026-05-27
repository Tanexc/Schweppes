package ru.mephi.schweppes.feature.redactor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import ru.mephi.schweppes.feature.redactor.ui.FileTree
import ru.mephi.schweppes.feature.redactor.ui.Slider
import ru.mephi.schweppes.feature.redactor.ui.textredactor.TextRedactor

@Composable
fun RedactorScreen(component: RedactorComponent) {
    Column(
        Modifier.fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        var containerWidth by remember { mutableStateOf(0) }
        var ratio by remember { mutableStateOf(0.2f) }

        Row(
            Modifier
                .padding(4.dp)
                .fillMaxSize()
                .onSizeChanged { containerWidth = it.width }
        ) {
            FileTree(
                modifier = Modifier
                    .weight(ratio)
            )
            Slider(
                containerWidth = containerWidth,
                onDrag = { dragAmount ->
                    ratio = (ratio + dragAmount / containerWidth).coerceIn(0.0001f, 0.9999f)
                }
            )
            TextRedactor(
                modifier = Modifier
                    .weight(1f - ratio),
                onTextEdited = {}
            )
        }
    }
}
