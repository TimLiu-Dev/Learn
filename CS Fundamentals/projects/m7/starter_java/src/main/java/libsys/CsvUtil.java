package libsys;

import java.util.ArrayList;

/**
 * CSV helpers. Handles quotes properly (RFC 4180).
 */
public class CsvUtil {

    public static String[] parseLine(String line) {
        ArrayList<String> out = new ArrayList<String>();
        StringBuffer cur = new StringBuffer();
        boolean inQ = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                if (inQ && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    cur.append('"');
                    i++;
                } else {
                    inQ = !inQ;
                }
            } else if (c == ',' && !inQ) {
                out.add(cur.toString().trim());
                cur = new StringBuffer();
            } else {
                cur.append(c);
            }
        }
        out.add(cur.toString().trim());
        return out.toArray(new String[0]);
    }

    // quick version for when we know there are no quotes
    public static String[] split(String line) {
        return line.split(",");
    }

    // TODO remove? not used since 2.0
    public static String quote(String s) {
        if (s.indexOf(',') >= 0 || s.indexOf('"') >= 0) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }
}
