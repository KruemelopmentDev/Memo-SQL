package de.kruemelopment.org.memo_sql.data.model

enum class SortOrder(val prefValue: String) {
    NEWEST_FIRST("1"),
    OLDEST_FIRST("2"),
    LONGEST_FIRST("3"),
    SHORTEST_FIRST("4"),
    ALPHA_ASC("5"),
    ALPHA_DESC("6");

    companion object {
        fun fromPrefValue(value: String?): SortOrder {
            return entries.firstOrNull { it.prefValue == value } ?: NEWEST_FIRST
        }
    }
}

enum class ThemeMode(val prefValue: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromPrefValue(value: String?): ThemeMode {
            return entries.firstOrNull { it.prefValue == value } ?: SYSTEM
        }
    }
}
