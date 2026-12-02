package com.aistudio.feslibrary.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.fesDataStore: DataStore<Preferences> by preferencesDataStore(name = "fes_preferences")

class PreferencesStore(private val context: Context) {

    private object Keys {
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val LANGUAGE = stringPreferencesKey("language")
        val ADMIN_PIN = stringPreferencesKey("admin_pin")
        val IS_SEEDED = booleanPreferencesKey("is_seeded_v1")
        val SYLLABUS_PROGRESS = stringPreferencesKey("syllabus_progress_json")
        val CGPA_ENTRIES = stringPreferencesKey("cgpa_entries_json")
        val COVER_DRAFT = stringPreferencesKey("cover_draft_json")
        val COVER_PROFILE = stringPreferencesKey("cover_profile_json")
        val NOTICE_BAR_SETTINGS = stringPreferencesKey("notice_bar_settings_json")
    }

    val isDarkMode: Flow<Boolean> = context.fesDataStore.data.map { it[Keys.DARK_MODE] ?: false }
    val language: Flow<String> = context.fesDataStore.data.map { it[Keys.LANGUAGE] ?: "en" }
    val adminPin: Flow<String> = context.fesDataStore.data.map { it[Keys.ADMIN_PIN] ?: "sustfes" }
    val syllabusProgressJson: Flow<String?> = context.fesDataStore.data.map { it[Keys.SYLLABUS_PROGRESS] }
    val cgpaEntriesJson: Flow<String?> = context.fesDataStore.data.map { it[Keys.CGPA_ENTRIES] }
    val coverDraftJson: Flow<String?> = context.fesDataStore.data.map { it[Keys.COVER_DRAFT] }
    val coverProfileJson: Flow<String?> = context.fesDataStore.data.map { it[Keys.COVER_PROFILE] }
    val noticeBarSettingsJson: Flow<String?> = context.fesDataStore.data.map { it[Keys.NOTICE_BAR_SETTINGS] }

    suspend fun isSeeded(): Boolean = context.fesDataStore.data.map { it[Keys.IS_SEEDED] ?: false }.first()

    suspend fun setSeeded(value: Boolean) {
        context.fesDataStore.edit { it[Keys.IS_SEEDED] = value }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.fesDataStore.edit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun setLanguage(lang: String) {
        context.fesDataStore.edit { it[Keys.LANGUAGE] = lang }
    }

    suspend fun setAdminPin(pin: String) {
        context.fesDataStore.edit { it[Keys.ADMIN_PIN] = pin }
    }

    suspend fun verifyAdminPin(input: String): Boolean {
        val stored = adminPin.first()
        return input.trim() == stored
    }

    suspend fun saveSyllabusProgressJson(json: String) {
        context.fesDataStore.edit { it[Keys.SYLLABUS_PROGRESS] = json }
    }

    suspend fun saveCgpaEntriesJson(json: String) {
        context.fesDataStore.edit { it[Keys.CGPA_ENTRIES] = json }
    }

    suspend fun saveCoverDraftJson(json: String) {
        context.fesDataStore.edit { it[Keys.COVER_DRAFT] = json }
    }

    suspend fun saveCoverProfileJson(json: String) {
        context.fesDataStore.edit { it[Keys.COVER_PROFILE] = json }
    }

    suspend fun saveNoticeBarSettingsJson(json: String) {
        context.fesDataStore.edit { it[Keys.NOTICE_BAR_SETTINGS] = json }
    }
}
