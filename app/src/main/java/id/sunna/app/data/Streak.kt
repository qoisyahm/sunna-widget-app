package id.sunna.app.data

/** Missed days that can be filled in per calendar month. */
const val RESTORES_PER_MONTH = 3

/**
 * Reading streak as shown on the home card.
 * [count] is days actually read; restored days keep the chain together but are not counted.
 * [lost] is the streak that comes back for [cost] restores, 0 when there is nothing to restore.
 */
data class Streak(
    val count: Int = 0,
    val readToday: Boolean = false,
    val lost: Int = 0,
    val missed: Set<Long> = emptySet(),
    val restoresLeft: Int = RESTORES_PER_MONTH,
) {
    val alive get() = count > 0
    val cost get() = missed.size
}

/** Works out the streak on [today] from the epoch days that were [read] and [restored]. */
fun streakOn(today: Long, read: Set<Long>, restored: Set<Long>, restoresLeft: Int): Streak {
    val kept = read + restored
    // Today isn't missed until it is over, so an unread today never breaks the chain.
    val start = if (today in kept) today else today - 1
    var day = start
    var count = 0
    while (day in kept) { if (day in read) count++; day-- }

    // The gap right behind the current run, offered while it is still recent.
    val missed = mutableSetOf<Long>()
    if (today - day <= RESTORES_PER_MONTH) while (day !in kept && missed.size <= restoresLeft) { missed += day; day-- }
    var lost = 0
    if (missed.size in 1..restoresLeft) while (day in kept) { if (day in read) lost++; day-- }

    return Streak(count, today in read, lost, if (lost > 0) missed else emptySet(), restoresLeft)
}
