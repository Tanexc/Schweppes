package ru.mephi.schweppes.tool.sneps.domain.service

import ru.mephi.schweppes.tool.sneps.domain.model.Atom
import ru.mephi.schweppes.tool.sneps.domain.model.Substitution
import ru.mephi.schweppes.tool.sneps.domain.model.Term

object Unifier {
    fun unify(left: Atom, right: Atom, initial: Substitution = Substitution()): Substitution? {
        if (left.predicate != right.predicate || left.positive != right.positive || left.arguments.size != right.arguments.size) return null
        return left.arguments.zip(right.arguments).fold(initial as Substitution?) { acc, (a, b) ->
            acc?.let { unifyTerms(it.apply(a), it.apply(b), it) }
        }
    }

    fun unifyTerms(left: Term, right: Term, substitution: Substitution = Substitution()): Substitution? = when {
        left == right -> substitution
        left is Term.Variable -> substitution.bind(left, right)
        right is Term.Variable -> substitution.bind(right, left)
        left is Term.Compound && right is Term.Compound -> unifyCompound(left, right, substitution)
        else -> null
    }

    private fun unifyCompound(left: Term.Compound, right: Term.Compound, substitution: Substitution): Substitution? {
        if (left.functor != right.functor || left.arguments.size != right.arguments.size) return null
        return left.arguments.zip(right.arguments).fold(substitution as Substitution?) { acc, (a, b) ->
            acc?.let { unifyTerms(it.apply(a), it.apply(b), it) }
        }
    }
}
