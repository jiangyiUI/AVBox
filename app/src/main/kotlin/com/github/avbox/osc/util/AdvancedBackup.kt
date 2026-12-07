package com.github.avbox.osc.util

import android.content.Context
import java.io.File
import org.json.JSONObject

/**
 * Backup & restore of all user settings (KV store) plus the cached VOD/live config files.
 *
 * File format:
 * {
 *   "version": 1,
 *   "settings": { "<key>": "<raw-value>", ... },
 *   "configs":  { "<32-hex-filename>": "<json-content>", ... }
 * }
 */
object AdvancedBackup {
    private const val VERSION = 1
    private const val KEY_VERSION = "version"
    private const val KEY_SETTINGS = "settings"
    private const val KEY_CONFIGS = "configs"
    private const val RUNTIME_PREFIX = "boot_"
    private val HEX32 = Regex("^[0-9a-fA-F]{32}$")

    fun export(context: Context): String {
        val root = JSONObject()
        root.put(KEY_VERSION, VERSION)

        val settings = JSONObject()
        for ((key, value) in KV.rawSnapshot(RUNTIME_PREFIX)) {
            settings.put(key, value)
        }
        root.put(KEY_SETTINGS, settings)

        val configs = JSONObject()
        for ((name, content) in collectConfigCaches(context.filesDir)) {
            configs.put(name, content)
        }
        root.put(KEY_CONFIGS, configs)

        return root.toString()
    }

    fun import(context: Context, json: String): Boolean {
        return runCatching {
            val root = JSONObject(json)
            val settings = root.optJSONObject(KEY_SETTINGS)
            val configs = root.optJSONObject(KEY_CONFIGS)
            if (settings == null && configs == null) return false

            if (settings != null) {
                val map = linkedMapOf<String, String>()
                val keys = settings.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val value = settings.optString(key, null) ?: continue
                    map[key] = value
                }
                if (map.isNotEmpty()) KV.rawRestore(map)
            }

            if (configs != null) {
                val keys = configs.keys()
                while (keys.hasNext()) {
                    val name = keys.next()
                    if (!HEX32.matches(name)) continue
                    val content = configs.optString(name, null) ?: continue
                    runCatching { File(context.filesDir, name).writeText(content) }
                }
            }
            true
        }.getOrDefault(false)
    }

    private fun collectConfigCaches(dir: File): Map<String, String> {
        val files = dir.listFiles() ?: return emptyMap()
        val out = linkedMapOf<String, String>()
        for (file in files) {
            if (!file.isFile) continue
            if (!HEX32.matches(file.name)) continue
            val content = runCatching { file.readText() }.getOrNull() ?: continue
            if (!content.trimStart().startsWith("{")) continue
            out[file.name] = content
        }
        return out
    }
}
