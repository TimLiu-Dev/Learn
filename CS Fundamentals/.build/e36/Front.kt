// Mini's front end: tokens, a syntax tree and a recursive-descent parser (L54's techniques, one size up).
//   program := fun*                      fun   := "fun" NAME "(" params? ")" ":" TYPE block
//   block   := "{" stmt* "}"             stmt  := "var" NAME "=" expr ";" | NAME "=" expr ";" | "print" "(" expr ")" ";"
//            | "if" "(" expr ")" block ("else" block)? | "while" "(" expr ")" block | "return" expr ";"
//   expr    := sum (("==" | "!=" | "<" | "<=" | ">" | ">=") sum)?     sum := term (("+" | "-") term)*
//   term    := unary (("*" | "/" | "%") unary)*     unary := ("-" | "!") unary | atom
//   atom    := INT | "true" | "false" | NAME | NAME "(" args? ")" | "(" expr ")"
class CompileError(message: String) : Exception(message)

data class Tok(val text: String, val line: Int)

sealed interface Expr { val line: Int }
data class IntLit(val value: Int, override val line: Int) : Expr
data class BoolLit(val value: Boolean, override val line: Int) : Expr
data class Name(val name: String, override val line: Int) : Expr
data class Unary(val op: String, val operand: Expr, override val line: Int) : Expr
data class Binary(val op: String, val left: Expr, val right: Expr, override val line: Int) : Expr
data class Call(val name: String, val args: List<Expr>, override val line: Int) : Expr

sealed interface Stmt { val line: Int }
data class VarDecl(val name: String, val init: Expr, override val line: Int) : Stmt
data class Assign(val name: String, val value: Expr, override val line: Int) : Stmt
data class If(val cond: Expr, val then: List<Stmt>, val els: List<Stmt>, override val line: Int) : Stmt
data class While(val cond: Expr, val body: List<Stmt>, override val line: Int) : Stmt
data class Return(val value: Expr, override val line: Int) : Stmt
data class Print(val value: Expr, override val line: Int) : Stmt

data class Param(val name: String, val type: String)
data class Fun(val name: String, val params: List<Param>, val ret: String, val body: List<Stmt>, val line: Int)

fun lex(src: String): List<Tok> {
    val toks = mutableListOf<Tok>()
    src.lines().forEachIndexed { i, text ->
        val code = text.substringBefore("//")
        for (m in Regex("""\s*(\d+|[A-Za-z_]\w*|==|!=|<=|>=|[-+*/%<>=!(){},;:])""").findAll(code)) toks += Tok(m.groupValues[1], i + 1)
        if (code.replace(Regex("""\d+|[A-Za-z_]\w*|==|!=|<=|>=|[-+*/%<>=!(){},;:]|\s"""), "").isNotEmpty())
            throw CompileError("line ${i + 1}: unexpected character in '${code.trim()}'")
    }
    return toks + Tok("<eof>", src.lines().size)
}

class Parser(private val toks: List<Tok>) {
    private var i = 0
    private val peek get() = toks[i].text
    private fun next() = toks[i++]
    private fun eat(s: String): Tok = if (peek == s) next() else throw CompileError("line ${toks[i].line}: expected '$s' but found '$peek'")
    private fun name(): String = next().also { if (!it.text[0].isLetter()) throw CompileError("line ${it.line}: expected a name but found '${it.text}'") }.text

    fun program(): List<Fun> = buildList { while (peek != "<eof>") add(function()) }

    private fun function(): Fun {
        val line = eat("fun").line
        val name = name()
        eat("(")
        val params = mutableListOf<Param>()
        while (peek != ")") {
            if (params.isNotEmpty()) eat(",")
            val p = name(); eat(":"); params += Param(p, name())
        }
        eat(")"); eat(":")
        val ret = name()
        return Fun(name, params, ret, block(), line)
    }

    private fun block(): List<Stmt> {
        eat("{")
        return buildList { while (peek != "}") add(stmt()) }.also { eat("}") }
    }

    private fun stmt(): Stmt {
        val line = toks[i].line
        return when (peek) {
            "var" -> { next(); val n = name(); eat("="); VarDecl(n, expr(), line).also { eat(";") } }
            "print" -> { next(); eat("("); val e = expr(); eat(")"); eat(";"); Print(e, line) }
            "return" -> { next(); Return(expr(), line).also { eat(";") } }
            "while" -> { next(); eat("("); val c = expr(); eat(")"); While(c, block(), line) }
            "if" -> {
                next(); eat("("); val c = expr(); eat(")")
                val then = block()
                If(c, then, if (peek == "else") { next(); block() } else emptyList(), line)
            }
            else -> { val n = name(); eat("="); Assign(n, expr(), line).also { eat(";") } }
        }
    }

    private fun expr(): Expr {
        val left = sum()
        if (peek !in setOf("==", "!=", "<", "<=", ">", ">=")) return left
        val op = next()
        return Binary(op.text, left, sum(), op.line)
    }
    private fun sum(): Expr {
        var e = term()
        while (peek == "+" || peek == "-") { val op = next(); e = Binary(op.text, e, term(), op.line) }
        return e
    }
    private fun term(): Expr {
        var e = unary()
        while (peek == "*" || peek == "/" || peek == "%") { val op = next(); e = Binary(op.text, e, unary(), op.line) }
        return e
    }
    private fun unary(): Expr =
        if (peek == "-" || peek == "!") next().let { Unary(it.text, unary(), it.line) } else atom()

    private fun atom(): Expr {
        val t = next()
        return when {
            t.text == "(" -> expr().also { eat(")") }
            t.text == "true" || t.text == "false" -> BoolLit(t.text == "true", t.line)
            t.text[0].isDigit() -> IntLit(t.text.toIntOrNull() ?: throw CompileError("line ${t.line}: number too large"), t.line)
            t.text[0].isLetter() && peek == "(" -> {
                next()
                val args = mutableListOf<Expr>()
                while (peek != ")") { if (args.isNotEmpty()) eat(","); args += expr() }
                eat(")")
                Call(t.text, args, t.line)
            }
            t.text[0].isLetter() -> Name(t.text, t.line)
            else -> throw CompileError("line ${t.line}: unexpected '${t.text}'")
        }
    }
}

fun parse(src: String): List<Fun> = Parser(lex(src)).program()
