// Mini's expressions. Every node remembers its line, for error messages.
public sealed interface Expr {
    int line();
    record IntLit(int value, int line) implements Expr {}
    record BoolLit(boolean value, int line) implements Expr {}
    record Name(String name, int line) implements Expr {}
    record Unary(String op, Expr operand, int line) implements Expr {}
    record Binary(String op, Expr left, Expr right, int line) implements Expr {}
    record Call(String name, java.util.List<Expr> args, int line) implements Expr {}
}
