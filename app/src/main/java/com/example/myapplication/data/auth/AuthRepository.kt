package com.example.myapplication.data.auth

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.myapplication.model.UserSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

val Context.authDataStore: DataStore<Preferences> by preferencesDataStore(name = "aura_frame_auth")

interface AuthDataSource {
    val sessionFlow: Flow<UserSession>
    suspend fun signInWithGoogle(email: String)
    suspend fun signInDemo()
    suspend fun signOut()
}

class DataStoreAuthRepository(
    private val dataStore: DataStore<Preferences>,
) : AuthDataSource {

    override val sessionFlow: Flow<UserSession> = dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { prefs ->
            val signedIn = prefs[KEY_IS_SIGNED_IN] ?: false
            if (!signedIn) {
                UserSession.SignedOut
            } else {
                val isDemo = prefs[KEY_IS_DEMO] ?: false
                val email = prefs[KEY_EMAIL].orEmpty()
                val displayName = prefs[KEY_DISPLAY_NAME].orEmpty().ifBlank {
                    if (isDemo) "Guest Gallery" else email.substringBefore('@').ifBlank { "Google User" }
                }
                UserSession.SignedIn(
                    email = email,
                    displayName = displayName,
                    isDemo = isDemo,
                )
            }
        }

    override suspend fun signInWithGoogle(email: String) {
        val cleanEmail = email.trim()
        if (cleanEmail.isEmpty()) return
        val derivedName = cleanEmail.substringBefore('@').ifBlank { cleanEmail }
        dataStore.edit { prefs ->
            prefs[KEY_IS_SIGNED_IN] = true
            prefs[KEY_IS_DEMO] = false
            prefs[KEY_EMAIL] = cleanEmail
            prefs[KEY_DISPLAY_NAME] = derivedName
        }
    }

    override suspend fun signInDemo() {
        dataStore.edit { prefs ->
            prefs[KEY_IS_SIGNED_IN] = true
            prefs[KEY_IS_DEMO] = true
            prefs[KEY_EMAIL] = "demo@local.device"
            prefs[KEY_DISPLAY_NAME] = "Demo Mode"
        }
    }

    override suspend fun signOut() {
        dataStore.edit { prefs ->
            prefs[KEY_IS_SIGNED_IN] = false
            prefs[KEY_IS_DEMO] = false
            prefs.remove(KEY_EMAIL)
            prefs.remove(KEY_DISPLAY_NAME)
        }
    }

    private companion object {
        val KEY_IS_SIGNED_IN = booleanPreferencesKey("is_signed_in")
        val KEY_IS_DEMO = booleanPreferencesKey("is_demo")
        val KEY_EMAIL = stringPreferencesKey("account_email")
        val KEY_DISPLAY_NAME = stringPreferencesKey("display_name")
    }
}
