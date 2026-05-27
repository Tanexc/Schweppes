package ru.mephi.schweppes.tool.sneps

import ru.mephi.schweppes.tool.sneps.application.service.DefaultSnepsBackendService
import ru.mephi.schweppes.tool.sneps.application.service.SnepsBackendService

interface SnepsTool {
    val backend: SnepsBackendService
}

class DefaultSnepsTool(
    override val backend: SnepsBackendService = DefaultSnepsBackendService()
) : SnepsTool
