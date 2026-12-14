import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

// A tiny GraphQL-style executor: a query parser, resolvers per field, the N+1 problem, and a DataLoader fix.
public class Gql {
    record Sel(String name, List<Sel> children) {}

    static Sel parse(String query) {                         // only names and braces: { books { title } }
        List<String> tokens = new ArrayList<>();
        Matcher m = Pattern.compile("[{}]|\\w+").matcher(query);
        while (m.find()) tokens.add(m.group());
        int[] pos = {0};
        return new Sel("query", selections(tokens, pos));
    }

    static List<Sel> selections(List<String> tokens, int[] pos) {
        if (!tokens.get(pos[0]++).equals("{")) throw new IllegalStateException("expected {");
        List<Sel> out = new ArrayList<>();
        while (!tokens.get(pos[0]).equals("}")) {
            String name = tokens.get(pos[0]++);
            boolean nested = pos[0] < tokens.size() && tokens.get(pos[0]).equals("{");
            out.add(new Sel(name, nested ? selections(tokens, pos) : List.of()));
        }
        pos[0]++;
        return out;
    }

    static int depth(Sel s) {
        return s.children().isEmpty() ? 0 : 1 + s.children().stream().mapToInt(Gql::depth).max().getAsInt();
    }

    // ---- the "database" ----
    record Book(String title, int authorId) {}
    record Author(int id, String name) {}
    static final class Query {}
    static final Query QUERY = new Query();

    static final Map<Integer, Author> AUTHORS = Map.of(1, new Author(1, "Ursula K. Le Guin"), 2, new Author(2, "Frank Herbert"));
    static final List<Book> BOOKS = List.of(new Book("A Wizard of Earthsea", 1), new Book("Dune", 2), new Book("The Dispossessed", 1));
    static final List<String> sql = new ArrayList<>();
    static List<Book> allBooks() { sql.add("SELECT * FROM books"); return BOOKS; }
    static Author authorById(int id) { sql.add("SELECT * FROM authors WHERE id = " + id); return AUTHORS.get(id); }
    static Map<Integer, Author> authorsByIds(List<Integer> ids) {
        sql.add("SELECT * FROM authors WHERE id IN (" + ids.stream().map(String::valueOf).collect(Collectors.joining(", ")) + ")");
        Map<Integer, Author> found = new HashMap<>();
        for (int id : ids) found.put(id, AUTHORS.get(id));
        return found;
    }

    // ---- DataLoader: collect keys during one level ("tick"), fetch them in one batch ----
    record Later(Supplier<Object> get) {}

    static class DataLoader<K, V> {
        private final Function<List<K>, Map<K, V>> batch;
        private final LinkedHashSet<K> queue = new LinkedHashSet<>();   // a set: the same key is fetched once
        private final Map<K, V> cache = new HashMap<>();
        DataLoader(Function<List<K>, Map<K, V>> batch) { this.batch = batch; }
        Later load(K key) { if (!cache.containsKey(key)) queue.add(key); return new Later(() -> cache.get(key)); }
        void dispatch() { if (!queue.isEmpty()) { cache.putAll(batch.apply(new ArrayList<>(queue))); queue.clear(); } }
    }

    // ---- the executor: breadth-first, one level at a time ----
    record Task(Object parent, Sel sel, Map<String, Object> out) {}

    static Map<String, Object> execute(Sel query, Map<String, Function<Object, Object>> resolvers, List<DataLoader<?, ?>> loaders) {
        Map<String, Object> result = new LinkedHashMap<>();
        List<Task> level = new ArrayList<>();
        for (Sel s : query.children()) level.add(new Task(QUERY, s, result));
        while (!level.isEmpty()) {
            List<Object> raw = new ArrayList<>();
            for (Task t : level) raw.add(resolvers.get(t.parent().getClass().getSimpleName() + "." + t.sel().name()).apply(t.parent()));
            loaders.forEach(DataLoader::dispatch);               // end of the tick: one batch per loader
            List<Task> next = new ArrayList<>();
            for (int i = 0; i < level.size(); i++) {
                Object v = raw.get(i) instanceof Later later ? later.get().get() : raw.get(i);
                level.get(i).out().put(level.get(i).sel().name(), shape(v, level.get(i).sel(), next));
            }
            level = next;
        }
        return result;
    }

    static Object shape(Object v, Sel sel, List<Task> next) {
        if (sel.children().isEmpty() || v == null) return v;    // a scalar: execution ends here
        if (v instanceof List<?> list) return list.stream().map(x -> shape(x, sel, next)).toList();
        Map<String, Object> m = new LinkedHashMap<>();
        for (Sel child : sel.children()) next.add(new Task(v, child, m));
        return m;
    }

    static String json(Object v) {
        if (v instanceof Map<?, ?> m) return m.entrySet().stream().map(e -> "\"" + e.getKey() + "\":" + json(e.getValue())).collect(Collectors.joining(",", "{", "}"));
        if (v instanceof List<?> l) return l.stream().map(Gql::json).collect(Collectors.joining(",", "[", "]"));
        if (v instanceof String s) return "\"" + s + "\"";
        return String.valueOf(v);
    }

    public static void main(String[] args) {
        Map<String, Function<Object, Object>> common = new HashMap<>(Map.of(
                "Query.books", q -> allBooks(),
                "Book.title", b -> ((Book) b).title(),
                "Author.name", a -> ((Author) a).name(),
                "Author.books", a -> BOOKS.stream().filter(b -> b.authorId() == ((Author) a).id()).toList()));
        Sel query = parse("{ books { title author { name } } }");

        sql.clear();
        Map<String, Function<Object, Object>> naiveResolvers = new HashMap<>(common);
        naiveResolvers.put("Book.author", b -> authorById(((Book) b).authorId()));
        Map<String, Object> naive = execute(query, naiveResolvers, List.of());
        System.out.println("naive resolvers: " + sql.size() + " queries");
        sql.forEach(s -> System.out.println("  " + s));

        sql.clear();
        DataLoader<Integer, Author> loader = new DataLoader<>(Gql::authorsByIds);
        Map<String, Function<Object, Object>> batchedResolvers = new HashMap<>(common);
        batchedResolvers.put("Book.author", b -> loader.load(((Book) b).authorId()));
        Map<String, Object> batched = execute(query, batchedResolvers, List.of(loader));
        System.out.println("with a DataLoader: " + sql.size() + " queries");
        sql.forEach(s -> System.out.println("  " + s));
        System.out.println("same result: " + naive.equals(batched));
        System.out.println(json(batched));

        Sel evil = parse("{ books { author { books { author { books { title } } } } } }");
        for (Sel q : List.of(query, evil))                       // nesting depth = how many { levels
            System.out.println("depth " + depth(q) + ": " + (depth(q) > 4 ? "rejected before execution (limit 4)" : "allowed"));
    }
}
