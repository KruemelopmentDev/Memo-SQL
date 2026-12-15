package de.kruemelopment.org.memo_sql.data.model

data class AppSettings(
    val appSortOrder: SortOrder = SortOrder.NEWEST_FIRST,
    val widgetSortOrder: SortOrder = SortOrder.NEWEST_FIRST,
    val showFab: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = false,
    val useBiometrics: Boolean = false,
    val unlockAllWithBiometrics: Boolean = false,
    val relockOnBackground: Boolean = false,
    val agbsAccepted: Boolean = false
)
