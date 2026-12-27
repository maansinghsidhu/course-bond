package com.northfield.coursebond.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.northfield.coursebond.domain.BidCostConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.courseBondDataStore: DataStore<Preferences> by preferencesDataStore(name = "coursebond_prefs")

data class UserPreferences(
    val dynamicColorEnabled: Boolean = false,
    val activeWallId: String = "default-wall",
    val debugProPreview: Boolean = false,
    val bidCostConfig: BidCostConfig = BidCostConfig(),
    val activeWidgetSummary: String = "8\" CMU · 216 blk · 14 bags (1:0.5:4.5)",
    val activeWidgetRatio: String = "Type S · 1 : 0.5 : 4.5",
    val activeWidgetTitle: String = "South Facade",
)

class AppPreferencesStore(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true }

    private object Keys {
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color_enabled")
        val ACTIVE_WALL_ID = stringPreferencesKey("active_wall_id")
        val DEBUG_PRO_PREVIEW = booleanPreferencesKey("debug_pro_preview")
        val BID_CONFIG_JSON = stringPreferencesKey("bid_config_json")
        val WIDGET_SUMMARY = stringPreferencesKey("widget_summary")
        val WIDGET_RATIO = stringPreferencesKey("widget_ratio")
        val WIDGET_TITLE = stringPreferencesKey("widget_title")
    }

    val preferencesFlow: Flow<UserPreferences> =
        context.courseBondDataStore.data.map { prefs ->
            val bidCfg =
                prefs[Keys.BID_CONFIG_JSON]?.let { raw ->
                    runCatching { json.decodeFromString<BidCostConfig>(raw) }.getOrNull()
                } ?: BidCostConfig()
            UserPreferences(
                dynamicColorEnabled = prefs[Keys.DYNAMIC_COLOR] ?: false,
                activeWallId = prefs[Keys.ACTIVE_WALL_ID] ?: "default-wall",
                debugProPreview = prefs[Keys.DEBUG_PRO_PREVIEW] ?: false,
                bidCostConfig = bidCfg,
                activeWidgetSummary =
                    prefs[Keys.WIDGET_SUMMARY] ?: "8\" CMU · 216 blk · 14 bags",
                activeWidgetRatio =
                    prefs[Keys.WIDGET_RATIO] ?: "Type S · 1 : 0.5 : 4.5",
                activeWidgetTitle = prefs[Keys.WIDGET_TITLE] ?: "South Facade",
            )
        }

    suspend fun getSnapshot(): UserPreferences =
        withContext(Dispatchers.IO) {
            preferencesFlow.first()
        }

    suspend fun setDynamicColor(enabled: Boolean) {
        withContext(Dispatchers.IO) {
            context.courseBondDataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
        }
    }

    suspend fun setActiveWallId(wallId: String) {
        withContext(Dispatchers.IO) {
            context.courseBondDataStore.edit { it[Keys.ACTIVE_WALL_ID] = wallId }
        }
    }

    suspend fun setDebugProPreview(enabled: Boolean) {
        withContext(Dispatchers.IO) {
            context.courseBondDataStore.edit { it[Keys.DEBUG_PRO_PREVIEW] = enabled }
        }
    }

    suspend fun saveBidCostConfig(config: BidCostConfig) {
        withContext(Dispatchers.IO) {
            context.courseBondDataStore.edit {
                it[Keys.BID_CONFIG_JSON] = json.encodeToString(config)
            }
        }
    }

    suspend fun updateWidgetState(
        title: String,
        summary: String,
        ratio: String,
    ) {
        withContext(Dispatchers.IO) {
            context.courseBondDataStore.edit {
                it[Keys.WIDGET_TITLE] = title
                it[Keys.WIDGET_SUMMARY] = summary
                it[Keys.WIDGET_RATIO] = ratio
            }
        }
    }
}
