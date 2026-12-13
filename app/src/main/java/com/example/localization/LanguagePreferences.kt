package com.example.localization

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.languageDataStore by preferencesDataStore(name = "simon_wallet_prefs")

class LanguagePreferences(private val context: Context) {
    private val keyLang = stringPreferencesKey("app_language")

    val languageFlow: Flow<String> = context.languageDataStore.data.map { prefs ->
        val saved = prefs[keyLang] ?: "ar"
        if (saved == "en") "en" else "ar"
    }

    suspend fun setLanguage(lang: String) {
        val normalized = if (lang == "en") "en" else "ar"
        context.languageDataStore.edit { prefs ->
            prefs[keyLang] = normalized
        }
    }
}
