package com.jomar.luma.core

object ColorHex {
    private val RE = Regex("^#([0-9a-fA-F]{6}|[0-9a-fA-F]{8})$")

    /** Parses #RRGGBB or #AARRGGBB into an ARGB Long. */
    fun parse(s: String?): Long? {
        if (s == null || !RE.matches(s)) return null
        val h = s.substring(1)
        return if (h.length == 6) 0xFF000000L or h.toLong(16) else h.toLong(16)
    }

    fun format(argb: Long): String {
        val v = argb and 0xFFFFFFFFL
        return if ((v ushr 24) == 0xFFL) String.format("#%06X", v and 0xFFFFFFL) else String.format("#%08X", v)
    }
}
