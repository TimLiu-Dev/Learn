// Semantic analysis: resolve every name to its declaration and give every expression a type.
import java.util.IdentityHashMap

class Checker(private val funs: List<Fun>) {
    val errors = mutableListOf<String>()
    val types = IdentityHashMap<Expr, String>()                  // per node, not per equal-looking node
    private val sigs = LinkedHashMap<String, Fun>()
    private val scopes = ArrayDeque<HashMap<String, String>>()   // innermost block last: name -> type
    private lateinit var current: Fun

    fun check(): List<String> {
        for (f in funs) if (sigs.putIfAbsent(f.name, f) != null) error(f.line, "function '${f.name}' is already defined")
        val main = sigs["main"]                                  // pass 1 collected every signature, so calls
        if (main == null || main.params.isNotEmpty() || main.ret != "int")   // may come before definitions
            error(1, "expected fun main(): int")
        for (f in funs) {
            current = f
            scopes.clear()
            scopes.addLast(HashMap())
            for (p in f.params) { knownType(p.type, f.line); declare(p.name, p.type, f.line) }
            knownType(f.ret, f.line)
            f.body.forEach(::stmt)
            if (!alwaysReturns(f.body)) error(f.line, "function '${f.name}' can reach its end without returning")
        }
        return errors
    }

    private fun error(line: Int, msg: String) { errors += "line $line: $msg" }
    private fun knownType(t: String, line: Int) { if (t != "int" && t != "bool") error(line, "unknown type '$t'") }

    private fun declare(name: String, type: String, line: Int) {
        if (scopes.last().putIfAbsent(name, type) != null) error(line, "'$name' is already declared in this block")
    }
    private fun lookup(name: String): String? = scopes.reversed().firstNotNullOfOrNull { it[name] }

    private fun block(stmts: List<Stmt>) {
        scopes.addLast(HashMap())
        stmts.forEach(::stmt)
        scopes.removeLast()
    }

    private fun stmt(s: Stmt) {
        when (s) {
            is VarDecl -> declare(s.name, expr(s.init), s.line)
            is Assign -> {
                val t = lookup(s.name) ?: return error(s.line, "assignment to undeclared variable '${s.name}'")
                expect(expr(s.value), t, s.line, "variable '${s.name}'")
            }
            is If -> { expect(expr(s.cond), "bool", s.line, "an if condition"); block(s.then); block(s.els) }
            is While -> { expect(expr(s.cond), "bool", s.line, "a while condition"); block(s.body) }
            is Return -> expect(expr(s.value), current.ret, s.line, "the result of '${current.name}'")
            is Print -> expr(s.value)
        }
    }

    private fun expect(actual: String, wanted: String, line: Int, what: String) {
        if (actual != wanted && actual != "?") error(line, "$what needs $wanted, not $actual")
    }

    // Returns the expression's type, or "?" after an error (so one mistake isn't reported five times).
    private fun expr(e: Expr): String = when (e) {
        is IntLit -> "int"
        is BoolLit -> "bool"
        is Name -> lookup(e.name) ?: "?".also { error(e.line, "undefined variable '${e.name}'") }
        is Unary -> {
            val want = if (e.op == "-") "int" else "bool"
            expect(expr(e.operand), want, e.line, "operator ${e.op}")
            want
        }
        is Binary -> {
            val l = expr(e.left)
            val r = expr(e.right)
            when (e.op) {
                "==", "!=" -> { if (l != r && l != "?" && r != "?") error(e.line, "cannot compare $l with $r"); "bool" }
                "<", "<=", ">", ">=" -> { expect(l, "int", e.line, "operator ${e.op}"); expect(r, "int", e.line, "operator ${e.op}"); "bool" }
                else -> { expect(l, "int", e.line, "operator ${e.op}"); expect(r, "int", e.line, "operator ${e.op}"); "int" }
            }
        }
        is Call -> {
            val f = sigs[e.name]
            val argTypes = e.args.map(::expr)
            when {
                f == null -> "?".also { error(e.line, "undefined function '${e.name}'") }
                f.params.size != e.args.size -> f.ret.also { error(e.line, "'${e.name}' takes ${f.params.size} argument(s), not ${e.args.size}") }
                else -> f.ret.also {
                    f.params.zip(argTypes).forEach { (p, t) -> expect(t, p.type, e.line, "parameter '${p.name}' of '${e.name}'") }
                }
            }
        }
    }.also { types[e] = it }

    // Conservative, like javac's "missing return statement": a while loop never counts as returning.
    private fun alwaysReturns(stmts: List<Stmt>): Boolean = stmts.any {
        it is Return || (it is If && alwaysReturns(it.then) && alwaysReturns(it.els))
    }
}
