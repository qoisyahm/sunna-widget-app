package id.sunna.app.data

import java.util.Random

/**
 * Picks the ayah for a given day: shuffledOrder[epochDay % size].
 * The shuffle uses a fixed seed, so the app and every widget agree on the same ayah
 * for the same date, even when a background worker runs late.
 */
object DailyAyah {
    const val SEED = 20261211L

    fun shuffledOrder(size: Int, seed: Long = SEED): IntArray {
        val order = IntArray(size) { it }
        val random = Random(seed)
        for (i in size - 1 downTo 1) {
            val j = random.nextInt(i + 1)
            order[i] = order[j].also { order[j] = order[i] }
        }
        return order
    }

    fun indexFor(epochDay: Long, size: Int): Int =
        shuffledOrder(size)[Math.floorMod(epochDay, size.toLong()).toInt()]
}
