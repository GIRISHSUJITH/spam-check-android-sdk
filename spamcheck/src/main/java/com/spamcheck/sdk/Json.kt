package com.spamcheck.sdk

internal object Json {

    fun quote(value: String): String {
        val out = StringBuilder(value.length + 2).append('"')
        for (c in value) {
            when (c) {
                '"' -> out.append("\\\"")
                '\\' -> out.append("\\\\")
                '\n' -> out.append("\\n")
                '\r' -> out.append("\\r")
                '\t' -> out.append("\\t")
                '\b' -> out.append("\\b")
                '\u000C' -> out.append("\\f")
                else -> if (c < ' ') out.append(String.format("\\u%04x", c.code)) else out.append(c)
            }
        }
        return out.append('"').toString()
    }

    fun obj(vararg pairs: Pair<String, String>): String =
        pairs.joinToString(",", "{", "}") { "${quote(it.first)}:${quote(it.second)}" }

    @Suppress("UNCHECKED_CAST")
    fun parseObject(text: String): Map<String, Any?>? = try {
        val parser = Parser(text)
        parser.skip()
        val value = parser.value()
        parser.skip()
        if (parser.done()) value as? Map<String, Any?> else null
    } catch (e: Exception) {
        null
    }

    private class Parser(private val s: String) {
        private var i = 0

        fun done() = i >= s.length

        fun skip() {
            while (i < s.length && s[i].isWhitespace()) i++
        }

        fun value(): Any? {
            skip()
            require(i < s.length)
            return when (s[i]) {
                '{' -> objectValue()
                '[' -> arrayValue()
                '"' -> stringValue()
                't' -> literal("true", true)
                'f' -> literal("false", false)
                'n' -> literal("null", null)
                else -> numberValue()
            }
        }

        private fun literal(word: String, result: Any?): Any? {
            require(s.startsWith(word, i))
            i += word.length
            return result
        }

        private fun objectValue(): Map<String, Any?> {
            val map = LinkedHashMap<String, Any?>()
            i++
            skip()
            if (s[i] == '}') {
                i++
                return map
            }
            while (true) {
                skip()
                val key = stringValue()
                skip()
                require(s[i] == ':')
                i++
                map[key] = value()
                skip()
                when (s[i]) {
                    ',' -> i++
                    '}' -> {
                        i++
                        return map
                    }
                    else -> throw IllegalArgumentException()
                }
            }
        }

        private fun arrayValue(): List<Any?> {
            val list = ArrayList<Any?>()
            i++
            skip()
            if (s[i] == ']') {
                i++
                return list
            }
            while (true) {
                list.add(value())
                skip()
                when (s[i]) {
                    ',' -> i++
                    ']' -> {
                        i++
                        return list
                    }
                    else -> throw IllegalArgumentException()
                }
            }
        }

        private fun stringValue(): String {
            require(s[i] == '"')
            i++
            val out = StringBuilder()
            while (true) {
                val c = s[i++]
                when (c) {
                    '"' -> return out.toString()
                    '\\' -> {
                        when (val e = s[i++]) {
                            '"', '\\', '/' -> out.append(e)
                            'n' -> out.append('\n')
                            'r' -> out.append('\r')
                            't' -> out.append('\t')
                            'b' -> out.append('\b')
                            'f' -> out.append('\u000C')
                            'u' -> {
                                out.append(s.substring(i, i + 4).toInt(16).toChar())
                                i += 4
                            }
                            else -> throw IllegalArgumentException()
                        }
                    }
                    else -> out.append(c)
                }
            }
        }

        private fun numberValue(): Number {
            val start = i
            while (i < s.length && (s[i].isDigit() || s[i] in "+-.eE")) i++
            val raw = s.substring(start, i)
            require(raw.isNotEmpty())
            return raw.toLongOrNull() ?: raw.toDouble()
        }
    }
}
