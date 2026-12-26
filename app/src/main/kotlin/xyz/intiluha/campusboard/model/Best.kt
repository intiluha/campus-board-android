package xyz.intiluha.campusboard.model

/**
 * The best attempts so far: for each cell, the highest rung reached. There is a cell per hold type,
 * first hand and first move at most, however long the history, so checking an attempt against the
 * bests and adding it to them take the same time at any length.
 */
data class Best(private val rungs: Map<Cell, Int> = emptyMap()) {
    /**
     * What a best is a best of: the move that follows [from], which is the first move if [from] is
     * null, else the second one of the attempts that began with 1-[from]. Whatever came after that
     * move does not count, so `JR4` and `JR46` are both a first move to 4.
     */
    data class Cell(val hold: HoldType, val hand: Hand, val from: Int?)

    /** The bests on one [hold] type. [rows] always start with the first move; no row is empty. */
    data class Table(val hold: HoldType, val rows: List<Row>)

    /** The highest rungs reached from [from] (see [Cell]), by first hand. */
    data class Row(val from: Int?, val best: Map<Hand, Int>)

    /** Whether [attempt] would change a table: a first entry in a cell or a higher rung. A repeat of a best changes nothing. */
    fun improvedBy(attempt: Attempt): Boolean = cells(attempt).any { (cell, rung) -> rung > (rungs[cell] ?: 0) }

    operator fun plus(attempt: Attempt): Best =
        if (improvedBy(attempt)) Best(rungs.toMutableMap().also { it.add(attempt) }) else this

    /** The tables of the hold types that have an attempt, in the board's order. */
    fun tables(): List<Table> = HoldType.entries.mapNotNull { hold ->
        val rows = rungs.entries.filter { it.key.hold == hold }
            .groupBy { it.key.from }
            .map { (from, cells) -> Row(from, cells.associate { it.key.hand to it.value }) }
            .sortedBy { it.from ?: 0 }
        rows.takeIf { it.isNotEmpty() }?.let { Table(hold, it) }
    }

    /**
     * What to try next on [hold] with [hand] first: the attempts that would be a record, leaving out
     * those harder than another of them, with either hand first. An attempt is a first move, `[a]`
     * for 1-a, or two, `[a, b]` for 1-a-b; the first goes up at least to rung 2 and the second at
     * least to where the first went. Harder means, step by step, with the same hand first: a bigger
     * first move (1-a < 1-(a+1)), one more move (1-a < 1-a-b), a higher second move
     * (1-a-b < 1-a-(b+1)), both moves one rung higher (1-a-b < 1-(a+1)-(b+1)); and a second move as
     * big as a first move of the same hand, which is the other one first: `CL4` < `CR25`.
     * First moves come first, then two moves by their first.
     */
    fun tryNext(hold: HoldType, hand: Hand): List<List<Int>> {
        val top = hold.rungs
        fun record(goal: Pair<Hand, List<Int>>): Boolean {
            val (h, attempt) = goal
            return attempt.last() > (rungs[Cell(hold, h, attempt.getOrNull(1)?.let { attempt[0] })] ?: 0)
        }
        fun harder(goal: Pair<Hand, List<Int>>): List<Pair<Hand, List<Int>>> {
            val (h, attempt) = goal
            return if (attempt.size == 1) {
                // 1-(1+d) with one hand first is easier than 1-b-(b+d) with the other first: the same hand moves d rungs up from the other.
                val a = attempt[0]
                listOfNotNull(listOf(a + 1).takeIf { a < top }).map { h to it } +
                    (a..top).map { h to listOf(a, it) } +
                    (2..top - a + 1).map { h.other to listOf(it, it + a - 1) }
            } else {
                val (a, b) = attempt
                listOf(listOf(a, b + 1), listOf(a + 1, b + 1)).filter { it[1] <= top }.map { h to it }
            }
        }
        val attempts = (2..top).map { listOf(it) } + (2..top).flatMap { a -> (a..top).map { listOf(a, it) } }
        val records = Hand.entries.flatMap { h -> attempts.map { h to it } }.filter(::record)
        // Everything strictly harder than some record, through attempts that are no records too.
        val beaten = HashSet<Pair<Hand, List<Int>>>()
        val todo = ArrayDeque(records.flatMap(::harder))
        while (todo.isNotEmpty()) {
            val next = todo.removeFirst()
            if (beaten.add(next)) todo += harder(next)
        }
        return records.filter { it.first == hand && it !in beaten }.map { it.second }
    }

    companion object {
        fun of(attempts: Iterable<Attempt>): Best = Best(buildMap { attempts.forEach { add(it) } })

        private fun MutableMap<Cell, Int>.add(attempt: Attempt) =
            cells(attempt).forEach { (cell, rung) -> this[cell] = maxOf(rung, this[cell] ?: 0) }

        /** The cells an attempt counts for, at most two, with the rung it reached in each. */
        private fun cells(attempt: Attempt): List<Pair<Cell, Int>> {
            if (!attempt.complete) return emptyList()
            val (hold, first, moves) = attempt
            return listOfNotNull(
                Cell(hold!!, first!!, null) to moves[0],
                moves.getOrNull(1)?.let { Cell(hold, first, moves[0]) to it },
            )
        }
    }
}
