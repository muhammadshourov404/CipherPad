package com.shourov.cipherpad.tools

enum class DiffKind { SAME, ADDED, REMOVED }

data class DiffLine(val kind: DiffKind, val text: String)

object DiffEngine {

    fun splitLines(text: String): List<String> =
        if (text.isEmpty()) emptyList() else text.split(System.lineSeparator())

    fun diff(a: List<String>, b: List<String>): List<DiffLine> {
        val n = a.size
        val m = b.size
        if (n.toLong() * m.toLong() > 4_000_000L) {
            throw IllegalArgumentException("Inputs are too large to compare.")
        }

        val table = Array(n + 1) { IntArray(m + 1) }
        for (i in n - 1 downTo 0) {
            for (j in m - 1 downTo 0) {
                table[i][j] = if (a[i] == b[j]) {
                    table[i + 1][j + 1] + 1
                } else {
                    maxOf(table[i + 1][j], table[i][j + 1])
                }
            }
        }

        val out = ArrayList<DiffLine>()
        var i = 0
        var j = 0
        while (i < n && j < m) {
            if (a[i] == b[j]) {
                out.add(DiffLine(DiffKind.SAME, a[i]))
                i++
                j++
            } else if (table[i + 1][j] >= table[i][j + 1]) {
                out.add(DiffLine(DiffKind.REMOVED, a[i]))
                i++
            } else {
                out.add(DiffLine(DiffKind.ADDED, b[j]))
                j++
            }
        }
        while (i < n) {
            out.add(DiffLine(DiffKind.REMOVED, a[i]))
            i++
        }
        while (j < m) {
            out.add(DiffLine(DiffKind.ADDED, b[j]))
            j++
        }
        return out
    }
}
