package com.samrat.cardboardhands

/**
 * Keeps each hand's side stable between frames: hands are followed by wrist position,
 * and a side changes only after the model disagrees several frames in a row.
 */
class HandIdentity {
    class Seen(val x: Float, val y: Float, val saysLeft: Boolean)

    private class Track(var x: Float, var y: Float, var left: Boolean, var seenMs: Long, var against: Int = 0)

    private var tracks = emptyList<Track>()

    /** Returns "is left" for every hand, in input order; two hands never share a side. */
    fun assign(hands: List<Seen>, nowMs: Long): BooleanArray {
        val free = tracks.filter { nowMs - it.seenMs < FORGET_MS }.toMutableList()
        val matched = arrayOfNulls<Track>(hands.size)
        // Closest pairs first, so one hand cannot steal the other's track.
        hands.indices.flatMap { i -> free.map { t -> Triple(i, t, distance2(hands[i], t)) } }
            .sortedBy { it.third }
            .forEach { (i, track, d) ->
                if (d < MAX_JUMP * MAX_JUMP && matched[i] == null && track in free) {
                    matched[i] = track
                    free.remove(track)
                }
            }
        val result = hands.mapIndexed { i, hand ->
            val track = matched[i] ?: Track(hand.x, hand.y, hand.saysLeft, nowMs).also { matched[i] = it }
            track.against = if (hand.saysLeft == track.left) 0 else track.against + 1
            if (track.against >= SWITCH_FRAMES) { track.left = hand.saysLeft; track.against = 0 }
            track.x = hand.x; track.y = hand.y; track.seenMs = nowMs
            track
        }
        if (result.size == 2 && result[0].left == result[1].left) {
            // Keep the older (matched) side; on a tie the left one in the picture is the left hand.
            val firstIsLeft = hands[0].x <= hands[1].x
            result[0].left = firstIsLeft
            result[1].left = !firstIsLeft
        }
        tracks = result + free
        return BooleanArray(result.size) { result[it].left }
    }

    private fun distance2(hand: Seen, track: Track): Float {
        val dx = hand.x - track.x
        val dy = hand.y - track.y
        return dx * dx + dy * dy
    }

    private companion object {
        const val FORGET_MS = 500L
        const val MAX_JUMP = .3f
        const val SWITCH_FRAMES = 5
    }
}
