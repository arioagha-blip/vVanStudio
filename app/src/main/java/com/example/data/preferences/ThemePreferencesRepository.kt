package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.DashboardAppearance
import com.example.ui.theme.DashboardCornerStyle
import com.example.ui.theme.DashboardHeroStyle
import com.example.ui.theme.DashboardLayoutStyle
import com.example.ui.theme.DashboardThemePreset
import com.example.ui.theme.DashboardTypographyStyle
import com.example.util.ExportUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.themeDataStore: DataStore<Preferences> by preferencesDataStore(name = "kasku_theme_preferences")

class ThemePreferencesRepository(private val context: Context) {

    private val presetKey = stringPreferencesKey("dashboard_theme_preset")
    private val layoutStyleKey = stringPreferencesKey("dashboard_layout_style")
    private val heroStyleKey = stringPreferencesKey("dashboard_hero_style")
    private val typographyStyleKey = stringPreferencesKey("dashboard_typography_style")
    private val cornerStyleKey = stringPreferencesKey("dashboard_corner_style")
    private val darkModeKey = booleanPreferencesKey("dashboard_dark_mode")
    private val unlockedThemesKey = stringSetPreferencesKey("unlocked_dashboard_theme_ids")
    private val webMonitorBaseUrlKey = stringPreferencesKey("web_monitor_base_url")
    private val lastRewardedAdAtKey = longPreferencesKey("last_rewarded_ad_ms")
    private val onboardingTutorialDoneKey = booleanPreferencesKey("onboarding_tutorial_completed")

    private fun profilePhotoKey(uid: String) = stringPreferencesKey("profile_photo_${uid.trim()}")
    private fun profileNameKey(uid: String) = stringPreferencesKey("profile_name_${uid.trim()}")

    private val safePrefsFlow: Flow<Preferences> = context.themeDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }

    val dashboardAppearance: Flow<DashboardAppearance> = safePrefsFlow
        .map { prefs ->
            DashboardAppearance(
                colorPreset = DashboardThemePreset.fromId(prefs[presetKey]),
                layoutStyle = DashboardLayoutStyle.fromId(prefs[layoutStyleKey]),
                heroStyle = DashboardHeroStyle.fromId(prefs[heroStyleKey]),
                typographyStyle = DashboardTypographyStyle.fromId(prefs[typographyStyleKey]),
                cornerStyle = DashboardCornerStyle.fromId(prefs[cornerStyleKey]),
                isDarkMode = prefs[darkModeKey] ?: true
            )
        }

    val selectedThemePreset: Flow<DashboardThemePreset> = dashboardAppearance.map { it.colorPreset }

    val unlockedThemeIds: Flow<Set<String>> = safePrefsFlow
        .map {
            DashboardThemePreset.defaultUnlockedIds()
        }

    val webMonitorBaseUrl: Flow<String> = safePrefsFlow
        .map { prefs ->
            ExportUtils.normalizeWebMonitorBaseUrl(prefs[webMonitorBaseUrlKey].orEmpty())
        }

    val lastRewardedAdShownMs: Flow<Long> = safePrefsFlow
        .map { prefs -> prefs[lastRewardedAdAtKey] ?: 0L }

    /**
     * Emits Pair(isLoadedFromStorage, hasCompletedTutorial).
     */
    val onboardingTutorialState: Flow<Pair<Boolean, Boolean>> = safePrefsFlow
        .map { prefs ->
            true to (prefs[onboardingTutorialDoneKey] ?: false)
        }

    fun profilePhotoForUser(uid: String?): Flow<String?> = safePrefsFlow.map { prefs ->
        val safeUid = uid?.trim().orEmpty()
        if (safeUid.isEmpty()) null else prefs[profilePhotoKey(safeUid)]?.takeIf { it.isNotBlank() }
    }

    fun profileNameForUser(uid: String?): Flow<String?> = safePrefsFlow.map { prefs ->
        val safeUid = uid?.trim().orEmpty()
        if (safeUid.isEmpty()) null else prefs[profileNameKey(safeUid)]?.takeIf { it.isNotBlank() }
    }

    suspend fun markOnboardingTutorialCompleted() {
        context.themeDataStore.edit { prefs ->
            prefs[onboardingTutorialDoneKey] = true
        }
    }

    suspend fun saveLocalProfile(uid: String, displayName: String, photoBase64: String?) {
        val safeUid = uid.trim()
        if (safeUid.isEmpty()) return
        context.themeDataStore.edit { prefs ->
            val cleanName = displayName.trim().take(80)
            if (cleanName.isNotEmpty()) {
                prefs[profileNameKey(safeUid)] = cleanName
            }
            val cleanPhoto = photoBase64?.trim().orEmpty()
            if (cleanPhoto.isNotEmpty()) {
                prefs[profilePhotoKey(safeUid)] = cleanPhoto
            } else {
                prefs.remove(profilePhotoKey(safeUid))
            }
        }
    }

    suspend fun setAppearance(appearance: DashboardAppearance) {
        context.themeDataStore.edit { prefs ->
            prefs[presetKey] = appearance.colorPreset.id
            prefs[layoutStyleKey] = appearance.layoutStyle.id
            prefs[heroStyleKey] = appearance.heroStyle.id
            prefs[typographyStyleKey] = appearance.typographyStyle.id
            prefs[cornerStyleKey] = appearance.cornerStyle.id
            prefs[darkModeKey] = appearance.isDarkMode
        }
    }

    suspend fun setThemePreset(preset: DashboardThemePreset) {
        context.themeDataStore.edit { prefs ->
            prefs[presetKey] = preset.id
        }
    }

    suspend fun unlockThemePreset(preset: DashboardThemePreset) {
        context.themeDataStore.edit { prefs ->
            val current = prefs[unlockedThemesKey] ?: emptySet()
            prefs[unlockedThemesKey] = current + preset.id
            prefs[presetKey] = preset.id
        }
    }

    suspend fun setWebMonitorBaseUrl(rawUrl: String) {
        val normalized = ExportUtils.normalizeWebMonitorBaseUrl(rawUrl)
        context.themeDataStore.edit { prefs ->
            prefs[webMonitorBaseUrlKey] = normalized
        }
    }

    suspend fun recordRewardedAdShown(timestampMs: Long = System.currentTimeMillis()) {
        context.themeDataStore.edit { prefs ->
            prefs[lastRewardedAdAtKey] = timestampMs
        }
    }
}
