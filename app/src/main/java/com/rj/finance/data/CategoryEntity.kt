package com.rj.finance.data

import androidx.compose.ui.graphics.Color
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A user-customizable spending category. Stored in the database so it can be
 * renamed, recolored, added to, or removed from the in-app Categories screen.
 * [colorArgb] is a 0xAARRGGBB value; [position] is the user's display order.
 */
@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val emoji: String,
    val colorArgb: Long,
    val position: Int
) {
    val color: Color get() = Color(colorArgb)
}

/** How an expense whose category was deleted is rendered. */
object FallbackCategory {
    const val LABEL = "Other"
    const val EMOJI = "•"
    const val COLOR_ARGB = 0xFF9E9E9E
}
