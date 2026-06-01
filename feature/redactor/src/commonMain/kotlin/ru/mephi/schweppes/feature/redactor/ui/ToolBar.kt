package ru.mephi.schweppes.feature.redactor.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.painterResource
import ru.mephi.schweppes.domain.model.ProjectFile
import ru.mephi.schweppes.tool.sneps.graphviz.GraphvizExportMode
import schweppes.feature.redactor.generated.resources.Res
import schweppes.feature.redactor.generated.resources.launch
import schweppes.feature.redactor.generated.resources.open_folder
import schweppes.feature.redactor.generated.resources.close
import schweppes.feature.redactor.generated.resources.graph

@Composable
fun ToolBar(
    onOpenProjectDir: () -> Unit,
    onRunScript: () -> Unit,
    onGeneratePreview: () -> Unit,
    onSelectGraphExportMode: (GraphvizExportMode) -> Unit,
    onSelectFile: (ProjectFile) -> Unit,
    onCloseFile: (ProjectFile) -> Unit,
    openedFiles: List<ProjectFile>,
    activeFile: ProjectFile?,
    selectedGraphExportMode: GraphvizExportMode,
    modifier: Modifier = Modifier,
) {
    var isGraphModeMenuOpen by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            colors = IconButtonDefaults.iconButtonColors(containerColor = MaterialTheme.colorScheme.primary),
            modifier = Modifier.size(32.dp),
            shape = RoundedCornerShape(8.dp),
            onClick = onOpenProjectDir,
        ) {
            Icon(
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(16.dp),
                painter = painterResource(Res.drawable.open_folder),
                contentDescription = "Open project directory",
            )
        }

        VerticalDivider(
            color = MaterialTheme.colorScheme.outline,
            modifier = Modifier.padding(horizontal = 4.dp).height(28.dp),
        )

        LazyRow(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items(openedFiles, key = ProjectFile::path) { file ->
                FileChip(
                    file = file,
                    isSelected = file.path == activeFile?.path,
                    onSelectFile = onSelectFile,
                    onCloseFile = onCloseFile,
                )
            }
        }

        VerticalDivider(
            thickness = 2.dp,
            color = MaterialTheme.colorScheme.outline,
            modifier = Modifier.padding(horizontal = 4.dp).height(28.dp),
        )

        Surface(
            modifier = Modifier
                .height(32.dp)
                .widthIn(min = 140.dp, max = 260.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable { isGraphModeMenuOpen = true },
            color = MaterialTheme.colorScheme.secondary.copy(0.9f),
            contentColor = MaterialTheme.colorScheme.onSecondary,
            shape = RoundedCornerShape(8.dp),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = selectedGraphExportMode.displayName,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 12.sp,
                )
            }
            DropdownMenu(
                expanded = isGraphModeMenuOpen,
                onDismissRequest = { isGraphModeMenuOpen = false },
            ) {
                GraphvizExportMode.values().forEach { mode ->
                    DropdownMenuItem(
                        text = { Text(mode.displayName, fontSize = 12.sp) },
                        onClick = {
                            isGraphModeMenuOpen = false
                            onSelectGraphExportMode(mode)
                        },
                    )
                }
            }
        }

        Spacer(Modifier.size(4.dp))

        IconButton(
            colors = IconButtonDefaults.iconButtonColors(containerColor = MaterialTheme.colorScheme.primary),
            modifier = Modifier.size(32.dp),
            shape = RoundedCornerShape(8.dp),
            onClick = onGeneratePreview,
        ) {
            Icon(
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(16.dp),
                painter = painterResource(Res.drawable.graph),
                contentDescription = "Generate graph preview",
            )
        }

        Spacer(Modifier.size(4.dp))

        IconButton(
            colors = IconButtonDefaults.iconButtonColors(containerColor = MaterialTheme.colorScheme.primary),
            modifier = Modifier.size(32.dp),
            shape = RoundedCornerShape(8.dp),
            onClick = onRunScript,
        ) {
            Icon(
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(16.dp),
                painter = painterResource(Res.drawable.launch),
                contentDescription = "Launch",
            )
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun FileChip(
    file: ProjectFile,
    isSelected: Boolean,
    onSelectFile: (ProjectFile) -> Unit,
    onCloseFile: (ProjectFile) -> Unit,
) {
    var isHovered by remember { mutableStateOf(false) }

    val containerColor = when {
        isSelected -> MaterialTheme.colorScheme.primary.copy(0.8f)
        else -> MaterialTheme.colorScheme.secondary.copy(0.8f)
    }
    val contentColor = when {
        isSelected -> MaterialTheme.colorScheme.onPrimary
        else -> MaterialTheme.colorScheme.onSecondary
    }

    Surface(
        modifier = Modifier
            .heightIn(max = 32.dp)
            .widthIn(max = 200.dp)
            .padding(horizontal = 2.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable {
                onSelectFile(file)
            },
        shape = RoundedCornerShape(8.dp),
        color = containerColor,
        contentColor = contentColor,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .padding(4.dp)
                .onPointerEvent(PointerEventType.Enter) {
                    isHovered = true
                }
                .onPointerEvent(PointerEventType.Exit) {
                    isHovered = false
                },
        ) {
            Spacer(Modifier.size(16.dp))
            Text(
                text = file.name,
                maxLines = 1,
                overflow = TextOverflow.MiddleEllipsis,
                modifier = Modifier.weight(1f, fill = false),
                fontSize = 12.sp
            )
            Spacer(Modifier.size(4.dp))
            Icon(
                modifier = Modifier
                    .clip(CircleShape)
                    .size(16.dp)
                    .graphicsLayer {
                        alpha = if (isHovered) 1f else 0f
                    }.then(
                        if (isHovered) Modifier.clickable { onCloseFile(file) }
                        else Modifier
                    ),
                painter = painterResource(Res.drawable.close),
                contentDescription = null,
                tint = contentColor,
            )
        }
    }
}
