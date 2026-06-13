package com.digimon.d3v2glyph.runtime

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class D3V2SaveRepository(context: Context) {
    companion object {
        private const val SAVE_FILE = "d3v2_eu.dat"
        private const val BACKUP_FILE = "d3v2_eu_back.dat"
        private const val SAVE_KEY = "D1g1W0rld_S4v3_K3y_2025"
    }

    private val filesDir: File = context.filesDir

    fun load(): D3V2State? =
        loadFile(File(filesDir, SAVE_FILE)) ?: loadBackup()

    fun save(state: D3V2State): Boolean {
        val saveFile = File(filesDir, SAVE_FILE)
        val backupFile = File(filesDir, BACKUP_FILE)
        return runCatching {
            if (saveFile.exists()) {
                saveFile.copyTo(backupFile, overwrite = true)
            }
            saveFile.writeText(buildSaveJson(state).toString())
            true
        }.getOrDefault(false)
    }

    private fun loadBackup(): D3V2State? {
        val backupFile = File(filesDir, BACKUP_FILE)
        if (!backupFile.exists()) return null
        val saveFile = File(filesDir, SAVE_FILE)
        return runCatching {
            backupFile.copyTo(saveFile, overwrite = true)
            loadFile(saveFile)
        }.getOrNull()
    }

    private fun loadFile(file: File): D3V2State? {
        if (!file.exists()) return null
        val defaults = D3V2State()
        return runCatching {
            val root = JSONObject(file.readText())
            D3V2State(
                startSequencePending = loadBoolean(root, "start_d3v2", defaults.startSequencePending),
                notificationsEnabled = loadBoolean(root, "notifications_d3v2", defaults.notificationsEnabled),
                touchEnabled = loadBoolean(root, "touch_d3v2", defaults.touchEnabled),
                shakeEnabled = loadBoolean(root, "shake_d3v2", defaults.shakeEnabled),
                soundEnabled = loadBoolean(root, "sound_d3v2", defaults.soundEnabled),
                gridEnabled = loadBoolean(root, "grid_d3v2", defaults.gridEnabled),
                scale = loadInt(root, "scale_d3v2", defaults.scale),
                vista = loadInt(root, "vista_d3v2", defaults.vista),
                enableLogs = loadBoolean(root, "logs_d3v2", defaults.enableLogs),
                distance = loadInt(root, "distance_d3v2", defaults.distance),
                steps = loadInt(root, "steps_d3v2", defaults.steps),
                dpower = loadInt(root, "dpower_d3v2", defaults.dpower).coerceIn(0, 99),
                battles = loadInt(root, "battle_d3v2", defaults.battles),
                wins = loadInt(root, "wins_d3v2", defaults.wins),
                currentChar = loadInt(root, "char_d3v2", defaults.currentChar).coerceIn(0, D3V2State.D3V2_CHARACTERS.lastIndex),
                evoLevel = loadInt(root, "evo_level_d3v2", defaults.evoLevel).coerceIn(0, 4),
                defeat = loadBoolean(root, "defeat_d3v2", defaults.defeat),
                battleStart = loadBoolean(root, "battle_start_d3v2", defaults.battleStart),
                eventStart = loadBoolean(root, "event_start_d3v2", defaults.eventStart),
                lastEncounterIsBattle = loadBoolean(root, "last_encounter_is_battle_d3v2", defaults.lastEncounterIsBattle),
                autoBattle = loadBoolean(root, "autobattle_d3v2", defaults.autoBattle),
                isTowerDestroy = loadBoolean(root, "tower_destroy_d3v2", defaults.isTowerDestroy),
                isHappy = loadBoolean(root, "happy_d3v2", defaults.isHappy),
                totalPlaytime = loadInt(root, "playtime_d3v2", defaults.totalPlaytime),
                middleBossDefeat = loadBoolean(root, "middle_boss_defeat_d3v2", defaults.middleBossDefeat),
                currentMap = loadInt(root, "current_map_d3v2", defaults.currentMap).coerceIn(0, D3V2State.MAP_ENCOUNTERS.lastIndex),
                currentArea = loadInt(root, "area_d3v2", defaults.currentArea),
                areaStatus = loadIntArray(root, "areas_d3v2", defaults.areaStatus),
                playerX = loadInt(root, "player_x_d3v2", defaults.playerX),
                playerY = loadInt(root, "player_y_d3v2", defaults.playerY),
                mapOrder = loadIntArray(root, "map_order_d3v2", defaults.mapOrder),
                currentMapOrder = loadIntArray(root, "current_map_order_d3v2", defaults.currentMapOrder),
                digimonUnlocked = loadBooleanArray(root, "chars_d3v2", defaults.digimonUnlocked),
                digimonParty = loadBooleanArray(root, "party_chars_d3v2", defaults.digimonParty),
                eggsUnlocked = loadBooleanArray(root, "eggs_d3v2", defaults.eggsUnlocked)
            )
        }.getOrNull()
    }

    private fun buildSaveJson(state: D3V2State): JSONObject {
        val saveDate = System.currentTimeMillis().toString()
        val checksum = "${state.steps}${state.currentChar}${state.currentArea}$saveDate"
        return JSONObject().apply {
            putEncrypted("start_d3v2", state.startSequencePending)
            putEncrypted("notifications_d3v2", state.notificationsEnabled)
            putEncrypted("touch_d3v2", state.touchEnabled)
            putEncrypted("shake_d3v2", state.shakeEnabled)
            putEncrypted("sound_d3v2", state.soundEnabled)
            putEncrypted("grid_d3v2", state.gridEnabled)
            putEncrypted("scale_d3v2", state.scale)
            putEncrypted("vista_d3v2", state.vista)
            putEncrypted("logs_d3v2", state.enableLogs)
            putEncrypted("distance_d3v2", state.distance)
            putEncrypted("steps_d3v2", state.steps)
            putEncrypted("dpower_d3v2", state.dpower)
            putEncrypted("battle_d3v2", state.battles)
            putEncrypted("wins_d3v2", state.wins)
            putEncrypted("char_d3v2", state.currentChar)
            putEncrypted("evo_level_d3v2", state.evoLevel)
            putEncrypted("defeat_d3v2", state.defeat)
            putEncrypted("battle_start_d3v2", state.battleStart)
            putEncrypted("event_start_d3v2", state.eventStart)
            putEncrypted("last_encounter_is_battle_d3v2", state.lastEncounterIsBattle)
            putEncrypted("autobattle_d3v2", state.autoBattle)
            putEncrypted("tower_destroy_d3v2", state.isTowerDestroy)
            putEncrypted("happy_d3v2", state.isHappy)
            putEncrypted("playtime_d3v2", state.totalPlaytime)
            putEncrypted("middle_boss_defeat_d3v2", state.middleBossDefeat)
            putEncrypted("current_map_d3v2", state.currentMap)
            putEncrypted("area_d3v2", state.currentArea)
            putEncrypted("areas_d3v2", JSONArray(state.areaStatus.map { it }))
            putEncrypted("player_x_d3v2", state.playerX)
            putEncrypted("player_y_d3v2", state.playerY)
            putEncrypted("map_order_d3v2", JSONArray(state.mapOrder.map { it }))
            putEncrypted("current_map_order_d3v2", JSONArray(state.currentMapOrder.map { it }))
            putEncrypted("chars_d3v2", JSONArray(state.digimonUnlocked.map { it }))
            putEncrypted("party_chars_d3v2", JSONArray(state.digimonParty.map { it }))
            putEncrypted("eggs_d3v2", JSONArray(state.eggsUnlocked.map { it }))
            put("save_date", encrypt(saveDate))
            put("checksum", encrypt(checksum))
            put("game_version", encrypt("2.0.0"))
        }
    }

    private fun JSONObject.putEncrypted(name: String, value: Any) {
        val raw = if (value is JSONArray) value.toString() else value.toString()
        put(name, encrypt(raw))
    }

    private fun loadInt(root: JSONObject, name: String, fallback: Int): Int =
        decryptOrNull(root, name)?.toIntOrNull() ?: fallback

    private fun loadBoolean(root: JSONObject, name: String, fallback: Boolean): Boolean =
        when (decryptOrNull(root, name)?.lowercase()) {
            "true" -> true
            "false" -> false
            else -> fallback
        }

    private fun loadIntArray(root: JSONObject, name: String, fallback: IntArray): IntArray =
        runCatching {
            val decoded = decryptOrNull(root, name) ?: return fallback
            val array = JSONArray(decoded)
            IntArray(fallback.size) { index -> array.optInt(index, fallback[index]) }
        }.getOrDefault(fallback)

    private fun loadBooleanArray(root: JSONObject, name: String, fallback: BooleanArray): BooleanArray =
        runCatching {
            val decoded = decryptOrNull(root, name) ?: return fallback
            val array = JSONArray(decoded)
            BooleanArray(fallback.size) { index -> array.optBoolean(index, fallback[index]) }
        }.getOrDefault(fallback)

    private fun decryptOrNull(root: JSONObject, name: String): String? {
        if (!root.has(name)) return null
        return decrypt(root.optString(name, ""))
    }

    private fun encrypt(raw: String): String =
        raw.mapIndexed { index, char ->
            val keyChar = SAVE_KEY[index % SAVE_KEY.length]
            (char.code xor keyChar.code).toString()
        }.joinToString("-")

    private fun decrypt(raw: String): String {
        if (raw.isBlank()) return ""
        return raw.split('-')
            .mapIndexedNotNull { index, token ->
                token.toIntOrNull()?.let { value ->
                    val keyChar = SAVE_KEY[index % SAVE_KEY.length]
                    (value xor keyChar.code).toChar()
                }
            }
            .joinToString("")
    }
}
