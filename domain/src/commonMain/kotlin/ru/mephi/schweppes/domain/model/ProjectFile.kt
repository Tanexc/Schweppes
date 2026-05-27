package ru.mephi.schweppes.domain.model

import androidx.compose.runtime.Stable

@Stable
data class ProjectFile(
    val name: String,
    val path: String,
    val isDirectory: Boolean,
    val children: List<ProjectFile> = emptyList(),
)
