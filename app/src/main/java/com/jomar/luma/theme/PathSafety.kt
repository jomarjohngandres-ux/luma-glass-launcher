package com.jomar.luma.theme

object PathSafety {
    /** True for a plain relative path inside an archive: no absolute paths, no "..", no backslashes or drive letters. */
    fun isSafeRelativePath(p: String): Boolean {
        if (p.isEmpty() || p.length > 200) return false
        if (p.startsWith("/") || p.contains('\\') || p.contains(':')) return false
        if (p.any { it.code < 0x20 || it.code == 0x7F }) return false
        val parts = p.split('/')
        parts.forEachIndexed { idx, seg ->
            if (seg == ".." || seg == ".") return false
            if (seg.isEmpty() && idx != parts.lastIndex) return false
        }
        return true
    }

    fun extension(p: String): String = p.substringAfterLast('/').substringAfterLast('.', "").lowercase()
}
