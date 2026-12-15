package com.jomar.luma.core

/** A Home-screen folder. Its id appears in the Home list as "folder:<id>". */
data class Folder(val id: String, val name: String, val apps: List<String>)

/**
 * Pure layout logic for the Home grid: reorder, folders by dropping one icon onto another,
 * and a compact text encoding for storage. No Android types, so it is unit tested.
 */
object HomeLayout {
    const val FOLDER_PREFIX = "folder:"

    fun isFolder(key: String) = key.startsWith(FOLDER_PREFIX)
    fun folderKey(id: String) = FOLDER_PREFIX + id
    fun folderId(key: String) = key.removePrefix(FOLDER_PREFIX)

    /** Moves the item at [from] to [to]; out-of-range targets are clamped. */
    fun move(list: List<String>, from: Int, to: Int): List<String> {
        if (from !in list.indices) return list
        val t = to.coerceIn(0, list.lastIndex)
        if (from == t) return list
        val l = list.toMutableList()
        val item = l.removeAt(from)
        l.add(t, item)
        return l
    }

    data class Result(val home: List<String>, val folders: List<Folder>)

    /**
     * Drops [dragged] onto [target]. App on app makes a new folder in the target's place;
     * app on folder adds it to that folder. Folders can't be dropped into anything.
     */
    fun dropOnto(home: List<String>, folders: List<Folder>, dragged: String, target: String, newId: String, suggestedName: String): Result {
        if (dragged == target || isFolder(dragged) || dragged !in home || target !in home) return Result(home, folders)
        return if (isFolder(target)) {
            val id = folderId(target)
            val f = folders.firstOrNull { it.id == id } ?: return Result(home, folders)
            if (f.apps.size >= 16) return Result(home, folders)
            Result(home - dragged, folders.map { if (it.id == id) it.copy(apps = it.apps + dragged) else it })
        } else {
            val idx = home.indexOf(target)
            val nh = home.toMutableList()
            nh[idx] = folderKey(newId)
            nh.remove(dragged)
            Result(nh, folders + Folder(newId, cleanName(suggestedName), listOf(target, dragged)))
        }
    }

    /** Takes [app] out of folder [id] and puts it right after the folder on Home. A folder left with one app dissolves. */
    fun removeFromFolder(home: List<String>, folders: List<Folder>, id: String, app: String): Result {
        val f = folders.firstOrNull { it.id == id } ?: return Result(home, folders)
        if (app !in f.apps) return Result(home, folders)
        val left = f.apps - app
        val fk = folderKey(id)
        val idx = home.indexOf(fk)
        val nh = home.toMutableList()
        return if (left.size <= 1) {
            if (idx >= 0) { nh.removeAt(idx); nh.addAll(idx, left + app) } else nh.addAll(left + app)
            Result(nh.distinct(), folders.filter { it.id != id })
        } else {
            if (idx >= 0) nh.add(idx + 1, app) else nh.add(app)
            Result(nh.distinct(), folders.map { if (it.id == id) it.copy(apps = left) else it })
        }
    }

    /** Drops apps that are no longer installed; empty folders vanish, single-app folders turn back into the app. */
    fun prune(home: List<String>, folders: List<Folder>, installed: Set<String>): Result {
        val nf = folders.map { it.copy(apps = it.apps.filter { a -> a in installed }) }
        val out = mutableListOf<String>()
        val keep = mutableListOf<Folder>()
        for (k in home) {
            if (isFolder(k)) {
                val f = nf.firstOrNull { it.id == folderId(k) } ?: continue
                when (f.apps.size) {
                    0 -> Unit
                    1 -> out += f.apps[0]
                    else -> { out += k; keep += f }
                }
            } else if (k in installed) out += k
        }
        return Result(out.distinct(), keep)
    }

    fun cleanName(name: String): String = name.replace(Regex("[|,\\n\\r]"), " ").trim().take(24).ifBlank { "Folder" }

    fun encode(folders: List<Folder>): String = folders.joinToString("\n") { f -> f.id + "|" + cleanName(f.name) + "|" + f.apps.joinToString(",") }

    fun decode(text: String?): List<Folder> {
        if (text.isNullOrBlank()) return emptyList()
        return text.lines().mapNotNull { line ->
            val p = line.split("|")
            if (p.size != 3 || p[0].isBlank()) null
            else Folder(p[0], p[1].ifBlank { "Folder" }, p[2].split(",").filter { it.isNotBlank() })
        }
    }

    /** Recent-apps list: newest first, unique, capped. */
    fun pushRecent(recent: List<String>, key: String, max: Int = 8): List<String> = (listOf(key) + recent.filter { it != key }).take(max)
}
