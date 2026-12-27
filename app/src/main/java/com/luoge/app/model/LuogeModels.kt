package com.luoge.app.model

enum class Quadrant(
    val id: Int,
    val label: String,
    val compactLabel: String,
) {
    ImportantUrgent(0, "重要且紧急", "重要紧急"),
    ImportantNotUrgent(1, "重要不紧急", "重要不急"),
    UrgentNotImportant(2, "紧急不重要", "紧急不重要"),
    Neither(3, "不重要不紧急", "不急不重要");

    companion object {
        fun fromId(id: Int): Quadrant = entries.firstOrNull { it.id == id } ?: ImportantUrgent
    }
}

enum class UndoKind {
    QuadrantArchive,
    QuadrantDelete,
    DailyArchive,
    DailyDelete,
    ArchivedBinDelete,
}

sealed interface TaskDestination {
    data class Quadrant(val quadrant: com.luoge.app.model.Quadrant) : TaskDestination

    data object Today : TaskDestination
}
