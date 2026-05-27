package ru.mephi.schweppes.tool.sneps.infrastructure.adapter

import ru.mephi.schweppes.tool.sneps.application.service.DefaultSnepsBackendService
import ru.mephi.schweppes.tool.sneps.application.service.SnepsBackendService

class InMemorySnepsBackendAdapter : SnepsBackendService by DefaultSnepsBackendService()
