package com.rj.finance.data

/** The starter set seeded into the database the first time the app runs. */
object DefaultCategories {
    data class Seed(val label: String, val emoji: String, val colorArgb: Long)

    val seed = listOf(
        Seed("Food", "🍜", 0xFFFF7043),
        Seed("Groceries", "🛒", 0xFF66BB6A),
        Seed("Transport", "🚌", 0xFF42A5F5),
        Seed("Shopping", "🛍️", 0xFFAB47BC),
        Seed("Bills", "🧾", 0xFF26A69A),
        Seed("Fun", "🎉", 0xFFFFB300),
        Seed("Health", "💊", 0xFFEC407A),
        Seed("Other", "•", 0xFF78909C),
    )
}
