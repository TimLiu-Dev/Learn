package libsys.adapters;

import java.util.ArrayList;
import java.util.List;

/**
 * The batch file's CSV dialect, as the legacy parsed it (pinned by characterisation tests):
 * a quote toggles quoting anywhere in a field, "" inside quotes is one quote, every field is
 * trimmed (even inside quotes), and an unclosed quote runs to the end of the line.
 * Not RFC 4180, and that's fine: it's the format the files are written in.
 */
public final class LegacyCsv {

    private LegacyCsv() {
    }

    public static List<String> fields(String line) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                if (quoted && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    cur.append('"');
                    i++;
                } else {
                    quoted = !quoted;
                }
            } else if (c == ',' && !quoted) {
                out.add(cur.toString().trim());
                cur.setLength(0);
            } else {
                cur.append(c);
            }
        }
        out.add(cur.toString().trim());
        return out;
    }
}
