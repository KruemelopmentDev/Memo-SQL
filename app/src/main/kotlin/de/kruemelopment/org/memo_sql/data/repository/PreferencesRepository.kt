package de.kruemelopment.org.memo_sql.data.repository

import android.content.Context
import android.content.SharedPreferences
import de.kruemelopment.org.memo_sql.data.model.AppSettings
import de.kruemelopment.org.memo_sql.data.model.SortOrder
import de.kruemelopment.org.memo_sql.data.model.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class PreferencesRepository(context: Context) {
    private val appContext = context.applicationContext

    // Matches PreferenceManager.getDefaultSharedPreferences(context)
    private val defaultPrefs: SharedPreferences =
        appContext.getSharedPreferences("${appContext.packageName}_preferences", Context.MODE_PRIVATE)
    private val startPrefs: SharedPreferences =
        appContext.getSharedPreferences("Start", Context.MODE_PRIVATE)
    private val singleWidgetPrefs: SharedPreferences =
        appContext.getSharedPreferences("Widget", Context.MODE_PRIVATE)
    private val listWidgetPrefs: SharedPreferences =
        appContext.getSharedPreferences("WidgetListe", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(readSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private val _widgetConfigVersion = MutableStateFlow(0)
    val widgetConfigVersion: StateFlow<Int> = _widgetConfigVersion.asStateFlow()

    private fun readSettings(): AppSettings {
        val legacyNight = defaultPrefs.getBoolean(KEY_LEGACY_NIGHT, false)
        val savedTheme = defaultPrefs.getString(KEY_THEME_MODE, null)
        val themeMode = if (savedTheme != null) {
            ThemeMode.fromPrefValue(savedTheme)
        } else if (legacyNight) {
            ThemeMode.DARK
        } else {
            ThemeMode.SYSTEM
        }
        return AppSettings(
            appSortOrder = SortOrder.fromPrefValue(defaultPrefs.getString(KEY_APP_ORDER, "1")),
            widgetSortOrder = SortOrder.fromPrefValue(defaultPrefs.getString(KEY_WIDGET_ORDER, "1")),
            showFab = defaultPrefs.getBoolean(KEY_FAB_SHOW, true),
            themeMode = themeMode,
            dynamicColor = defaultPrefs.getBoolean(KEY_DYNAMIC_COLOR, false),
            useBiometrics = defaultPrefs.getBoolean(KEY_BIOMETRICS, false),
            unlockAllWithBiometrics = defaultPrefs.getBoolean(KEY_UNLOCK_ALL, false),
            relockOnBackground = defaultPrefs.getBoolean(KEY_RELOCK_ON_BACKGROUND, false),
            agbsAccepted = startPrefs.getBoolean(KEY_AGBS, false)
        )
    }

    private fun refresh() {
        _settings.value = readSettings()
    }

    fun setAppSortOrder(order: SortOrder) {
        defaultPrefs.edit().putString(KEY_APP_ORDER, order.prefValue).apply()
        refresh()
    }

    fun setWidgetSortOrder(order: SortOrder) {
        defaultPrefs.edit().putString(KEY_WIDGET_ORDER, order.prefValue).apply()
        refresh()
    }

    fun setShowFab(show: Boolean) {
        defaultPrefs.edit().putBoolean(KEY_FAB_SHOW, show).apply()
        refresh()
    }

    fun setThemeMode(mode: ThemeMode) {
        defaultPrefs.edit().putString(KEY_THEME_MODE, mode.prefValue).apply()
        refresh()
    }

    fun setDynamicColor(enabled: Boolean) {
        defaultPrefs.edit().putBoolean(KEY_DYNAMIC_COLOR, enabled).apply()
        refresh()
    }

    fun setUseBiometrics(enabled: Boolean) {
        defaultPrefs.edit().apply {
            putBoolean(KEY_BIOMETRICS, enabled)
            if (!enabled) putBoolean(KEY_UNLOCK_ALL, false)
        }.apply()
        refresh()
    }

    fun setUnlockAllWithBiometrics(enabled: Boolean) {
        defaultPrefs.edit().putBoolean(KEY_UNLOCK_ALL, enabled).apply()
        refresh()
    }

    fun setRelockOnBackground(enabled: Boolean) {
        defaultPrefs.edit().putBoolean(KEY_RELOCK_ON_BACKGROUND, enabled).apply()
        refresh()
    }

    fun setAgbsAccepted(accepted: Boolean) {
        startPrefs.edit().putBoolean(KEY_AGBS, accepted).apply()
        refresh()
    }

    // Widget preferences (preserving legacy keys)
    fun getSingleWidgetMemoId(appWidgetId: Int): Long? {
        return singleWidgetPrefs.getString("single$appWidgetId", "")?.toLongOrNull()
    }

    fun setSingleWidgetMemoId(appWidgetId: Int, memoId: Long) {
        singleWidgetPrefs.edit().putString("single$appWidgetId", memoId.toString()).commit()
        _widgetConfigVersion.value++
    }

    fun clearSingleWidget(appWidgetId: Int) {
        singleWidgetPrefs.edit().remove("single$appWidgetId").apply()
        _widgetConfigVersion.value++
    }

    fun getListWidgetFilterRaw(appWidgetId: Int): String {
        return listWidgetPrefs.getString("single$appWidgetId", "ALL§%21/") ?: "ALL§%21/"
    }

    fun setListWidgetFilterRaw(appWidgetId: Int, rawTokens: String) {
        listWidgetPrefs.edit().putString("single$appWidgetId", rawTokens).commit()
        _widgetConfigVersion.value++
    }

    fun clearListWidget(appWidgetId: Int) {
        listWidgetPrefs.edit().remove("single$appWidgetId").apply()
        _widgetConfigVersion.value++
    }

    companion object {
        private const val KEY_APP_ORDER = "order"
        private const val KEY_WIDGET_ORDER = "orderwidget"
        private const val KEY_FAB_SHOW = "fabshow"
        private const val KEY_LEGACY_NIGHT = "nightmode"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_DYNAMIC_COLOR = "dynamic_color"
        private const val KEY_BIOMETRICS = "fingerprint"
        private const val KEY_UNLOCK_ALL = "allwithfinger"
        private const val KEY_RELOCK_ON_BACKGROUND = "devicelock"
        private const val KEY_AGBS = "agbs"
    }
}
