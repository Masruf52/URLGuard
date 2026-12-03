package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "urlguard_prefs")

data class SecuritySettings(
  val hasCompletedOnboarding: Boolean = false,
  val protectionActive: Boolean = true,
  val blockDangerousByDefault: Boolean = true,
  val followRedirects: Boolean = true,
  val shareIntentInspection: Boolean = true,
)

class UserPreferencesRepository(private val context: Context) {
  private object Keys {
    val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    val PROTECTION_ACTIVE = booleanPreferencesKey("protection_active")
    val BLOCK_DANGEROUS = booleanPreferencesKey("block_dangerous")
    val FOLLOW_REDIRECTS = booleanPreferencesKey("follow_redirects")
    val SHARE_INTENT = booleanPreferencesKey("share_intent")
  }

  val settingsFlow: Flow<SecuritySettings> =
    context.dataStore.data.map { prefs ->
      SecuritySettings(
        hasCompletedOnboarding = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
        protectionActive = prefs[Keys.PROTECTION_ACTIVE] ?: true,
        blockDangerousByDefault = prefs[Keys.BLOCK_DANGEROUS] ?: true,
        followRedirects = prefs[Keys.FOLLOW_REDIRECTS] ?: true,
        shareIntentInspection = prefs[Keys.SHARE_INTENT] ?: true,
      )
    }

  suspend fun setOnboardingCompleted(completed: Boolean) {
    context.dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
  }

  suspend fun setProtectionActive(enabled: Boolean) {
    context.dataStore.edit { it[Keys.PROTECTION_ACTIVE] = enabled }
  }

  suspend fun setBlockDangerousByDefault(enabled: Boolean) {
    context.dataStore.edit { it[Keys.BLOCK_DANGEROUS] = enabled }
  }

  suspend fun setFollowRedirects(enabled: Boolean) {
    context.dataStore.edit { it[Keys.FOLLOW_REDIRECTS] = enabled }
  }

  suspend fun setShareIntentInspection(enabled: Boolean) {
    context.dataStore.edit { it[Keys.SHARE_INTENT] = enabled }
  }
}
