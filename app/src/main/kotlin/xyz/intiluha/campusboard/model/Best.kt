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

    /**
     * The bests on one [hold] type. [hands] are the columns: the hands that have an attempt, left
     * before right. [rows] always start with the first move; no row is empty.
     */
    data class Table(val hold: HoldType, val hands: List<Hand>, val rows: List<Row>)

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
        // Every attempt has a first move, so the first row has all the hands.
        rows.firstOrNull()?.let { first -> Table(hold, Hand.entries.filter { it in first.best }, rows) }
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
