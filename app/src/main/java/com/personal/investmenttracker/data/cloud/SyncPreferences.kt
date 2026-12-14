package com.personal.investmenttracker.data.cloud

import android.content.Context

class SyncPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var lastCloudUpdatedAtEpochMillis: Long
        get() = prefs.getLong(KEY_LAST_CLOUD_UPDATED, 0L)
        set(value) = prefs.edit().putLong(KEY_LAST_CLOUD_UPDATED, value).apply()

    var lastLocalPushUpdatedAtEpochMillis: Long
        get() = prefs.getLong(KEY_LAST_LOCAL_PUSH, 0L)
        set(value) = prefs.edit().putLong(KEY_LAST_LOCAL_PUSH, value).apply()

    fun clear() {
        prefs.edit().clear().apply()
    }

    companion object {
        private const val PREFS_NAME = "cloud_sync"
        private const val KEY_LAST_CLOUD_UPDATED = "last_cloud_updated"
        private const val KEY_LAST_LOCAL_PUSH = "last_local_push"
    }
}