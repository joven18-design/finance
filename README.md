# Spend

A minimalist, offline Android app for organizing how you spend. Native
Kotlin + Jetpack Compose, Material 3, with a local Room database — nothing
leaves your phone.

## Design goal

Logging an expense should never feel like a chore. The whole flow is:

1. Tap **Add**
2. Type an amount (a big borderless field, decimal keypad)
3. Tap **one** category chip
4. (Optional) add a note
5. **Save**

## Features

- **Dashboard** — month-to-date total, a per-category breakdown bar, and
  expenses grouped by day.
- **Month filter** — the ‹ June › control in the summary card moves between
  months; defaults to the current month (you can't go past it).
- **Edit / delete entries** — tap any expense to edit it (or delete from the
  editor); swipe a row left to delete quickly.
- **Custom categories** — the **Categories** screen (top-right) lets you add,
  rename, recolor, re-emoji, and delete categories. Edits apply everywhere;
  the last remaining category can't be deleted, and expenses whose category was
  deleted fall back to a neutral "Other".
- **Smart picker order** — in the add/edit sheet, category chips are ordered by
  how often you've picked them (most-used first), so your common ones are first.
- **Sub-categories** — an optional free-text field (e.g. "Lunch" under Food),
  scoped to the chosen category. Predefined sub-categories can be set per
  category on the Categories screen, and past values you've typed surface as
  suggestion chips. Shown on the row as "Food · Lunch".
- **Advanced editing** — a collapsible section in the add/edit sheet for
  changing the transaction date (today or earlier).

## Tech

| Layer      | Choice                                             |
|------------|----------------------------------------------------|
| Language   | Kotlin 2.0                                          |
| UI         | Jetpack Compose + Material 3 (light theme)          |
| Storage    | Room (SQLite), amounts stored as integer cents      |
| State      | `ViewModel` + `StateFlow`, reactive `Flow` from DAO |
| Min SDK    | 26 (Android 8.0)                                     |
| Target SDK | 35                                                  |

## Project layout

```
app/src/main/java/com/rj/finance/
├── MainActivity.kt                # hosts Compose; Home <-> Categories routing
├── data/
│   ├── CategoryEntity.kt          # @Entity, user-customizable category
│   ├── DefaultCategories.kt       # starter set seeded on first run
│   ├── Expense.kt                 # @Entity; amount in cents, categoryId FK
│   ├── ExpenseDao.kt              # observeAll / insert / update / delete
│   ├── CategoryDao.kt             # observeAll / insert / update / delete
│   └── AppDatabase.kt             # Room db (v2), seeds defaults onCreate
├── ui/
│   ├── ExpenseViewModel.kt        # expenses, categories, frequency-ordered picker
│   ├── theme/Theme.kt             # light Material 3 color scheme + type
│   └── screens/
│       ├── HomeScreen.kt          # summary, month filter, breakdown, list
│       ├── AddExpenseSheet.kt     # add/edit bottom sheet
│       └── ManageCategoriesScreen.kt  # category list + editor sheet
└── util/Format.kt                 # money + date/month formatting
```

> Categories live in the database (not a hardcoded enum), which is what makes
> them customizable. The schema is at **version 3**. The v2→v3 step (optional
> `subcategory` column + `subcategories` table) ships as a real `Migration`, so
> upgrading preserves your data. `fallbackToDestructiveMigration` remains only
> as a backstop for unversioned/older paths.

## Build & run

The Android SDK location is read from `local.properties` (`sdk.dir`).

```bash
# Build a debug APK
./gradlew assembleDebug
# -> app/build/outputs/apk/debug/app-debug.apk

# Install onto a running device/emulator
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Or just open the folder in Android Studio and hit Run.

## Ideas for later

- Simple budget per category with a progress nudge
- Export to CSV
- Dark / OLED theme variant
- Drag to reorder categories
- Search / filter expenses by text or category
