package cool.sink.mobile.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import cool.sink.mobile.ui.theme.ThemePalette
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.sinkDataStore: DataStore<Preferences> by preferencesDataStore(name = "sink_settings")

enum class ThemeMode { SYSTEM, LIGHT, DARK }

val SUPPORTED_PAGE_SIZES = listOf(20, 30, 50)
val SUPPORTED_REALTIME_INTERVALS = listOf(5, 10, 30, 60)

data class Settings(
    val baseUrl: String = "",
    val token: String = "",
    val email: String = "",
    val authMethod: String = "",
    val accessEnabled: Boolean = false,
    val isAdmin: Boolean = false,
    val defaultDisableOg: Boolean = false,
    val defaultRedirectWithQuery: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    val themePalette: ThemePalette = ThemePalette.SINK_GREEN,
    val openLinksInAppBrowser: Boolean = true,
    val linksPageSize: Int = 20,
    val realtimeRefreshSeconds: Int = 10,
    val showFavicons: Boolean = true,
) {
    val isConnected: Boolean get() = baseUrl.isNotBlank() && token.isNotBlank()
    val showOwnerControls: Boolean get() = accessEnabled && isAdmin
}

/** Small persistent store for the instance credentials and UI preferences. */
class SettingsStore(context: Context) {
    private val dataStore = context.applicationContext.sinkDataStore

    val settings: Flow<Settings> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { preferences ->
            val storedPageSize = preferences[Keys.LINKS_PAGE_SIZE]
            val storedInterval = preferences[Keys.REALTIME_REFRESH_SECONDS]
            Settings(
                baseUrl = preferences[Keys.BASE_URL].orEmpty(),
                token = preferences[Keys.TOKEN].orEmpty(),
                email = preferences[Keys.EMAIL].orEmpty(),
                authMethod = preferences[Keys.AUTH_METHOD].orEmpty(),
                accessEnabled = preferences[Keys.ACCESS_ENABLED] ?: false,
                isAdmin = preferences[Keys.IS_ADMIN] ?: false,
                defaultDisableOg = preferences[Keys.DEFAULT_DISABLE_OG] ?: false,
                defaultRedirectWithQuery = preferences[Keys.DEFAULT_REDIRECT_WITH_QUERY] ?: false,
                themeMode = preferences[Keys.THEME_MODE]
                    ?.let { stored -> ThemeMode.entries.firstOrNull { it.name == stored } }
                    ?: ThemeMode.SYSTEM,
                dynamicColor = preferences[Keys.DYNAMIC_COLOR] ?: true,
                themePalette = preferences[Keys.THEME_PALETTE]
                    ?.let { stored -> ThemePalette.entries.firstOrNull { it.name == stored } }
                    ?: ThemePalette.SINK_GREEN,
                openLinksInAppBrowser = preferences[Keys.OPEN_IN_APP_BROWSER] ?: true,
                linksPageSize = storedPageSize?.takeIf { it in SUPPORTED_PAGE_SIZES } ?: 20,
                realtimeRefreshSeconds = storedInterval?.takeIf { it in SUPPORTED_REALTIME_INTERVALS } ?: 10,
                showFavicons = preferences[Keys.SHOW_FAVICONS] ?: true,
            )
        }

    suspend fun current(): Settings = settings.first()

    suspend fun saveConnection(
        baseUrl: String,
        token: String,
        email: String,
        authMethod: String,
        accessEnabled: Boolean = false,
        isAdmin: Boolean = false,
        defaultDisableOg: Boolean = false,
        defaultRedirectWithQuery: Boolean = false,
    ) {
        dataStore.edit { preferences ->
            preferences[Keys.BASE_URL] = baseUrl
            preferences[Keys.TOKEN] = token
            preferences[Keys.EMAIL] = email
            preferences[Keys.AUTH_METHOD] = authMethod
            preferences[Keys.ACCESS_ENABLED] = accessEnabled
            preferences[Keys.IS_ADMIN] = isAdmin
            preferences[Keys.DEFAULT_DISABLE_OG] = defaultDisableOg
            preferences[Keys.DEFAULT_REDIRECT_WITH_QUERY] = defaultRedirectWithQuery
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        dataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    suspend fun setThemePalette(palette: ThemePalette) {
        dataStore.edit {
            it[Keys.THEME_PALETTE] = palette.name
            it[Keys.DYNAMIC_COLOR] = false
        }
    }

    suspend fun setOpenLinksInAppBrowser(enabled: Boolean) {
        dataStore.edit { it[Keys.OPEN_IN_APP_BROWSER] = enabled }
    }

    suspend fun setLinksPageSize(pageSize: Int) {
        val valid = pageSize.takeIf { it in SUPPORTED_PAGE_SIZES } ?: 20
        dataStore.edit { it[Keys.LINKS_PAGE_SIZE] = valid }
    }

    suspend fun setRealtimeRefreshSeconds(seconds: Int) {
        val valid = seconds.takeIf { it in SUPPORTED_REALTIME_INTERVALS } ?: 10
        dataStore.edit { it[Keys.REALTIME_REFRESH_SECONDS] = valid }
    }

    suspend fun setShowFavicons(enabled: Boolean) {
        dataStore.edit { it[Keys.SHOW_FAVICONS] = enabled }
    }

    suspend fun clearConnection() {
        dataStore.edit { preferences ->
            preferences.remove(Keys.BASE_URL)
            preferences.remove(Keys.TOKEN)
            preferences.remove(Keys.EMAIL)
            preferences.remove(Keys.AUTH_METHOD)
            preferences.remove(Keys.ACCESS_ENABLED)
            preferences.remove(Keys.IS_ADMIN)
            preferences.remove(Keys.DEFAULT_DISABLE_OG)
            preferences.remove(Keys.DEFAULT_REDIRECT_WITH_QUERY)
        }
    }

    private object Keys {
        val BASE_URL = stringPreferencesKey("base_url")
        val TOKEN = stringPreferencesKey("token")
        val EMAIL = stringPreferencesKey("email")
        val AUTH_METHOD = stringPreferencesKey("auth_method")
        val ACCESS_ENABLED = booleanPreferencesKey("access_enabled")
        val IS_ADMIN = booleanPreferencesKey("is_admin")
        val DEFAULT_DISABLE_OG = booleanPreferencesKey("default_disable_og")
        val DEFAULT_REDIRECT_WITH_QUERY = booleanPreferencesKey("default_redirect_with_query")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val THEME_PALETTE = stringPreferencesKey("theme_palette")
        val OPEN_IN_APP_BROWSER = booleanPreferencesKey("open_in_app_browser")
        val LINKS_PAGE_SIZE = intPreferencesKey("links_page_size")
        val REALTIME_REFRESH_SECONDS = intPreferencesKey("realtime_refresh_seconds")
        val SHOW_FAVICONS = booleanPreferencesKey("show_favicons")
    }
}
