package ru.mephi.schweppes.core.data

import com.russhwolf.settings.Settings
import com.russhwolf.settings.string
import ru.mephi.schweppes.core.database.jsonData
import ru.mephi.schweppes.domain.repository.CurrentProjectRepository

class CurrentProjectRepositoryImpl(
    settings: Settings
): CurrentProjectRepository {
    override var currentProjectDir: String by settings.string("current_project_dir", "")
    override var currentFilePath: String by settings.string("current_file_path", "")
    override var openedFilesPaths: List<String> by settings.jsonData("opened_files", emptyList())
}