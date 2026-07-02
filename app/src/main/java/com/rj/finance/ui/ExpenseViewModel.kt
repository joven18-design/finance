package com.rj.finance.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rj.finance.data.AppDatabase
import com.rj.finance.data.CategoryEntity
import com.rj.finance.data.Expense
import com.rj.finance.data.Subcategory
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ExpenseViewModel(app: Application) : AndroidViewModel(app) {
    private val db = AppDatabase.get(app)
    private val expenseDao = db.expenseDao()
    private val categoryDao = db.categoryDao()
    private val subcategoryDao = db.subcategoryDao()

    val expenses: StateFlow<List<Expense>> = expenseDao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Categories in the user's display order — used by the Categories manager. */
    val categories: StateFlow<List<CategoryEntity>> = categoryDao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /**
     * Categories ordered by how often they've been picked (most-used first),
     * falling back to display order for ties — used by the add/edit picker.
     */
    val pickerCategories: StateFlow<List<CategoryEntity>> =
        combine(categories, expenses) { cats, exps ->
            val counts = exps.groupingBy { it.categoryId }.eachCount()
            cats.sortedWith(
                compareByDescending<CategoryEntity> { counts[it.id] ?: 0 }
                    .thenBy { it.position }
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** All predefined sub-categories, used by the Categories editor (keyed by categoryId in the UI). */
    val subcategories: StateFlow<List<Subcategory>> = subcategoryDao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /**
     * Sub-category suggestions per category: predefined ones first (in display order),
     * then values actually used in past expenses of that category (most-used first),
     * de-duplicated case-insensitively. Powers the chips under the sub-category field.
     */
    val subcategorySuggestions: StateFlow<Map<Long, List<String>>> =
        combine(subcategories, expenses) { subs, exps ->
            val predefByCat = subs.groupBy { it.categoryId }
            val usedByCat = exps
                .filter { !it.subcategory.isNullOrBlank() }
                .groupBy { it.categoryId }
            (predefByCat.keys + usedByCat.keys).associateWith { categoryId ->
                val predefined = predefByCat[categoryId].orEmpty().map { it.label }
                val seen = predefined.map { it.lowercase() }.toMutableSet()
                val used = usedByCat[categoryId].orEmpty()
                    .mapNotNull { it.subcategory?.trim() }
                    .filter { it.isNotEmpty() }
                    .groupingBy { it }.eachCount()
                    .entries.sortedByDescending { it.value }
                    .map { it.key }
                    .filter { seen.add(it.lowercase()) }
                (predefined + used).take(12)
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    // --- Expenses ---

    fun addExpense(
        amountCents: Long,
        categoryId: Long,
        subcategory: String?,
        note: String,
        timestamp: Long
    ) {
        if (amountCents <= 0) return
        viewModelScope.launch {
            expenseDao.insert(
                Expense(
                    amountCents = amountCents,
                    categoryId = categoryId,
                    subcategory = subcategory?.trim()?.ifBlank { null },
                    note = note.trim(),
                    timestamp = timestamp
                )
            )
        }
    }

    fun updateExpense(expense: Expense) {
        if (expense.amountCents <= 0) return
        viewModelScope.launch {
            expenseDao.update(
                expense.copy(
                    note = expense.note.trim(),
                    subcategory = expense.subcategory?.trim()?.ifBlank { null }
                )
            )
        }
    }

    fun deleteExpense(expense: Expense) {
        viewModelScope.launch { expenseDao.delete(expense) }
    }

    // --- Categories ---

    fun addCategory(label: String, emoji: String, colorArgb: Long) {
        val cleanLabel = label.trim()
        if (cleanLabel.isEmpty()) return
        viewModelScope.launch {
            val position = categoryDao.maxPosition() + 1
            categoryDao.insert(
                CategoryEntity(
                    label = cleanLabel,
                    emoji = emoji.trim().ifEmpty { "•" },
                    colorArgb = colorArgb,
                    position = position
                )
            )
        }
    }

    fun updateCategory(category: CategoryEntity) {
        if (category.label.isBlank()) return
        viewModelScope.launch {
            categoryDao.update(
                category.copy(
                    label = category.label.trim(),
                    emoji = category.emoji.trim().ifEmpty { "•" }
                )
            )
        }
    }

    /** Deletes a category and its predefined sub-categories. The last category can't be removed. */
    fun deleteCategory(category: CategoryEntity) {
        viewModelScope.launch {
            if (categoryDao.count() > 1) {
                subcategoryDao.deleteByCategory(category.id)
                categoryDao.delete(category)
            }
        }
    }

    // --- Sub-categories ---

    fun addSubcategory(categoryId: Long, label: String) {
        val clean = label.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            if (subcategoryDao.countMatching(categoryId, clean) == 0) {
                val position = subcategoryDao.maxPosition(categoryId) + 1
                subcategoryDao.insert(
                    Subcategory(categoryId = categoryId, label = clean, position = position)
                )
            }
        }
    }

    fun deleteSubcategory(subcategory: Subcategory) {
        viewModelScope.launch { subcategoryDao.delete(subcategory) }
    }

    /**
     * Persists a new display order for the Categories screen. Only the [position]
     * field changes, so this has no effect on the frequency-ordered picker.
     */
    fun saveCategoryOrder(ordered: List<CategoryEntity>) {
        viewModelScope.launch {
            ordered.forEachIndexed { index, category ->
                if (category.position != index) categoryDao.update(category.copy(position = index))
            }
        }
    }
}
