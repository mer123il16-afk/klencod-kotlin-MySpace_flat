package com.myspace.games

/** قواعد توفير البطارية لمن تطلع من اللعبة. */
object Idle {
    private const val STOP_AFTER_MS = 5 * 60_000L

    fun tickDelay(suspended: Boolean) = if (suspended) 5_000L else 1_000L

    fun shouldStop(suspended: Boolean, awayMs: Long) = suspended && awayMs >= STOP_AFTER_MS
}
