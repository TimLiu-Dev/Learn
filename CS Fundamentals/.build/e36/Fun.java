import java.util.List;

public record Fun(String name, List<Param> params, String ret, List<Stmt> body, int line) {
    public record Param(String name, String type) {}
}
