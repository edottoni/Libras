package br.com.estudos.app.ui.settings

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

enum class ThemeMode(val label: String) {
    AUTO("Automático"),
    LIGHT("Claro"),
    DARK("Escuro")
}

/** Preferências do aparelho (animações extras e tema). Ficam só no celular. */
object LibSettings {
    private const val FILE = "lib_settings"
    private const val KEY_ANIMATIONS = "extra_animations"
    private const val KEY_THEME = "theme_mode"
    private var prefs: SharedPreferences? = null

    var extraAnimations by mutableStateOf(true)
        private set
    var themeMode by mutableStateOf(ThemeMode.AUTO)
        private set

    fun init(context: Context) {
        if (prefs != null) return
        val p = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        prefs = p
        extraAnimations = p.getBoolean(KEY_ANIMATIONS, true)
        themeMode = ThemeMode.values().firstOrNull { it.name == p.getString(KEY_THEME, ThemeMode.AUTO.name) } ?: ThemeMode.AUTO
    }

    fun updateExtraAnimations(value: Boolean) {
        extraAnimations = value
        prefs?.edit()?.putBoolean(KEY_ANIMATIONS, value)?.apply()
    }

    fun updateThemeMode(mode: ThemeMode) {
        themeMode = mode
        prefs?.edit()?.putString(KEY_THEME, mode.name)?.apply()
    }
}
