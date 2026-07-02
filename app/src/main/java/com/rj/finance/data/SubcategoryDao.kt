package com.rj.finance.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SubcategoryDao {
    @Query("SELECT * FROM subcategories ORDER BY position ASC, id ASC")
    fun observeAll(): Flow<List<Subcategory>>

    @Insert
    suspend fun insert(subcategory: Subcategory): Long

    @Delete
    suspend fun delete(subcategory: Subcategory)

    @Query("SELECT COALESCE(MAX(position), -1) FROM subcategories WHERE categoryId = :categoryId")
    suspend fun maxPosition(categoryId: Long): Int

    @Query("SELECT COUNT(*) FROM subcategories WHERE categoryId = :categoryId AND label = :label COLLATE NOCASE")
    suspend fun countMatching(categoryId: Long, label: String): Int

    @Query("DELETE FROM subcategories WHERE categoryId = :categoryId")
    suspend fun deleteByCategory(categoryId: Long)
}
