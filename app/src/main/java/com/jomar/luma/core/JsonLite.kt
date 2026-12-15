package com.jomar.luma.core

class JsonParseException(message: String) : Exception(message)

/**
 * Tiny strict JSON reader for theme manifests. Pure Kotlin so it works in JVM unit tests.
 * Objects -> Map<String, Any?>, arrays -> List<Any?>, numbers -> Double.
 */
object JsonLite {
    fun parse(text: String): Any? {
        val p = Reader(text)
        p.ws()
        val v = p.value(0)
        p.ws()
        if (p.i != text.length) throw JsonParseException("Unexpected trailing data at ${p.i}")
        return v
    }

    private class Reader(val s: String) {
        var i = 0

        fun ws() {
            while (i < s.length && s[i].isWhitespace()) i++
        }

        fun value(depth: Int): Any? {
            if (depth > 32) throw JsonParseException("JSON is nested too deeply")
            ws()
            if (i >= s.length) throw JsonParseException("Unexpected end of JSON")
            return when (s[i]) {
                '{' -> obj(depth)
                '[' -> arr(depth)
                '"' -> str()
                't' -> lit("true", true)
                'f' -> lit("false", false)
                'n' -> lit("null", null)
                else -> num()
            }
        }

        fun lit(word: String, v: Any?): Any? {
            if (!s.startsWith(word, i)) throw JsonParseException("Invalid literal at $i")
            i += word.length
            return v
        }

        fun expect(c: Char) {
            if (i >= s.length || s[i] != c) throw JsonParseException("Expected '$c' at $i")
            i++
        }

        fun obj(depth: Int): Map<String, Any?> {
            val m = LinkedHashMap<String, Any?>()
            expect('{')
            ws()
            if (i < s.length && s[i] == '}') { i++; return m }
            while (true) {
                ws()
                if (i >= s.length || s[i] != '"') throw JsonParseException("Expected a key at $i")
                val k = str()
                ws()
                expect(':')
                val v = value(depth + 1)
                if (m.containsKey(k)) throw JsonParseException("Duplicate key '$k'")
                m[k] = v
                ws()
                if (i >= s.length) throw JsonParseException("Unterminated object")
                when (s[i]) {
                    ',' -> i++
                    '}' -> { i++; return m }
                    else -> throw JsonParseException("Expected ',' or '}' at $i")
                }
            }
        }

        fun arr(depth: Int): List<Any?> {
            val l = ArrayList<Any?>()
            expect('[')
            ws()
            if (i < s.length && s[i] == ']') { i++; return l }
            while (true) {
                l.add(value(depth + 1))
                ws()
                if (i >= s.length) throw JsonParseException("Unterminated array")
                when (s[i]) {
                    ',' -> i++
                    ']' -> { i++; return l }
                    else -> throw JsonParseException("Expected ',' or ']' at $i")
                }
            }
        }

        fun str(): String {
            expect('"')
            val sb = StringBuilder()
            while (true) {
                if (i >= s.length) throw JsonParseException("Unterminated string")
                val c = s[i++]
                when {
                    c == '"' -> return sb.toString()
                    c == '\\' -> {
                        if (i >= s.length) throw JsonParseException("Bad escape")
                        when (s[i++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (i + 4 > s.length) throw JsonParseException("Bad unicode escape")
                                val code = s.substring(i, i + 4).toIntOrNull(16)
                                    ?: throw JsonParseException("Bad unicode escape")
                                sb.append(code.toChar())
                                i += 4
                            }
                            else -> throw JsonParseException("Bad escape at $i")
                        }
                    }
                    c < ' ' -> throw JsonParseException("Control character in string")
                    else -> sb.append(c)
                }
            }
        }

        fun num(): Double {
            val start = i
            while (i < s.length && (s[i].isDigit() || s[i] == '-' || s[i] == '+' || s[i] == '.' || s[i] == 'e' || s[i] == 'E')) i++
            if (start == i) throw JsonParseException("Unexpected character '${s[i]}' at $i")
            return s.substring(start, i).toDoubleOrNull() ?: throw JsonParseException("Invalid number at $start")
        }
    }

    /** Minimal JSON string escaping for writing manifests. */
    fun quote(v: String): String {
        val sb = StringBuilder("\"")
        for (c in v) {
            when (c) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> if (c < ' ') sb.append(String.format("\\u%04x", c.code)) else sb.append(c)
            }
        }
        return sb.append('"').toString()
    }
}
