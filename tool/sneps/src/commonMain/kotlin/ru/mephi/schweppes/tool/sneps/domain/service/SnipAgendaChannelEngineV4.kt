package ru.mephi.schweppes.tool.sneps.domain.service

import ru.mephi.schweppes.tool.sneps.domain.model.*
import kotlin.math.max

class SnipAgendaChannelEngineV4(
    private val factsProvider: () -> Set<Atom>,
    private val rulesProvider: () -> List<Rule>,
    private val supportProvider: (Atom) -> Set<NodeId> = { emptySet() },
    private val maxDepth: Int = 32
) {
    private var requestSeq = 1
    private var processSeq = 1
    private var channelSeq = 1

    fun backward(query: Atom, context: ContextName = SnepsDefaults.DefaultContext, limit: Int? = null): SnipRunResult {
        val agenda = ArrayDeque<SnipAgendaItem>()
        val processes = linkedMapOf<SnipProcessId, SnipProcess>()
        val channels = linkedMapOf<SnipChannelId, SnipChannel>()
        val reports = mutableListOf<SnipReport>()
        val trace = mutableListOf<SnipTraceEvent>()
        val visited = mutableSetOf<Pair<Atom, Int>>()

        val root = newProcess(query, depth = 0)
        processes[root.id] = root
        agenda.add(SnipAgendaItem(0, newRequest(query, requester = root.id, context = context, depth = 0)))

        while (agenda.isNotEmpty() && (limit == null || reports.size < limit)) {
            val item = agenda.removeFirst()
            val request = item.request
            if (!visited.add(request.goal to request.depth)) continue
            trace += SnipTraceEvent("request", "Processing ${request.goal.render()}", request = request)
            if (request.depth > maxDepth) {
                trace += SnipTraceEvent("cutoff", "Depth cutoff for ${request.goal.render()}", request = request)
                continue
            }

            factsProvider().forEach { fact ->
                val substitution = Unifier.unify(request.goal, fact) ?: return@forEach
                val report = SnipReport(
                    id = "report-${reports.size + 1}",
                    requestId = request.id,
                    substitution = substitution,
                    support = supportProvider(fact),
                    positive = fact.positive,
                    derived = substitution.apply(request.goal)
                )
                reports += report
                trace += SnipTraceEvent("matched-fact", "Matched ${fact.render()}", request = request, report = report)
            }

            rulesProvider().forEach { rule ->
                rule.consequents.forEach { consequent ->
                    val consequentSubstitution = Unifier.unify(request.goal, consequent) ?: return@forEach
                    val antecedents = rule.antecedents.map(consequentSubstitution::apply)
                    val ruleProcess = newProcess(request.goal, depth = request.depth + 1)
                    processes[ruleProcess.id] = ruleProcess.copy(state = SnipProcessState.Waiting)
                    trace += SnipTraceEvent("rule-selected", "Rule ${rule.name} can derive ${request.goal.render()}", process = ruleProcess.id, request = request)
                    antecedents.forEach { antecedent ->
                        val channel = newChannel(from = ruleProcess.id, to = root.id)
                        channels[channel.id] = channel
                        val subRequest = newRequest(antecedent, requester = ruleProcess.id, context = context, depth = request.depth + 1)
                        agenda.add(SnipAgendaItem(item.priority + 1, subRequest))
                        trace += SnipTraceEvent("subgoal", "Generated subgoal ${antecedent.render()}", process = ruleProcess.id, request = subRequest)
                    }
                }
            }
        }

        val completedProcesses = processes.values.map { process ->
            val hasReport = reports.any { it.derived == process.goal }
            process.copy(state = if (hasReport) SnipProcessState.Reported else SnipProcessState.Completed)
        }
        return SnipRunResult(reports.distinctBy { it.derived to it.substitution }, trace, completedProcesses, channels.values.toList())
    }

    fun forward(seed: Collection<Atom>, context: ContextName = SnepsDefaults.DefaultContext): SnipRunResult {
        val trace = mutableListOf<SnipTraceEvent>()
        val reports = mutableListOf<SnipReport>()
        val processes = mutableListOf<SnipProcess>()
        val known = linkedSetOf<Atom>()
        known += factsProvider()
        known += seed
        var changed = true
        var depth = 0
        while (changed && depth <= maxDepth) {
            changed = false
            depth++
            for (rule in rulesProvider()) {
                val substitutions = matchAll(rule.antecedents, known)
                for (substitution in substitutions) {
                    for (consequent in rule.consequents.map(substitution::apply)) {
                        if (known.add(consequent)) {
                            val process = newProcess(consequent, depth)
                            processes += process.copy(state = SnipProcessState.Reported)
                            val report = SnipReport("report-${reports.size + 1}", "forward-$depth", substitution, emptySet(), consequent.positive, consequent)
                            reports += report
                            trace += SnipTraceEvent("forward-fired", "Rule ${rule.name} asserted ${consequent.render()}", process.id, report = report)
                            changed = true
                        }
                    }
                }
            }
        }
        return SnipRunResult(reports, trace, processes, emptyList())
    }

    private fun matchAll(patterns: List<Atom>, facts: Set<Atom>): List<Substitution> {
        var substitutions = listOf(Substitution())
        for (pattern in patterns) {
            val next = mutableListOf<Substitution>()
            for (substitution in substitutions) {
                val applied = substitution.apply(pattern)
                for (fact in facts) Unifier.unify(applied, fact, substitution)?.let(next::add)
            }
            substitutions = next.distinctBy { it.bindings }
            if (substitutions.isEmpty()) break
        }
        return substitutions
    }

    private fun newRequest(goal: Atom, requester: SnipProcessId?, context: ContextName, depth: Int): SnipRequest =
        SnipRequest("request-${requestSeq++}", goal, requester, context, depth)

    private fun newProcess(goal: Atom, depth: Int): SnipProcess =
        SnipProcess(SnipProcessId("process-${processSeq++}"), goal, SnipProcessState.Ready, depth = depth)

    private fun newChannel(from: SnipProcessId, to: SnipProcessId): SnipChannel =
        SnipChannel(SnipChannelId("channel-${channelSeq++}"), from, to)
}
