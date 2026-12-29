package org.example.csv

class CsvParseException(message: String) : Exception(message)

class CsvParser {
    private enum class ParseState {
        FIELD_START,
        UNQUOTED,
        IN_QUOTES,
        AFTER_CLOSING_QUOTE,
    }

    fun parseRecords(content: String): List<CsvRecord> {
        val lines = content.split("\r\n", "\n", "\r")
        if (lines.isEmpty() || lines.all { it.isBlank() }) {
            throw CsvParseException("Файл пуст")
        }

        val headerIndex = lines.indexOfFirst { it.isNotBlank() }
        if (headerIndex < 0) {
            throw CsvParseException("Файл пуст")
        }

        val records = mutableListOf<CsvRecord>()
        for (i in (headerIndex + 1) until lines.size) {
            val raw = lines[i]
            if (raw.isBlank()) continue
            val dataLineNumber = i - headerIndex
            records.add(
                try {
                    CsvRecord(dataLineNumber, parseLine(raw))
                } catch (ex: CsvParseException) {
                    CsvRecord(dataLineNumber, emptyList(), ex.message)
                },
            )
        }
        return records
    }

    fun parseLine(line: String): List<String> {
        val fields = mutableListOf<String>()
        val current = StringBuilder()
        var state = ParseState.FIELD_START
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when (state) {
                ParseState.FIELD_START -> when (ch) {
                    '"' -> state = ParseState.IN_QUOTES
                    ',' -> {
                        fields.add("")
                        current.clear()
                    }
                    else -> {
                        current.append(ch)
                        state = ParseState.UNQUOTED
                    }
                }
                ParseState.UNQUOTED -> when (ch) {
                    '"' -> throw CsvParseException("Некорректные кавычки внутри поля")
                    ',' -> {
                        fields.add(current.toString())
                        current.clear()
                        state = ParseState.FIELD_START
                    }
                    else -> current.append(ch)
                }
                ParseState.IN_QUOTES -> when (ch) {
                    '"' -> {
                        if (i + 1 < line.length && line[i + 1] == '"') {
                            current.append('"')
                            i++
                        } else {
                            state = ParseState.AFTER_CLOSING_QUOTE
                        }
                    }
                    else -> current.append(ch)
                }
                ParseState.AFTER_CLOSING_QUOTE -> when (ch) {
                    ',' -> {
                        fields.add(current.toString())
                        current.clear()
                        state = ParseState.FIELD_START
                    }
                    else -> throw CsvParseException("Некорректные символы после закрывающей кавычки")
                }
            }
            i++
        }
        if (state == ParseState.IN_QUOTES) {
            throw CsvParseException("Незакрытые кавычки в строке")
        }
        fields.add(current.toString())
        return fields
    }
}

data class CsvRecord(
    val lineNumber: Int,
    val fields: List<String>,
    val error: String? = null,
)