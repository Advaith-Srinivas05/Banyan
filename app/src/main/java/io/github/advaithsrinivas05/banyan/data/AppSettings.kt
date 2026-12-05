package io.github.advaithsrinivas05.banyan.data

import android.content.Context
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

enum class ThemeMode(val label: String) { SYSTEM("Follow system"), LIGHT("Light"), DARK("Dark") }

/** Small app preferences that live outside the database. */
@Singleton
class AppSettings
@Inject
constructor(@ApplicationContext context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val theme = MutableStateFlow(ThemeMode.entries.firstOrNull { it.name == prefs.getString(THEME, null) } ?: ThemeMode.SYSTEM)

    val themeMode: StateFlow<ThemeMode> = theme

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit { putString(THEME, mode.name) }
        theme.value = mode
    }

    private companion object {
        const val THEME = "theme"
    }
}
