import java.util.*;
import java.util.regex.*;

// Mini's front end: tokens and a recursive-descent parser (L54's techniques, one size up).
//   program := fun*                      fun   := "fun" NAME "(" params? ")" ":" TYPE block
//   block   := "{" stmt* "}"             stmt  := "var" NAME "=" expr ";" | NAME "=" expr ";" | "print" "(" expr ")" ";"
//            | "if" "(" expr ")" block ("else" block)? | "while" "(" expr ")" block | "return" expr ";"
//   expr    := sum (("==" | "!=" | "<" | "<=" | ">" | ">=") sum)?     sum := term (("+" | "-") term)*
//   term    := unary (("*" | "/" | "%") unary)*     unary := ("-" | "!") unary | atom
//   atom    := INT | "true" | "false" | NAME | NAME "(" args? ")" | "(" expr ")"
public class Parser {
    record Tok(String text, int line) {}

    private static final String TOKEN = "\\d+|[A-Za-z_]\\w*|==|!=|<=|>=|[-+*/%<>=!(){},;:]";
    private final List<Tok> toks;
    private int i = 0;

    Parser(List<Tok> toks) { this.toks = toks; }

    static List<Tok> lex(String src) {
        List<Tok> toks = new ArrayList<>();
        String[] lines = src.split("\n", -1);
        for (int n = 0; n < lines.length; n++) {
            String code = lines[n].split("//", 2)[0];
            Matcher m = Pattern.compile("\\s*(" + TOKEN + ")").matcher(code);
            while (m.find()) toks.add(new Tok(m.group(1), n + 1));
            if (!code.replaceAll(TOKEN + "|\\s", "").isEmpty())
                throw new CompileError("line " + (n + 1) + ": unexpected character in '" + code.trim() + "'");
        }
        toks.add(new Tok("<eof>", lines.length));
        return toks;
    }

    public static List<Fun> parse(String src) { return new Parser(lex(src)).program(); }

    private String peek() { return toks.get(i).text(); }
    private Tok next() { return toks.get(i++); }
    private Tok eat(String s) {
        if (peek().equals(s)) return next();
        throw new CompileError("line " + toks.get(i).line() + ": expected '" + s + "' but found '" + peek() + "'");
    }
    private String name() {
        Tok t = next();
        if (!Character.isLetter(t.text().charAt(0))) throw new CompileError("line " + t.line() + ": expected a name but found '" + t.text() + "'");
        return t.text();
    }

    List<Fun> program() {
        List<Fun> funs = new ArrayList<>();
        while (!peek().equals("<eof>")) funs.add(function());
        return funs;
    }

    private Fun function() {
        int line = eat("fun").line();
        String name = name();
        eat("(");
        List<Fun.Param> params = new ArrayList<>();
        while (!peek().equals(")")) {
            if (!params.isEmpty()) eat(",");
            String p = name();
            eat(":");
            params.add(new Fun.Param(p, name()));
        }
        eat(")");
        eat(":");
        String ret = name();
        return new Fun(name, params, ret, block(), line);
    }

    private List<Stmt> block() {
        eat("{");
        List<Stmt> stmts = new ArrayList<>();
        while (!peek().equals("}")) stmts.add(stmt());
        eat("}");
        return stmts;
    }

    private Stmt stmt() {
        int line = toks.get(i).line();
        switch (peek()) {
            case "var" -> { next(); String n = name(); eat("="); Expr e = expr(); eat(";"); return new Stmt.VarDecl(n, e, line); }
            case "print" -> { next(); eat("("); Expr e = expr(); eat(")"); eat(";"); return new Stmt.Print(e, line); }
            case "return" -> { next(); Expr e = expr(); eat(";"); return new Stmt.Return(e, line); }
            case "while" -> { next(); eat("("); Expr c = expr(); eat(")"); return new Stmt.While(c, block(), line); }
            case "if" -> {
                next(); eat("("); Expr c = expr(); eat(")");
                List<Stmt> then = block();
                List<Stmt> els = List.of();
                if (peek().equals("else")) { next(); els = block(); }
                return new Stmt.If(c, then, els, line);
            }
            default -> { String n = name(); eat("="); Expr e = expr(); eat(";"); return new Stmt.Assign(n, e, line); }
        }
    }

    private Expr expr() {
        Expr left = sum();
        if (!Set.of("==", "!=", "<", "<=", ">", ">=").contains(peek())) return left;
        Tok op = next();
        return new Expr.Binary(op.text(), left, sum(), op.line());
    }
    private Expr sum() {
        Expr e = term();
        while (peek().equals("+") || peek().equals("-")) { Tok op = next(); e = new Expr.Binary(op.text(), e, term(), op.line()); }
        return e;
    }
    private Expr term() {
        Expr e = unary();
        while (peek().equals("*") || peek().equals("/") || peek().equals("%")) { Tok op = next(); e = new Expr.Binary(op.text(), e, unary(), op.line()); }
        return e;
    }
    private Expr unary() {
        if (peek().equals("-") || peek().equals("!")) { Tok op = next(); return new Expr.Unary(op.text(), unary(), op.line()); }
        return atom();
    }

    private Expr atom() {
        Tok t = next();
        String s = t.text();
        if (s.equals("(")) { Expr e = expr(); eat(")"); return e; }
        if (s.equals("true") || s.equals("false")) return new Expr.BoolLit(s.equals("true"), t.line());
        if (Character.isDigit(s.charAt(0))) {
            try { return new Expr.IntLit(Integer.parseInt(s), t.line()); }
            catch (NumberFormatException e) { throw new CompileError("line " + t.line() + ": number too large"); }
        }
        if (Character.isLetter(s.charAt(0)) && peek().equals("(")) {
            next();
            List<Expr> args = new ArrayList<>();
            while (!peek().equals(")")) { if (!args.isEmpty()) eat(","); args.add(expr()); }
            eat(")");
            return new Expr.Call(s, args, t.line());
        }
        if (Character.isLetter(s.charAt(0))) return new Expr.Name(s, t.line());
        throw new CompileError("line " + t.line() + ": unexpected '" + s + "'");
    }
}
