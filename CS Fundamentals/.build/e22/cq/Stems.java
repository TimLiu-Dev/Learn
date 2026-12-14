public class Stems {
    static String stem(String w) {
        String s = w.endsWith("s") && !w.endsWith("ss") ? w.substring(0, w.length() - 1) : w;
        if (s.endsWith("ing")) {
            String rest = s.substring(0, s.length() - 3);
            if (rest.length() >= 3) {
                char last = rest.charAt(rest.length() - 1);
                boolean doubled = last == rest.charAt(rest.length() - 2);
                s = doubled ? rest.substring(0, rest.length() - 1) : rest;
            }
        }
        return s;
    }

    public static void main(String[] args) {
        System.out.println(stem("hopes") + " " + stem("hoping") + " " + stem("hopping"));
    }
}
