package net.azisaba.vanilife.runtime.recipebook

/** Decides whether a set of ingredient requirements can be met from a pool of stacks, each item used at most once. */
internal object IngredientMatcher {
    /**
     * Returns whether every requirement can be given its own item from [pool], where each pool entry is a stack and
     * how many items it holds. Uses augmenting paths so a requirement that accepts several stacks never takes an item
     * a more specific requirement needs.
     */
    fun <T> canSatisfy(requirements: List<(T) -> Boolean>, pool: List<Pair<T, Int>>): Boolean {
        val candidates = requirements.map { requirement ->
            pool.indices.filter { index -> pool[index].second > 0 && requirement(pool[index].first) }
        }
        if (candidates.any { it.isEmpty() }) {
            return false
        }

        val assigned = IntArray(requirements.size) { -1 }
        val used = IntArray(pool.size)

        fun augment(requirement: Int, visited: BooleanArray): Boolean {
            for (index in candidates[requirement]) {
                if (visited[index]) continue
                visited[index] = true
                if (used[index] < pool[index].second) {
                    assigned[requirement] = index
                    used[index]++
                    return true
                }
                for (other in requirements.indices) {
                    if (assigned[other] != index) continue
                    // `other` moves to another stack, freeing one item of this one
                    if (augment(other, visited)) {
                        used[index]--
                        assigned[requirement] = index
                        used[index]++
                        return true
                    }
                }
            }
            return false
        }

        return requirements.indices.all { requirement -> augment(requirement, BooleanArray(pool.size)) }
    }
}
