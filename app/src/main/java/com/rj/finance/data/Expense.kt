package com.rj.finance.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A single spend. Amount is stored in integer cents to avoid floating-point drift.
 * [categoryId] references a [CategoryEntity]; if that category is later deleted the
 * UI falls back to [FallbackCategory]. [subcategory] is optional free text (e.g.
 * "Lunch"). [timestamp] is epoch millis of the spend.
 */
@Entity(tableName = "expenses", indices = [Index("categoryId")])
data class Expense(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amountCents: Long,
    val categoryId: Long,
    val subcategory: String? = null,
    val note: String = "",
    val timestamp: Long
)
