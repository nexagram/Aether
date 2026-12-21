package com.example.engine

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.BrowserSettings
import com.example.data.model.DohProvider
import com.example.data.model.LocalVaultEntry
import com.example.data.model.SearchEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.aetherDataStore: DataStore<Preferences> by preferencesDataStore(name = "aether_settings")

class AetherPreferences(private val context: Context) {

    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val ONE_HANDED = booleanPreferencesKey("one_handed_mode")
        val VERTICAL_TABS = booleanPreferencesKey("vertical_tabs")
        val TV_MODE = booleanPreferencesKey("tv_mode")
        val CLEAN_STREAM = booleanPreferencesKey("clean_stream")
        val AD_BLOCK = booleanPreferencesKey("ad_block_enabled")
        val HTTPS_ONLY = booleanPreferencesKey("https_only")
        val FINGERPRINT_SHIELD = booleanPreferencesKey("fingerprint_shield")
        val MEMORY_SAVER = booleanPreferencesKey("memory_saver")
        val ENERGY_SAVER = booleanPreferencesKey("energy_saver")
        val DOH_PROVIDER = stringPreferencesKey("doh_provider")
        val SEARCH_ENGINE = stringPreferencesKey("search_engine")
        val LOCAL_VAULT_JSON = stringPreferencesKey("local_vault_json")
        val DISABLED_EXT_IDS = stringPreferencesKey("disabled_ext_ids")
        val ENABLED_EXT_IDS = stringPreferencesKey("enabled_ext_ids")
    }

    val settingsFlow: Flow<BrowserSettings> = context.aetherDataStore.data.map { prefs ->
        BrowserSettings(
            darkTheme = prefs[Keys.DARK_THEME] ?: true,
            oneHandedMode = prefs[Keys.ONE_HANDED] ?: true,
            verticalTabs = prefs[Keys.VERTICAL_TABS] ?: true,
            tvMode = prefs[Keys.TV_MODE] ?: false,
            kioskMode = false,
            cleanStreamEnabled = prefs[Keys.CLEAN_STREAM] ?: true,
            adBlockEnabled = prefs[Keys.AD_BLOCK] ?: true,
            httpsOnly = prefs[Keys.HTTPS_ONLY] ?: true,
            fingerprintShield = prefs[Keys.FINGERPRINT_SHIELD] ?: true,
            memorySaver = prefs[Keys.MEMORY_SAVER] ?: true,
            energySaver = prefs[Keys.ENERGY_SAVER] ?: false,
            dohProvider = enumValues<DohProvider>().firstOrNull { it.name == prefs[Keys.DOH_PROVIDER] }
                ?: DohProvider.CLOUDFLARE,
            searchEngine = enumValues<SearchEngine>().firstOrNull { it.name == prefs[Keys.SEARCH_ENGINE] }
                ?: SearchEngine.DUCKDUCKGO,
        )
    }

    suspend fun saveSettings(settings: BrowserSettings) {
        context.aetherDataStore.edit { prefs ->
            prefs[Keys.DARK_THEME] = settings.darkTheme
            prefs[Keys.ONE_HANDED] = settings.oneHandedMode
            prefs[Keys.VERTICAL_TABS] = settings.verticalTabs
            prefs[Keys.TV_MODE] = settings.tvMode
            prefs[Keys.CLEAN_STREAM] = settings.cleanStreamEnabled
            prefs[Keys.AD_BLOCK] = settings.adBlockEnabled
            prefs[Keys.HTTPS_ONLY] = settings.httpsOnly
            prefs[Keys.FINGERPRINT_SHIELD] = settings.fingerprintShield
            prefs[Keys.MEMORY_SAVER] = settings.memorySaver
            prefs[Keys.ENERGY_SAVER] = settings.energySaver
            prefs[Keys.DOH_PROVIDER] = settings.dohProvider.name
            prefs[Keys.SEARCH_ENGINE] = settings.searchEngine.name
        }
    }

    suspend fun loadLocalVault(): List<LocalVaultEntry> {
        val raw = context.aetherDataStore.data.first()[Keys.LOCAL_VAULT_JSON].orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                LocalVaultEntry(
                    id = obj.getString("id"),
                    title = obj.getString("title"),
                    domain = obj.getString("domain"),
                    username = obj.optString("username", ""),
                    ciphertext = obj.getString("ciphertext"),
                    iv = obj.getString("iv"),
                    strengthScore = obj.optInt("strengthScore", 50),
                    updatedAtMs = obj.optLong("updatedAtMs", System.currentTimeMillis()),
                    syncedToCloud = obj.optBoolean("syncedToCloud", false),
                )
            }
        }.getOrDefault(emptyList())
    }

    suspend fun saveLocalVault(entries: List<LocalVaultEntry>) {
        val arr = JSONArray()
        entries.forEach { e ->
            arr.put(
                JSONObject().apply {
                    put("id", e.id)
                    put("title", e.title)
                    put("domain", e.domain)
                    put("username", e.username)
                    put("ciphertext", e.ciphertext)
                    put("iv", e.iv)
                    put("strengthScore", e.strengthScore)
                    put("updatedAtMs", e.updatedAtMs)
                    put("syncedToCloud", e.syncedToCloud)
                }
            )
        }
        context.aetherDataStore.edit { prefs ->
            prefs[Keys.LOCAL_VAULT_JSON] = arr.toString()
        }
    }
}
