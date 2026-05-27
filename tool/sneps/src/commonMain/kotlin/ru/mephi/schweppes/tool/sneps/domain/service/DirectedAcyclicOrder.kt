package ru.mephi.schweppes.tool.sneps.domain.service

class DirectedAcyclicOrder<T> {
    private val parents: MutableMap<T, MutableSet<T>> = linkedMapOf()

    fun add(item: T) {
        parents.getOrPut(item) { linkedSetOf() }
    }

    fun addEdge(child: T, parent: T) {
        add(child)
        add(parent)
        require(child != parent) { "Self cycle is not allowed: $child" }
        require(!isSubtypeOf(parent, child)) { "Cycle is not allowed: $child -> $parent" }
        parents.getValue(child).add(parent)
    }

    fun directParents(child: T): Set<T> = parents[child].orEmpty()

    fun isSubtypeOf(child: T, parent: T): Boolean {
        if (child == parent) return true
        val visited = linkedSetOf<T>()
        val stack = ArrayDeque<T>()
        parents[child].orEmpty().forEach(stack::add)
        while (stack.isNotEmpty()) {
            val current = stack.removeLast()
            if (!visited.add(current)) continue
            if (current == parent) return true
            parents[current].orEmpty().forEach(stack::add)
        }
        return false
    }

    fun transitiveParents(child: T): Set<T> {
        val result = linkedSetOf<T>()
        val stack = ArrayDeque<T>()
        parents[child].orEmpty().forEach(stack::add)
        while (stack.isNotEmpty()) {
            val current = stack.removeLast()
            if (result.add(current)) parents[current].orEmpty().forEach(stack::add)
        }
        return result
    }

    fun allEdges(): Set<Pair<T, T>> = parents.flatMap { (child, values) -> values.map { child to it } }.toSet()

    fun clear() {
        parents.clear()
    }
}
