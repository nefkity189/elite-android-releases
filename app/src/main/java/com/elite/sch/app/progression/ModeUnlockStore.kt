package com.elite.sch.app.progression

import android.content.Context
import org.json.JSONObject

/** Current account only; AccountLocalData archives/clears these preferences on account switches. */
internal object ModeUnlockStore {
    const val PREFERENCES = "mode_progression"
    fun read(context: Context): Set<String> = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
        .getStringSet("unlocked", emptySet()).orEmpty().intersect(ModeProgression.gatedModes)

    fun replace(context: Context, modes: Set<String>) {
        require(modes.all { it in ModeProgression.gatedModes })
        check(context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE).edit().putStringSet("unlocked", modes.toSet()).commit()) {
            "Não foi possível salvar os modos liberados."
        }
    }

    fun parseBackup(json: JSONObject): Set<String> {
        if (!json.has("modeUnlocks")) return emptySet()
        val array = json.getJSONArray("modeUnlocks")
        require(array.length() <= ModeProgression.gatedModes.size) { "Lista de modos liberados inválida." }
        val modes = (0 until array.length()).map { array.getString(it) }
        require(modes.distinct().size == modes.size && modes.all { it in ModeProgression.gatedModes }) { "Modo liberado desconhecido." }
        return modes.toSet()
    }

    fun restore(context: Context, modes: Set<String>, preserveExisting: Boolean) {
        require(modes.all { it in ModeProgression.gatedModes })
        val target = modes + if (preserveExisting) read(context) else emptySet()
        val editor = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE).edit().putStringSet("unlocked", target.toSet())
        if (preserveExisting) editor.putBoolean("manualRestore", true).putLong("ignoreBefore", 0)
        check(editor.commit()) { "Não foi possível restaurar as liberações." }
    }
}
