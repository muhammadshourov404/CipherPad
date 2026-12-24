package com.shourov.cipherpad.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle

private val KeywordStyle = SpanStyle(color = Color(0xFFFF7B72))
private val StringStyle = SpanStyle(color = Color(0xFFA5D6FF))
private val NumberStyle = SpanStyle(color = Color(0xFF79C0FF))
private val CommentStyle = SpanStyle(color = Color(0xFF8B949E), fontStyle = FontStyle.Italic)
private val FunctionStyle = SpanStyle(color = Color(0xFFD2A8FF))

private fun words(text: String): Set<String> =
    text.split(" ").filter { it.isNotEmpty() }.toSet()

val codeLanguages = listOf("kotlin", "javascript", "python", "json", "sql", "shell", "plain")

private val keywordMap: Map<String, Set<String>> = mapOf(
    "kotlin" to words(
        "fun val var class object interface if else when for while return import package " +
            "null true false is in as try catch finally throw override private public internal " +
            "data sealed enum companion suspend"
    ),
    "javascript" to words(
        "function const let var class if else for while return import export from default new " +
            "null undefined true false async await try catch finally throw switch case break " +
            "continue typeof this"
    ),
    "python" to words(
        "def class if elif else for while return import from as None True False try except " +
            "finally raise with lambda pass break continue in is not and or yield async await"
    ),
    "json" to words("true false null"),
    "sql" to words(
        "select from where insert into values update set delete create table alter drop join " +
            "left right inner on group by order limit and or not null as primary key references " +
            "policy index unique default"
    ),
    "shell" to words(
        "if then else fi for do done while case esac function echo export cd sudo"
    )
)

private val commentMap: Map<String, String> = mapOf(
    "kotlin" to "//",
    "javascript" to "//",
    "python" to "#",
    "shell" to "#",
    "sql" to "--"
)

fun highlightCode(text: String, language: String): AnnotatedString {
    val keywords = keywordMap[language] ?: emptySet()
    val comment = commentMap[language]
    val ignoreCase = language == "sql"
    val quotes = charArrayOf('"', 39.toChar(), '`')
    val sep = System.lineSeparator()

    return buildAnnotatedString {
        append(text)
        var offset = 0
        for (line in text.split(sep)) {
            var i = 0
            while (i < line.length) {
                val c = line[i]

                if (comment != null && line.startsWith(comment, i)) {
                    addStyle(CommentStyle, offset + i, offset + line.length)
                    break
                }

                if (c in quotes) {
                    val close = line.indexOf(c, i + 1)
                    val end = if (close == -1) line.length else close + 1
                    addStyle(StringStyle, offset + i, offset + end)
                    i = end
                    continue
                }

                if (c.isDigit()) {
                    var j = i
                    while (j < line.length && (line[j].isLetterOrDigit() || line[j] == '.')) {
                        j++
                    }
                    addStyle(NumberStyle, offset + i, offset + j)
                    i = j
                    continue
                }

                if (c.isLetter() || c == '_') {
                    var j = i
                    while (j < line.length && (line[j].isLetterOrDigit() || line[j] == '_')) {
                        j++
                    }
                    val word = line.substring(i, j)
                    val key = if (ignoreCase) word.lowercase() else word
                    if (key in keywords) {
                        addStyle(KeywordStyle, offset + i, offset + j)
                    } else if (j < line.length && line[j] == '(') {
                        addStyle(FunctionStyle, offset + i, offset + j)
                    }
                    i = j
                    continue
                }

                i++
            }
            offset += line.length + sep.length
        }
    }
}
