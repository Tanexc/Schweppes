package ru.mephi.schweppes.tool.sneps.application.mapper

import ru.mephi.schweppes.tool.sneps.domain.model.ScriptExecutionResult
import ru.mephi.schweppes.tool.sneps.domain.model.ConceptName
import ru.mephi.schweppes.tool.sneps.domain.model.FrameSlot
import ru.mephi.schweppes.tool.sneps.dto.*

object SnepsDtoMapper {
    fun toResponse(result: ScriptExecutionResult): ScriptRunResponse = ScriptRunResponse(
        outputs = result.outputs,
        errors = result.errors.map { ScriptErrorResponse(it.lineNumber, it.input, it.message) },
        snapshot = result.snapshot
    )

    fun toFrameSlot(dto: FrameSlotDto): FrameSlot = FrameSlot(dto.name, ConceptName(dto.concept), dto.required, dto.many)
}
