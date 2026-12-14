package libsys.application;

import java.util.List;

/** One non-blank, non-comment input line: where it was, its raw text, and its fields. */
public record Event(int lineNumber, String raw, List<String> fields) {}
