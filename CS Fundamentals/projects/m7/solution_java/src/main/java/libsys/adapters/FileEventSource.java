package libsys.adapters;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Consumer;
import libsys.application.Event;
import libsys.application.EventSource;

/** Driven adapter: events from a UTF-8 file. Blank lines and # comments are skipped but still counted. */
public final class FileEventSource implements EventSource {

    private final Path path;

    private FileEventSource(Path path) {
        this.path = path;
    }

    /** Fails early, before any output, if the file can't be read (as the legacy did). */
    public static FileEventSource open(Path path) throws IOException {
        if (!Files.isRegularFile(path) || !Files.isReadable(path)) {
            throw new IOException("cannot read " + path);
        }
        return new FileEventSource(path);
    }

    @Override
    public void forEach(Consumer<Event> handler) {
        int lineNumber = 0;
        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    continue;
                }
                handler.accept(new Event(lineNumber, line, LegacyCsv.fields(line)));
            }
        } catch (IOException e) {
            throw new UncheckedIOException("read failed at line " + lineNumber + ": " + e.getMessage(), e);
        }
    }
}
