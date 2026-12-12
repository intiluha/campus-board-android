package xyz.intiluha.campusboard.model

/** The four kinds of hold on the board, left to right; [code] is the first letter of an attempt's code. */
enum class HoldType(val code: Char, val label: String, val rungs: Int) {
    SLOPER('S', "Sloper", 12),
    JUG('J', "Jug", 12),
    CRIMP('C', "Crimp", 12),
    BALL('B', "Ball", 8),
}

enum class Hand(val code: Char, val label: String) {
    LEFT('L', "left"),
    RIGHT('R', "right");

    val other: Hand get() = if (this == LEFT) RIGHT else LEFT
}

/** A numbered circle on the board: move [number] lands on [rung], on the hold's [side]. */
data class Label(val rung: Int, val side: Hand, val number: Int)

/**
 * One attempt, possibly still being entered: the hold type, the hand that moves first and the
 * rungs reached, in order. Both hands start on rung 1, which is not part of [moves], and the
 * hands alternate from [first] on.
 *
 * Its [code] is what the text field holds and what the history stores: `JL4` is 1-4 on jugs,
 * left hand first; `CR355311` is 1-3-5-5-3-1-1 on crimps, right hand first. Rungs 10, 11 and 12
 * are written `A`, `B` and `C`, so that every move stays one character.
 */
data class Attempt(val hold: HoldType? = null, val first: Hand? = null, val moves: List<Int> = emptyList()) {
    val code: String
        get() = buildString {
            hold?.let { append(it.code) }
            first?.let { append(it.code) }
            moves.forEach { append(RUNGS[it - 1]) }
        }

    /** Whether there is something to log: a hold, a hand and at least one move. */
    val complete: Boolean get() = hold != null && first != null && moves.isNotEmpty()

    /** The rungs spelled out, starting rung included: `1-3-5`. */
    val sequence: String get() = (listOf(1) + moves).joinToString("-")

    /**
     * A tap on [rung] of a [hold], on its [side]. The first tap on a hold type starts an attempt
     * and its side says which hand moves first; later taps on the same type add a move whatever
     * the side. A tap on another type starts over: no attempt mixes hold types.
     */
    fun tap(hold: HoldType, side: Hand, rung: Int): Attempt =
        if (hold == this.hold && first != null) copy(moves = moves + rung)
        else Attempt(hold, side, listOf(rung))

    /** The circles to draw: `0` on both sides of rung 1 once the hold type is known, then one per move. */
    fun labels(): List<Label> {
        if (hold == null) return emptyList()
        val labels = mutableListOf(Label(1, Hand.LEFT, 0), Label(1, Hand.RIGHT, 0))
        var hand = first ?: return labels
        moves.forEachIndexed { i, rung ->
            labels += Label(rung, hand, i + 1)
            hand = hand.other
        }
        return labels
    }

    companion object {
        private const val RUNGS = "123456789ABC"

        /**
         * Reads a code leniently, as typed: any case, and a character that does not fit where it
         * stands (a third letter, a rung the hold type lacks) is dropped. `parse(x).code` is
         * therefore the cleaned-up text.
         */
        fun parse(text: String): Attempt {
            var hold: HoldType? = null
            var first: Hand? = null
            val moves = mutableListOf<Int>()
            for (c in text.uppercase()) {
                val h = hold
                when {
                    h == null -> hold = HoldType.entries.find { it.code == c }
                    first == null -> first = Hand.entries.find { it.code == c }
                    else -> (RUNGS.indexOf(c) + 1).takeIf { it in 1..h.rungs }?.let { moves += it }
                }
            }
            return Attempt(hold, first, moves)
        }
    }
}
