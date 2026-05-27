package ru.mephi.schweppes.tool.sneps.domain.service

import ru.mephi.schweppes.tool.sneps.domain.model.*

class SnipAgendaEngine(
    private val factProvider: () -> Set<Atom>,
    private val ruleProvider: () -> List<Rule>,
    private val maxDepth: Int = 16
) {
    private var nextProcess = 1
    private var nextChannel = 1
    private var nextReport = 1
    private val agenda = mutableListOf<SnipAgendaItem>()
    private val processes = linkedMapOf<SnipProcessId, SnipProcess>()
    private val channels = linkedMapOf<SnipChannelId, SnipChannel>()
    private val reports = mutableListOf<SnipReport>()
    private val trace = mutableListOf<SnipTraceEvent>()

    fun ask(goal: Atom, limit: Int? = null): SnipRunResult {
        reset()
        enqueue(SnipRequest("request-1", goal), priority = 0)
        while (agenda.isNotEmpty() && (limit == null || reports.size < limit)) {
            val item = agenda.removeAt(0)
            process(item.request)
        }
        return SnipRunResult(reports.toList(), trace.toList(), processes.values.toList(), channels.values.toList())
    }

    private fun reset() {
        nextProcess = 1
        nextChannel = 1
        nextReport = 1
        agenda.clear()
        processes.clear()
        channels.clear()
        reports.clear()
        trace.clear()
    }

    private fun enqueue(request: SnipRequest, priority: Int) {
        agenda += SnipAgendaItem(priority, request)
        agenda.sortWith(compareBy<SnipAgendaItem> { it.priority }.thenBy { it.request.depth })
        trace += SnipTraceEvent("enqueue", "queued ${request.goal.render()}", request = request)
    }

    private fun process(request: SnipRequest) {
        if (request.depth > maxDepth) {
            trace += SnipTraceEvent("cutoff", "depth cutoff for ${request.goal.render()}", request = request)
            return
        }
        val processId = SnipProcessId("P${nextProcess++}")
        processes[processId] = SnipProcess(processId, request.goal, SnipProcessState.Running, depth = request.depth)
        trace += SnipTraceEvent("run", "processing ${request.goal.render()}", processId, request)

        factProvider().forEach { fact ->
            val substitution = Unifier.unify(request.goal, fact)
            if (substitution != null) emitReport(request, processId, substitution, fact)
        }

        ruleProvider().forEach { rule ->
            rule.consequents.forEach { consequent ->
                val substitution = Unifier.unify(request.goal, consequent)
                if (substitution != null) {
                    val instantiatedAntecedents = rule.antecedents.map(substitution::apply)
                    if (instantiatedAntecedents.isEmpty()) emitReport(request, processId, substitution, substitution.apply(consequent))
                    else spawnAntecedentChain(request, processId, instantiatedAntecedents, substitution, rule)
                }
            }
        }
        processes[processId] = processes.getValue(processId).copy(state = SnipProcessState.Completed)
    }

    private fun spawnAntecedentChain(parentRequest: SnipRequest, parentProcess: SnipProcessId, antecedents: List<Atom>, seed: Substitution, rule: Rule) {
        trace += SnipTraceEvent("rule", "rule ${rule.name} selected for ${parentRequest.goal.render()}", parentProcess, parentRequest)
        antecedents.forEachIndexed { index, antecedent ->
            val request = SnipRequest("${parentRequest.id}.${rule.name}.$index", antecedent, parentProcess, parentRequest.context, parentRequest.depth + 1)
            val childProcess = SnipProcessId("P${nextProcess}")
            val channelId = SnipChannelId("C${nextChannel++}")
            channels[channelId] = SnipChannel(channelId, parentProcess, childProcess, requests = listOf(request))
            processes[parentProcess] = processes.getValue(parentProcess).copy(outgoing = processes.getValue(parentProcess).outgoing + channelId, state = SnipProcessState.Waiting)
            enqueue(request.copy(goal = seed.apply(request.goal)), priority = parentRequest.depth + 1)
        }
    }

    private fun emitReport(request: SnipRequest, process: SnipProcessId, substitution: Substitution, fact: Atom) {
        val report = SnipReport("R${nextReport++}", request.id, substitution, positive = fact.positive, derived = fact)
        reports += report
        processes[process] = processes.getValue(process).copy(state = SnipProcessState.Reported, substitutions = processes.getValue(process).substitutions + substitution)
        trace += SnipTraceEvent("report", "reported ${fact.render()}", process, request, report)
    }
}
