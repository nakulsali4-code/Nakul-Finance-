package com.example.util

import android.content.Context
import kotlin.random.Random

data class DailyThought(
    val text: String,
    val author: String = ""
)

/**
 * 525+ unique Gujarati suvichar quotes with a persistent shuffle-bag rotation
 * so no quote repeats until every quote in the collection has been shown.
 */
object DailyThoughts {
    val quotes: List<DailyThought> = (
        SuvicharPart1.quotes + SuvicharPart2.quotes + SuvicharPart3.quotes
        ).distinctBy { it.text }

    val totalCount: Int
        get() = quotes.size

    fun initialIndex(): Int = Random.nextInt(quotes.size)

    fun nextIndex(currentIndex: Int): Int {
        if (quotes.size <= 1) return 0
        var candidate = Random.nextInt(quotes.size)
        if (candidate == currentIndex) {
            candidate = (currentIndex + 1) % quotes.size
        }
        return candidate
    }

    fun getAt(index: Int): DailyThought {
        val safe = ((index % quotes.size) + quotes.size) % quotes.size
        return quotes[safe]
    }
}

/**
 * Persists a shuffled deck of indices in SharedPreferences so the app,
 * home screen widget, and 10-minute notification receiver all cycle through
 * all 500+ quotes without repeating the same quote prematurely.
 */
object SuvicharStore {
    private const val PREFS_NAME = "suvichar_store_prefs"
    private const val KEY_ORDER = "shuffled_order"
    private const val KEY_POS = "current_pos"
    private const val KEY_ENABLED_10M = "suvichar_10m_enabled"
    private const val KEY_SCREEN_ON_ENABLED = "suvichar_screen_on_enabled"
    private const val KEY_LAST_SCREEN_ON_MS = "last_screen_on_suvichar_ms"
    private const val KEY_LAST_INDEX = "last_shown_index"

    @Synchronized
    fun currentIndex(context: Context): Int {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val total = DailyThoughts.totalCount
        if (total == 0) return 0
        val order = readOrCreateOrder(prefs, total)
        val pos = prefs.getInt(KEY_POS, 0).coerceIn(0, order.lastIndex)
        return order[pos]
    }

    @Synchronized
    fun currentThought(context: Context): DailyThought =
        DailyThoughts.getAt(currentIndex(context))

    @Synchronized
    fun currentProgress(context: Context): Pair<Int, Int> {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val total = DailyThoughts.totalCount
        if (total == 0) return 1 to 0
        val pos = prefs.getInt(KEY_POS, 0).coerceIn(0, total - 1)
        return (pos + 1) to total
    }

    @Synchronized
    fun nextIndex(context: Context): Int {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val total = DailyThoughts.totalCount
        if (total <= 1) return 0

        val currentOrder = readOrCreateOrder(prefs, total)
        val currentPos = prefs.getInt(KEY_POS, 0).coerceIn(0, currentOrder.lastIndex)
        val lastShown = currentOrder[currentPos]

        val nextPos = currentPos + 1
        return if (nextPos < currentOrder.size) {
            val idx = currentOrder[nextPos]
            prefs.edit()
                .putInt(KEY_POS, nextPos)
                .putInt(KEY_LAST_INDEX, idx)
                .apply()
            idx
        } else {
            val newOrder = (0 until total).shuffled().toMutableList()
            if (newOrder.firstOrNull() == lastShown && newOrder.size > 1) {
                val swapIdx = Random.nextInt(1, newOrder.size)
                val tmp = newOrder[0]
                newOrder[0] = newOrder[swapIdx]
                newOrder[swapIdx] = tmp
            }
            val idx = newOrder[0]
            prefs.edit()
                .putString(KEY_ORDER, newOrder.joinToString(","))
                .putInt(KEY_POS, 0)
                .putInt(KEY_LAST_INDEX, idx)
                .apply()
            idx
        }
    }

    @Synchronized
    fun nextThought(context: Context): DailyThought =
        DailyThoughts.getAt(nextIndex(context))

    fun isScreenOnEnabled(context: Context): Boolean {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        // Default to true so Suvichar appears when the mobile screen turns on
        return prefs.getBoolean(KEY_SCREEN_ON_ENABLED, true)
    }

    fun setScreenOnEnabled(context: Context, enabled: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_SCREEN_ON_ENABLED, enabled)
            .putBoolean(KEY_ENABLED_10M, false)
            .apply()
    }

    @Synchronized
    fun markAndCheckScreenOnCooldown(context: Context, cooldownMs: Long = 3_000L): Boolean {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val last = prefs.getLong(KEY_LAST_SCREEN_ON_MS, 0L)
        if (now - last < cooldownMs) {
            return false
        }
        prefs.edit().putLong(KEY_LAST_SCREEN_ON_MS, now).apply()
        return true
    }

    fun isPeriodicEnabled(context: Context): Boolean = false

    fun setPeriodicEnabled(context: Context, enabled: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ENABLED_10M, false)
            .apply()
    }

    private fun readOrCreateOrder(
        prefs: android.content.SharedPreferences,
        total: Int
    ): List<Int> {
        val raw = prefs.getString(KEY_ORDER, null)
        if (!raw.isNullOrBlank()) {
            val parsed = raw.split(",").mapNotNull { it.toIntOrNull() }
            if (parsed.size == total && parsed.all { it in 0 until total }) {
                return parsed
            }
        }
        val fresh = (0 until total).shuffled()
        prefs.edit()
            .putString(KEY_ORDER, fresh.joinToString(","))
            .putInt(KEY_POS, 0)
            .putInt(KEY_LAST_INDEX, fresh.firstOrNull() ?: 0)
            .apply()
        return fresh
    }
}
