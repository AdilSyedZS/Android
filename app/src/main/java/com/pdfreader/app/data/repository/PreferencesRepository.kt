package com.pdfreader.app.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.pdfreader.app.data.model.Bookmark
import com.pdfreader.app.data.model.RecentFile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "pdf_reader_prefs")

class PreferencesRepository(private val context: Context) {

    private val gson = Gson()

    companion object {
        private val DARK_MODE_KEY = booleanPreferencesKey("dark_mode")
        private val RECENT_FILES_KEY = stringPreferencesKey("recent_files")
        private val BOOKMARKS_KEY = stringPreferencesKey("bookmarks")
        private val SCROLL_ORIENTATION_KEY = booleanPreferencesKey("horizontal_scroll")
    }

    val isDarkMode: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[DARK_MODE_KEY] ?: false
    }

    val isHorizontalScroll: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[SCROLL_ORIENTATION_KEY] ?: false
    }

    val recentFiles: Flow<List<RecentFile>> = context.dataStore.data.map { prefs ->
        val json = prefs[RECENT_FILES_KEY] ?: "[]"
        try {
            val type = object : TypeToken<List<RecentFile>>() {}.type
            gson.fromJson(json, type)
        } catch (e: Exception) {
            emptyList()
        }
    }

    val bookmarks: Flow<List<Bookmark>> = context.dataStore.data.map { prefs ->
        val json = prefs[BOOKMARKS_KEY] ?: "[]"
        try {
            val type = object : TypeToken<List<Bookmark>>() {}.type
            gson.fromJson(json, type)
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[DARK_MODE_KEY] = enabled
        }
    }

    suspend fun setHorizontalScroll(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[SCROLL_ORIENTATION_KEY] = enabled
        }
    }

    suspend fun addRecentFile(file: RecentFile) {
        context.dataStore.edit { prefs ->
            val json = prefs[RECENT_FILES_KEY] ?: "[]"
            val type = object : TypeToken<MutableList<RecentFile>>() {}.type
            val files: MutableList<RecentFile> = try {
                gson.fromJson(json, type)
            } catch (e: Exception) {
                mutableListOf()
            }

            files.removeAll { it.uri == file.uri }
            files.add(0, file)

            if (files.size > 50) {
                files.subList(50, files.size).clear()
            }

            prefs[RECENT_FILES_KEY] = gson.toJson(files)
        }
    }

    suspend fun removeRecentFile(uri: String) {
        context.dataStore.edit { prefs ->
            val json = prefs[RECENT_FILES_KEY] ?: "[]"
            val type = object : TypeToken<MutableList<RecentFile>>() {}.type
            val files: MutableList<RecentFile> = try {
                gson.fromJson(json, type)
            } catch (e: Exception) {
                mutableListOf()
            }

            files.removeAll { it.uri == uri }
            prefs[RECENT_FILES_KEY] = gson.toJson(files)
        }
    }

    suspend fun clearRecentFiles() {
        context.dataStore.edit { prefs ->
            prefs[RECENT_FILES_KEY] = "[]"
        }
    }

    suspend fun addBookmark(bookmark: Bookmark) {
        context.dataStore.edit { prefs ->
            val json = prefs[BOOKMARKS_KEY] ?: "[]"
            val type = object : TypeToken<MutableList<Bookmark>>() {}.type
            val bookmarks: MutableList<Bookmark> = try {
                gson.fromJson(json, type)
            } catch (e: Exception) {
                mutableListOf()
            }

            bookmarks.removeAll { it.id == bookmark.id }
            bookmarks.add(0, bookmark)
            prefs[BOOKMARKS_KEY] = gson.toJson(bookmarks)
        }
    }

    suspend fun removeBookmark(bookmarkId: String) {
        context.dataStore.edit { prefs ->
            val json = prefs[BOOKMARKS_KEY] ?: "[]"
            val type = object : TypeToken<MutableList<Bookmark>>() {}.type
            val bookmarks: MutableList<Bookmark> = try {
                gson.fromJson(json, type)
            } catch (e: Exception) {
                mutableListOf()
            }

            bookmarks.removeAll { it.id == bookmarkId }
            prefs[BOOKMARKS_KEY] = gson.toJson(bookmarks)
        }
    }

    suspend fun getBookmarksForDocument(documentUri: String): List<Bookmark> {
        var result = emptyList<Bookmark>()
        context.dataStore.edit { prefs ->
            val json = prefs[BOOKMARKS_KEY] ?: "[]"
            val type = object : TypeToken<List<Bookmark>>() {}.type
            val allBookmarks: List<Bookmark> = try {
                gson.fromJson(json, type)
            } catch (e: Exception) {
                emptyList()
            }
            result = allBookmarks.filter { it.documentUri == documentUri }
        }
        return result
    }
}
