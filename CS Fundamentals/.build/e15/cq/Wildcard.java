public class Wildcard {
    public static void main(String[] args) {
        String pattern = "*.example.com";
        String regex = pattern.replace(".", "\\.").replace("*", ".*");   // a home-made hostname check
        StringBuilder out = new StringBuilder();
        for (String host : new String[] { "api.example.com", "example.com", "a.b.example.com" })
            out.append(host.matches(regex)).append(' ');
        System.out.println(out.toString().trim());
    }
}
