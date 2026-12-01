package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.ClockSettings
import com.example.model.DefaultTimePresets
import com.example.model.IncrementType
import com.example.model.PlayerTimeSpec
import com.example.model.TimeCategory
import com.example.model.TimeControlPreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.clockDataStore: DataStore<Preferences> by preferencesDataStore(name = "chess_clock_prefs")

data class StoredClockConfig(
    val selectedPresetId: String = DefaultTimePresets.defaultPreset.id,
    val customPresets: List<TimeControlPreset> = emptyList(),
    val settings: ClockSettings = ClockSettings(),
    val customBaseTimeMillis: Long? = null
)

interface ClockPreferencesStore {
    val configFlow: Flow<StoredClockConfig>
    suspend fun saveSelectedPresetId(presetId: String)
    suspend fun saveCustomPresets(presets: List<TimeControlPreset>)
    suspend fun saveSettings(settings: ClockSettings)
    suspend fun saveCustomBaseTimeMillis(millis: Long)
}

class ClockPreferencesRepository(private val context: Context) : ClockPreferencesStore {

    private object Keys {
        val SELECTED_PRESET_ID = stringPreferencesKey("selected_preset_id")
        val CUSTOM_PRESETS_JSON = stringPreferencesKey("custom_presets_json")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val ROTATE_TOP_PLAYER = booleanPreferencesKey("rotate_top_player")
        val SHOW_MOVES = booleanPreferencesKey("show_moves")
        val SHOW_TENTHS_UNDER_20S = booleanPreferencesKey("show_tenths_under_20s")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val CUSTOM_BASE_TIME_MS = longPreferencesKey("custom_base_time_ms")
    }

    override val configFlow: Flow<StoredClockConfig> = context.clockDataStore.data.map { prefs ->
        val customPresets = decodePresets(prefs[Keys.CUSTOM_PRESETS_JSON])
        val settings = ClockSettings(
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            rotateTopPlayer = prefs[Keys.ROTATE_TOP_PLAYER] ?: true,
            showMoves = prefs[Keys.SHOW_MOVES] ?: true,
            showTenthsUnder20s = prefs[Keys.SHOW_TENTHS_UNDER_20S] ?: true,
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: true
        )
        StoredClockConfig(
            selectedPresetId = prefs[Keys.SELECTED_PRESET_ID] ?: DefaultTimePresets.defaultPreset.id,
            customPresets = customPresets,
            settings = settings,
            customBaseTimeMillis = prefs[Keys.CUSTOM_BASE_TIME_MS]
        )
    }

    override suspend fun saveSelectedPresetId(presetId: String) {
        context.clockDataStore.edit { prefs ->
            prefs[Keys.SELECTED_PRESET_ID] = presetId
        }
    }

    override suspend fun saveCustomPresets(presets: List<TimeControlPreset>) {
        context.clockDataStore.edit { prefs ->
            prefs[Keys.CUSTOM_PRESETS_JSON] = encodePresets(presets)
        }
    }

    override suspend fun saveSettings(settings: ClockSettings) {
        context.clockDataStore.edit { prefs ->
            prefs[Keys.SOUND_ENABLED] = settings.soundEnabled
            prefs[Keys.HAPTICS_ENABLED] = settings.hapticsEnabled
            prefs[Keys.ROTATE_TOP_PLAYER] = settings.rotateTopPlayer
            prefs[Keys.SHOW_MOVES] = settings.showMoves
            prefs[Keys.SHOW_TENTHS_UNDER_20S] = settings.showTenthsUnder20s
            prefs[Keys.KEEP_SCREEN_ON] = settings.keepScreenOn
        }
    }

    override suspend fun saveCustomBaseTimeMillis(millis: Long) {
        context.clockDataStore.edit { prefs ->
            prefs[Keys.CUSTOM_BASE_TIME_MS] = millis
        }
    }

    private fun encodePresets(presets: List<TimeControlPreset>): String {
        val array = JSONArray()
        presets.forEach { preset ->
            val obj = JSONObject().apply {
                put("id", preset.id)
                put("name", preset.name)
                put("incrementType", preset.incrementType.name)
                put("whiteBaseMs", preset.white.baseTimeMillis)
                put("whiteIncMs", preset.white.incrementMillis)
                put("blackBaseMs", preset.black.baseTimeMillis)
                put("blackIncMs", preset.black.incrementMillis)
            }
            array.put(obj)
        }
        return array.toString()
    }

    private fun decodePresets(rawJson: String?): List<TimeControlPreset> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(rawJson)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val incType = runCatching {
                        IncrementType.valueOf(obj.getString("incrementType"))
                    }.getOrDefault(IncrementType.FISCHER)
                    add(
                        TimeControlPreset(
                            id = obj.getString("id"),
                            name = obj.getString("name"),
                            category = TimeCategory.CUSTOM,
                            incrementType = incType,
                            white = PlayerTimeSpec(
                                baseTimeMillis = obj.getLong("whiteBaseMs"),
                                incrementMillis = obj.getLong("whiteIncMs")
                            ),
                            black = PlayerTimeSpec(
                                baseTimeMillis = obj.getLong("blackBaseMs"),
                                incrementMillis = obj.getLong("blackIncMs")
                            ),
                            isCustom = true
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
