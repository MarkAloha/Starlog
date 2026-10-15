package com.example.caloriecounting.data

import android.content.SharedPreferences
import kotlinx.coroutines.sync.Mutex

internal val diaryWriteMutex = Mutex()

object FatSecretHistory {
    private const val IMPORTED = "fatsecret_imported"

    fun importIfNeeded(prefs: SharedPreferences) {
        if (prefs.getBoolean(IMPORTED, false)) return
        prefs.edit().putBoolean(IMPORTED, true).commit()
    }

    fun markImported(prefs: SharedPreferences) {
        prefs.edit().putBoolean(IMPORTED, true).commit()
    }
}
