package xyz.intiluha.campusboard.model

/** The best attempts so far, per hold type and first hand. */
object Best {
    /**
     * The biggest first move: the highest rung an attempt went to straight from rung 1.
     * Whatever followed does not count, so `JR4` and `JR46` are both a 1-4.
     */
    /**
     * Whether logging [attempt] after [before] changes either table: a first entry in a cell, a
     * higher rung, or another way to the top rung of two moves. A repeat of a best changes nothing.
     */
    fun improves(before: List<Attempt>, attempt: Attempt): Boolean {
        val after = before + attempt
        return firstMove(after) != firstMove(before) || twoMoves(after) != twoMoves(before)
    }

    fun firstMove(attempts: List<Attempt>): Map<Pair<HoldType, Hand>, Int> =
        attempts.filter { it.complete }
            .groupBy { it.hold!! to it.first!! }
            .mapValues { (_, same) -> same.maxOf { it.moves[0] } }

    /**
     * The biggest two moves: among attempts of at least two moves, the highest rung reached with
     * the second. Each way of getting there is listed, by its first move, the longest first:
     * 1-4-6 and 1-3-6 are both bests for rung 6. What followed the second move does not count.
     */
    fun twoMoves(attempts: List<Attempt>): Map<Pair<HoldType, Hand>, List<Pair<Int, Int>>> =
        attempts.filter { it.complete && it.moves.size >= 2 }
            .groupBy { it.hold!! to it.first!! }
            .mapValues { (_, same) ->
                val top = same.maxOf { it.moves[1] }
                same.filter { it.moves[1] == top }.map { it.moves[0] }.distinct().sortedDescending().map { it to top }
            }
}
