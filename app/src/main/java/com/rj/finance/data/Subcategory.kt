package com.rj.finance.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A predefined sub-category belonging to a [CategoryEntity], e.g. "Lunch" under
 * "Food". These power the suggestion chips in the add/edit sheet; the expense
 * itself stores its sub-category as free text, so typed values aren't limited
 * to this list.
 */
@Entity(tableName = "subcategories", indices = [Index("categoryId")])
data class Subcategory(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val categoryId: Long,
    val label: String,
    val position: Int
)
