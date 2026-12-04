package com.smartclothesline.esntendalapp.api

import android.content.Context
import android.content.SharedPreferences
import com.smartclothesline.esntendalapp.auth.KeyValueStore
import com.smartclothesline.esntendalapp.auth.KeystoreKeyProvider
import com.smartclothesline.esntendalapp.auth.TokenCipher
import com.smartclothesline.esntendalapp.auth.TokenRepository
import com.smartclothesline.esntendalapp.utils.AppLog

/**
 * App-wide access to the session token.
 *
 * The token is encrypted with a key held in the Android Keystore (see [TokenRepository]),
 * and the preferences file is additionally excluded from Android backups.
 */
object TokenManager {
    /**
     * Must stay in sync with res/xml/backup_rules.xml and res/xml/data_extraction_rules.xml,
     * which exclude "$PREFS_NAME.xml" from Android backups (checked by SecurityConfigTest).
     */
    const val PREFS_NAME = "smart_clothesline_prefs"

    @Volatile private var repository: TokenRepository? = null

    fun init(context: Context) {
        if (repository != null) return
        synchronized(this) {
            if (repository != null) return
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            repository = TokenRepository(
                store = SharedPreferencesStore(prefs),
                cipher = TokenCipher(KeystoreKeyProvider::getOrCreateKey),
                onError = { AppLog.e("TokenManager", it) },
            )
        }
    }

    fun saveToken(token: String) {
        repository?.save(token)
    }

    fun getToken(): String? = repository?.get()

    fun clearToken() {
        repository?.clear()
    }

    private class SharedPreferencesStore(private val prefs: SharedPreferences) : KeyValueStore {
        override fun get(key: String): String? = prefs.getString(key, null)
        override fun put(key: String, value: String) { prefs.edit().putString(key, value).apply() }
        override fun remove(key: String) { prefs.edit().remove(key).apply() }
    }
}
