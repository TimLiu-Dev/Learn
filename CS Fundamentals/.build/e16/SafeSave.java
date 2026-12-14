import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.*;
import java.util.stream.Stream;
import static java.nio.file.StandardOpenOption.*;

// Replace a file so that after a crash you see the old contents or the new, never half of each.
public class SafeSave {
    static void saveAtomically(Path target, String text) throws IOException {
        Path tmp = target.resolveSibling(target.getFileName() + ".tmp");
        try (FileChannel ch = FileChannel.open(tmp, CREATE, TRUNCATE_EXISTING, WRITE)) {
            ch.write(ByteBuffer.wrap(text.getBytes()));
            ch.force(true);                                    // 1. the new bytes reach the device
        }
        Files.move(tmp, target, StandardCopyOption.ATOMIC_MOVE);  // 2. one rename: old name or new, nothing between
        try (FileChannel dir = FileChannel.open(target.getParent(), READ)) {
            dir.force(true);                                   // 3. fsync the directory: the rename itself
        }
    }

    public static void main(String[] args) throws IOException {
        Path dir = Files.createTempDirectory("safesave");
        Path target = dir.resolve("settings.json");
        saveAtomically(target, "{\"theme\":\"dark\"}");       // warm-up, and the file now exists
        int n = 50;
        long start = System.nanoTime();
        for (int i = 0; i < n; i++) saveAtomically(target, "{\"theme\":\"dark\",\"n\":" + i + "}");
        double ms = (System.nanoTime() - start) / 1e6 / n;
        System.out.println("final contents: " + Files.readString(target));
        try (Stream<Path> s = Files.list(dir)) {
            System.out.println("leftover files: " + s.map(p -> p.getFileName().toString()).toList());
        }
        System.out.printf("about %.1f ms per safe save%n", ms);
        Files.delete(target); Files.delete(dir);
    }
}
