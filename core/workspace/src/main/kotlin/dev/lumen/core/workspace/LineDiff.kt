package dev.lumen.core.workspace

/** Line based diff used for change markers and the diff viewer. Pure Kotlin, no Android or Git needed. */
object LineDiff {
    enum class Kind { EQUAL, DELETE, INSERT }

    class Op(val kind: Kind, val oldLine: Int, val newLine: Int)

    /** Where [Gutter.added] and [Gutter.modified] lines are in the new text, and where text was removed. */
    class Gutter(val added: List<Int>, val modified: List<Int>, val deletions: List<Int>)

    enum class LineType { HEADER, CONTEXT, ADD, REMOVE }

    class DiffLine(val type: LineType, val oldNumber: Int?, val newNumber: Int?, val text: String)

    // The table is quadratic, so very large changed regions fall back to "everything replaced".
    private const val MAX_TABLE = 4_000_000L

    fun lines(text: String): List<String> {
        if (text.isEmpty()) return emptyList()
        val all = text.split('\n').map { it.removeSuffix("\r") }
        return if (text.endsWith('\n')) all.dropLast(1) else all
    }

    fun diff(a: List<String>, b: List<String>): List<Op> {
        var start = 0
        while (start < a.size && start < b.size && a[start] == b[start]) start++
        var endA = a.size
        var endB = b.size
        while (endA > start && endB > start && a[endA - 1] == b[endB - 1]) {
            endA--
            endB--
        }
        val ops = ArrayList<Op>(a.size + b.size)
        for (i in 0 until start) ops += Op(Kind.EQUAL, i, i)
        middle(a, b, start, endA, endB, ops)
        for (k in 0 until a.size - endA) ops += Op(Kind.EQUAL, endA + k, endB + k)
        return ops
    }

    private fun middle(a: List<String>, b: List<String>, start: Int, endA: Int, endB: Int, ops: MutableList<Op>) {
        val n = endA - start
        val m = endB - start
        if (n == 0 || m == 0 || n.toLong() * m > MAX_TABLE) {
            for (i in start until endA) ops += Op(Kind.DELETE, i, -1)
            for (j in start until endB) ops += Op(Kind.INSERT, -1, j)
            return
        }
        // table[i][j] = length of the longest common subsequence of a[i..] and b[j..]
        val width = m + 1
        val table = IntArray((n + 1) * width)
        for (i in n - 1 downTo 0) {
            for (j in m - 1 downTo 0) {
                table[i * width + j] = if (a[start + i] == b[start + j]) {
                    table[(i + 1) * width + j + 1] + 1
                } else {
                    maxOf(table[(i + 1) * width + j], table[i * width + j + 1])
                }
            }
        }
        var i = 0
        var j = 0
        while (i < n && j < m) {
            when {
                a[start + i] == b[start + j] -> { ops += Op(Kind.EQUAL, start + i, start + j); i++; j++ }
                table[(i + 1) * width + j] >= table[i * width + j + 1] -> { ops += Op(Kind.DELETE, start + i, -1); i++ }
                else -> { ops += Op(Kind.INSERT, -1, start + j); j++ }
            }
        }
        while (i < n) { ops += Op(Kind.DELETE, start + i, -1); i++ }
        while (j < m) { ops += Op(Kind.INSERT, -1, start + j); j++ }
    }

    fun gutter(a: List<String>, b: List<String>): Gutter {
        val added = ArrayList<Int>()
        val modified = ArrayList<Int>()
        val deletions = ArrayList<Int>()
        val ops = diff(a, b)
        var newPos = 0
        var k = 0
        while (k < ops.size) {
            if (ops[k].kind == Kind.EQUAL) {
                newPos++
                k++
                continue
            }
            var removed = 0
            val inserted = ArrayList<Int>()
            while (k < ops.size && ops[k].kind != Kind.EQUAL) {
                if (ops[k].kind == Kind.DELETE) removed++ else inserted += newPos++
                k++
            }
            when {
                inserted.isEmpty() -> if (b.isNotEmpty()) deletions += (newPos).coerceAtMost(b.lastIndex)
                removed > 0 -> modified += inserted
                else -> added += inserted
            }
        }
        return Gutter(added, modified, deletions)
    }

    /** Unified diff with [context] lines around each change, headers included. */
    fun unified(a: List<String>, b: List<String>, context: Int = 3): List<DiffLine> {
        val ops = diff(a, b)
        val changed = ops.indices.filter { ops[it].kind != Kind.EQUAL }
        if (changed.isEmpty()) return emptyList()
        // Running line numbers (1-based) at the start of each op.
        val oldAt = IntArray(ops.size)
        val newAt = IntArray(ops.size)
        var o = 1
        var n = 1
        for ((index, op) in ops.withIndex()) {
            oldAt[index] = o
            newAt[index] = n
            if (op.kind != Kind.INSERT) o++
            if (op.kind != Kind.DELETE) n++
        }
        val ranges = ArrayList<IntRange>()
        for (index in changed) {
            val from = (index - context).coerceAtLeast(0)
            val to = (index + context).coerceAtMost(ops.lastIndex)
            val last = ranges.lastOrNull()
            if (last != null && from <= last.last + 1) ranges[ranges.lastIndex] = last.first..to else ranges += from..to
        }
        val result = ArrayList<DiffLine>()
        for (range in ranges) {
            val slice = ops.subList(range.first, range.last + 1)
            val oldCount = slice.count { it.kind != Kind.INSERT }
            val newCount = slice.count { it.kind != Kind.DELETE }
            result += DiffLine(LineType.HEADER, null, null, "@@ -${oldAt[range.first]},$oldCount +${newAt[range.first]},$newCount @@")
            for ((offset, op) in slice.withIndex()) {
                val index = range.first + offset
                result += when (op.kind) {
                    Kind.EQUAL -> DiffLine(LineType.CONTEXT, oldAt[index], newAt[index], b[op.newLine])
                    Kind.DELETE -> DiffLine(LineType.REMOVE, oldAt[index], null, a[op.oldLine])
                    Kind.INSERT -> DiffLine(LineType.ADD, null, newAt[index], b[op.newLine])
                }
            }
        }
        return result
    }
}
