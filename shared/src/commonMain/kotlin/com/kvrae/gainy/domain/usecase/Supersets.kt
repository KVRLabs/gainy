package com.kvrae.gainy.domain.usecase

/**
 * Superset grouping helpers. An ordered list of exercises carries a nullable group id each;
 * consecutive exercises with the same non-null id form a superset.
 */

/** Returns new group ids after linking item [index] with the next item. */
fun linkWithNext(groups: List<Int?>, index: Int): List<Int?> {
    if (index !in 0 until groups.lastIndex) return groups
    val group = groups[index] ?: groups[index + 1] ?: ((groups.filterNotNull().maxOrNull() ?: 0) + 1)
    val oldNext = groups[index + 1]
    return groups.mapIndexed { i, g ->
        when {
            i == index || i == index + 1 -> group
            // Merge the next item's old superset into this one.
            oldNext != null && g == oldNext -> group
            else -> g
        }
    }
}

/** Returns new group ids after removing item [index] from its superset; a lone leftover is ungrouped too. */
fun unlink(groups: List<Int?>, index: Int): List<Int?> {
    val group = groups.getOrNull(index) ?: return groups
    val updated = groups.toMutableList().also { it[index] = null }
    val remaining = updated.indices.filter { updated[it] == group }
    if (remaining.size == 1) updated[remaining.single()] = null
    return updated
}

/** Display labels ("A", "B", …) per item, by order of first appearance; null when not in a superset. */
fun supersetLabels(groups: List<Int?>): List<String?> {
    val order = groups.filterNotNull().distinct()
    return groups.map { g -> g?.let { ('A' + order.indexOf(it)).toString() } }
}

/** True when item [index] is the last of its superset (or not in one), i.e. rest should start after it. */
fun isLastInSuperset(groups: List<Int?>, index: Int): Boolean {
    val group = groups.getOrNull(index) ?: return true
    return groups.drop(index + 1).none { it == group }
}
