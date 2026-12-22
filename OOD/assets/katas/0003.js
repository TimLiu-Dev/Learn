window.KOTLIN_KATAS = window.KOTLIN_KATAS || {};
window.KOTLIN_KATAS['0003'] = {
  starter: String.raw`
// Composable predicate: (minSize(1000) and ext("kt")).not()
fun interface Spec<T> {
    fun matches(item: T): Boolean
    infix fun and(other: Spec<T>): Spec<T> = TODO()
    infix fun or(other: Spec<T>): Spec<T> = TODO()
    fun not(): Spec<T> = TODO()
}

sealed interface Entry { val name: String; fun size(): Long }

class FileEntry(override var name: String, private val bytes: Long) : Entry {
    override fun size(): Long = bytes
}

class Directory(override val name: String) : Entry {
    // add: returns this directory; IllegalArgumentException if it would create a cycle
    fun add(entry: Entry): Directory = TODO()
    override fun size(): Long = TODO()
    // find: matching files from the whole subtree, depth first
    fun find(spec: Spec<FileEntry>): List<FileEntry> = TODO()
}

interface Command { fun execute(); fun undo() }

class Rename(private val file: FileEntry, private val newName: String) : Command {
    override fun execute() { TODO() }
    override fun undo() { TODO() }
}

// undo/redo return false when there is nothing to do. A new command clears redo.
class History {
    fun run(command: Command) { TODO() }
    fun undo(): Boolean = TODO()
    fun redo(): Boolean = TODO()
}
`,
  solution: String.raw`
fun interface Spec<T> {
    fun matches(item: T): Boolean
    infix fun and(other: Spec<T>): Spec<T> = Spec { matches(it) && other.matches(it) }
    infix fun or(other: Spec<T>): Spec<T> = Spec { matches(it) || other.matches(it) }
    fun not(): Spec<T> = Spec { !matches(it) }
}

sealed interface Entry { val name: String; fun size(): Long }

class FileEntry(override var name: String, private val bytes: Long) : Entry {
    override fun size(): Long = bytes
}

class Directory(override val name: String) : Entry {
    private val children = mutableListOf<Entry>()

    fun add(entry: Entry): Directory {
        require(!(entry is Directory && entry.containsDir(this))) { "Cycle: $name is inside the entry being added" }
        children += entry
        return this
    }

    private fun containsDir(target: Directory): Boolean =
        this === target || children.any { it is Directory && it.containsDir(target) }

    override fun size(): Long = children.sumOf { it.size() }

    fun find(spec: Spec<FileEntry>): List<FileEntry> = children.flatMap { child ->
        when (child) {
            is FileEntry -> if (spec.matches(child)) listOf(child) else emptyList()
            is Directory -> child.find(spec)
        }
    }
}

interface Command { fun execute(); fun undo() }

class Rename(private val file: FileEntry, private val newName: String) : Command {
    private var oldName = file.name
    override fun execute() { oldName = file.name; file.name = newName }
    override fun undo() { file.name = oldName }
}

class History {
    private val done = ArrayDeque<Command>()
    private val undone = ArrayDeque<Command>()

    fun run(command: Command) {
        command.execute()
        done.addLast(command)
        undone.clear()
    }

    fun undo(): Boolean {
        val command = done.removeLastOrNull() ?: return false
        command.undo()
        undone.addLast(command)
        return true
    }

    fun redo(): Boolean {
        val command = undone.removeLastOrNull() ?: return false
        command.execute()
        done.addLast(command)
        return true
    }
}
`,
  tests: String.raw`
fun minSize(n: Long) = Spec<FileEntry> { it.size() >= n }
fun ext(e: String) = Spec<FileEntry> { it.name.substringAfterLast('.', "") == e }

fun main() {
    test("Directory size sums the whole subtree") {
        val src = Directory("src").add(FileEntry("A.kt", 1200)).add(FileEntry("B.kt", 800))
        expectEquals(2500L, Directory("root").add(src).add(FileEntry("README.md", 500)).size())
    }
    test("Specs combine with and, or, not") {
        val sub = Directory("core").add(FileEntry("Engine.kt", 5000)).add(FileEntry("Tiny.kt", 100))
        val root = Directory("root").add(sub).add(FileEntry("Schema.sql", 4500))
        expectEquals(listOf("Engine.kt", "Schema.sql"), root.find(minSize(1000) and (ext("kt") or ext("sql"))).map { it.name })
        expectEquals(listOf("Schema.sql"), root.find(ext("kt").not()).map { it.name })
    }
    test("Adding an ancestor is rejected as a cycle") {
        val child = Directory("child")
        val root = Directory("root").add(child)
        expectThrows<IllegalArgumentException>("cycle") { child.add(root) }
        expectThrows<IllegalArgumentException>("self") { root.add(root) }
    }
    test("Rename undoes and redoes") {
        val f = FileEntry("Draft.kt", 1); val h = History()
        h.run(Rename(f, "Final.kt"))
        expectTrue(h.undo(), "undo should succeed"); expectEquals("Draft.kt", f.name)
        expectTrue(h.redo(), "redo should succeed"); expectEquals("Final.kt", f.name)
    }
    test("A new command clears redo, and empty stacks return false") {
        val f = FileEntry("v1", 1); val h = History()
        expectEquals(false, h.undo())
        h.run(Rename(f, "v2")); h.undo(); h.run(Rename(f, "v3"))
        expectEquals(false, h.redo())
        expectEquals("v3", f.name)
    }
}
`
};
