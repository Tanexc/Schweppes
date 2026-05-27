package ru.mephi.schweppes.feature.redactor.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource
import ru.mephi.schweppes.domain.model.ProjectFile
import schweppes.feature.redactor.generated.resources.Res
import schweppes.feature.redactor.generated.resources.folder
import schweppes.feature.redactor.generated.resources.project_folder
import schweppes.feature.redactor.generated.resources.script
import schweppes.feature.redactor.generated.resources.folder_filled
import schweppes.feature.redactor.generated.resources.project_folder_filled
import schweppes.feature.redactor.generated.resources.script_filled
import schweppes.feature.redactor.generated.resources.add

@Composable
fun FileTree(
    projectDir: ProjectFile?,
    activeFile: ProjectFile?,
    onOpenFile: (ProjectFile) -> Unit,
    onNewFileInDirectory: (ProjectFile) -> Unit,
    modifier: Modifier = Modifier,
) {
    val expandedPaths = remember(projectDir?.path) {
        mutableStateListOf<String>().apply {
            projectDir?.path?.let(::add)
        }
    }
    val visibleFiles = remember(projectDir, expandedPaths.toList()) {
        projectDir?.flattenExpanded(expandedPaths.toSet()).orEmpty()
    }

    Column(
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize()
        ) {
            items(visibleFiles, key = { it.file.path }) { item ->
                FileTreeRow(
                    item = item,
                    isExpanded = item.file.path in expandedPaths,
                    isSelected = item.file.path == activeFile?.path,
                    onToggle = {
                        when {
                            item.file.path in expandedPaths -> expandedPaths.remove(item.file.path)
                            else -> expandedPaths.add(item.file.path)
                        }
                    },
                    onOpenFile = onOpenFile,
                    onNewFileInDirectory = onNewFileInDirectory
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalComposeUiApi::class)
@Composable
private fun FileTreeRow(
    item: VisibleProjectFile,
    isExpanded: Boolean,
    isSelected: Boolean,
    onToggle: () -> Unit,
    onOpenFile: (ProjectFile) -> Unit,
    onNewFileInDirectory: (ProjectFile) -> Unit
) {
    val file = item.file
    var isHovered by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .fillMaxWidth()
            .combinedClickable(
                onClick = {
                    if (file.isDirectory) onToggle()
                },
                onDoubleClick = {
                    if (!file.isDirectory) onOpenFile(file)
                },
            )
            .onPointerEvent(PointerEventType.Enter) {
                isHovered = true
            }
            .onPointerEvent(PointerEventType.Exit) {
                isHovered = false
            }
            .padding(start = (item.depth * 14).dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(
                when {
                    item.depth == 0 && !isExpanded -> Res.drawable.project_folder
                    item.depth == 0 -> Res.drawable.project_folder_filled
                    file.isDirectory && !isExpanded -> Res.drawable.folder
                    file.isDirectory -> Res.drawable.folder_filled
                    isSelected -> Res.drawable.script_filled
                    else -> Res.drawable.script
                }
            ),
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.size(6.dp))
        Text(
            modifier = Modifier.fillMaxWidth().weight(1f),
            text = file.name,
            maxLines = 1,
            overflow = TextOverflow.MiddleEllipsis,
            color = when {
                isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
                else -> MaterialTheme.colorScheme.onSurface
            },
        )
        if (isHovered && file.isDirectory) {
            Icon(
                modifier = Modifier
                    .clip(CircleShape)
                    .size(16.dp)
                    .graphicsLayer {
                        alpha = if (isHovered) 1f else 0f
                    }.then(
                        if (isHovered) Modifier.clickable { onNewFileInDirectory(file) }
                        else Modifier
                    ),
                painter = painterResource(Res.drawable.add),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

private data class VisibleProjectFile(
    val file: ProjectFile,
    val depth: Int,
)

private fun ProjectFile.flattenExpanded(
    expandedPaths: Set<String>,
    depth: Int = 0,
): List<VisibleProjectFile> =
    buildList {
        add(VisibleProjectFile(this@flattenExpanded, depth))
        if (isDirectory && path in expandedPaths) {
            children.forEach { child ->
                addAll(child.flattenExpanded(expandedPaths, depth + 1))
            }
        }
    }
