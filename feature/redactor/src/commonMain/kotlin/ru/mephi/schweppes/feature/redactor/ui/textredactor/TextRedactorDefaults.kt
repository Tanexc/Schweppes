package ru.mephi.schweppes.feature.redactor.ui.textredactor

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object TextRedactorDefaults {
    val shape = RoundedCornerShape(16.dp)

    val colors: TextRedactorColors @Composable get() = TextRedactorColors(
        backgroundColor = MaterialTheme.colorScheme.surface,
        textColor = MaterialTheme.colorScheme.onSurface,
        cursorBrush = SolidColor(MaterialTheme.colorScheme.onSurface)
    )

    val textStyle: TextStyle = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    )
}

data class TextRedactorColors(
    val backgroundColor: Color,
    val textColor: Color,
    val cursorBrush: Brush
)