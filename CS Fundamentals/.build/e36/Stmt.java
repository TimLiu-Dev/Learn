import java.util.List;

// Mini's statements.
public sealed interface Stmt {
    int line();
    record VarDecl(String name, Expr init, int line) implements Stmt {}
    record Assign(String name, Expr value, int line) implements Stmt {}
    record If(Expr cond, List<Stmt> then, List<Stmt> els, int line) implements Stmt {}
    record While(Expr cond, List<Stmt> body, int line) implements Stmt {}
    record Return(Expr value, int line) implements Stmt {}
    record Print(Expr value, int line) implements Stmt {}
}
