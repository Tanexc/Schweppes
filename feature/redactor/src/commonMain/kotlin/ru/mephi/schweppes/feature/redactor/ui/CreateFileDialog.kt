package ru.mephi.schweppes.feature.redactor.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.stringResource
import schweppes.feature.redactor.generated.resources.Res
import schweppes.feature.redactor.generated.resources.create_file
import schweppes.feature.redactor.generated.resources.create_file_cancel
import schweppes.feature.redactor.generated.resources.create_file_confirm
import schweppes.feature.redactor.generated.resources.create_file_directory
import schweppes.feature.redactor.generated.resources.create_file_filename
import schweppes.feature.redactor.generated.resources.create_file_sneps

@Composable
fun CreateFileDialog(
    onCreateFile: (filename: String, isDirectory: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var filename by remember { mutableStateOf("") }
    var isDirectory by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = stringResource(Res.string.create_file))
        },
        text = {
            androidx.compose.foundation.layout.Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TextField(
                    colors = TextFieldDefaults.colors(focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent),
                    textStyle = LocalTextStyle.current.copy(fontSize = 14.sp),
                    shape = RoundedCornerShape(22.dp),
                    value = filename,
                    onValueChange = { filename = it },
                    singleLine = true,
                    label = {
                        Text(
                            text = stringResource(Res.string.create_file_filename),
                            fontSize = 14.sp
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CreateFileTypeButton(
                        text = stringResource(Res.string.create_file_sneps),
                        isSelected = !isDirectory,
                        modifier = Modifier.weight(1f),
                        onClick = { isDirectory = false },
                    )
                    CreateFileTypeButton(
                        text = stringResource(Res.string.create_file_directory),
                        isSelected = isDirectory,
                        modifier = Modifier.weight(1f),
                        onClick = { isDirectory = true },
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = filename.isNotBlank(),
                onClick = {
                    onCreateFile(filename, isDirectory)
                    onDismiss()
                },
            ) {
                Text(stringResource(Res.string.create_file_confirm))
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
            ) {
                Text(stringResource(Res.string.create_file_cancel))
            }
        },
    )
}

@Composable
private fun CreateFileTypeButton(
    text: String,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val containerColor = when {
        isSelected -> MaterialTheme.colorScheme.primary
        else -> Color.Transparent
    }

    Text(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(containerColor)
            .clickable(onClick = onClick)
            .padding(8.dp),
        text = text, fontSize = 12.sp,
        textAlign = TextAlign.Center,
        color = contentColorFor(containerColor)
    )
}
