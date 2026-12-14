import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.regex.*;
import java.util.stream.*;

// Build a two-layer OCI image by hand: tar layers, sha256 digests, config, manifest. Then unpack it.
public class Image {
    record Entry(String path, String text, int mode) {                       // text == null: a directory
        static Entry dir(String p) { return new Entry(p, null, 0755); }
        static Entry file(String p, String t) { return new Entry(p, t, 0644); }
    }
    record TarEntry(String path, byte[] data) {}                             // data == null: a directory

    // A minimal ustar archive: one 512-byte header per entry, data padded to 512, two zero blocks at the end.
    static byte[] tar(List<Entry> entries) throws IOException {
        var out = new ByteArrayOutputStream();
        for (Entry e : entries) {
            byte[] data = e.text() == null ? new byte[0] : e.text().getBytes(StandardCharsets.UTF_8);
            byte[] h = new byte[512];
            put(h, 0, e.path() + (e.text() == null ? "/" : ""));
            octal(h, 100, 8, e.mode());
            octal(h, 108, 8, 0); octal(h, 116, 8, 0);                        // uid, gid
            octal(h, 124, 12, data.length);
            octal(h, 136, 12, 0);                                             // mtime 0: same bytes every build
            h[156] = (byte) (e.text() == null ? '5' : '0');
            put(h, 257, "ustar\0"); put(h, 263, "00");
            put(h, 148, "        ");                                          // checksum counts its own field as spaces
            int sum = 0;
            for (byte b : h) sum += b & 0xff;
            put(h, 148, String.format("%06o", sum) + "\0 ");
            out.write(h); out.write(data);
            out.write(new byte[(512 - data.length % 512) % 512]);
        }
        out.write(new byte[1024]);
        return out.toByteArray();
    }

    static void put(byte[] h, int at, String s) {
        byte[] b = s.getBytes(StandardCharsets.US_ASCII);
        System.arraycopy(b, 0, h, at, b.length);
    }

    static void octal(byte[] h, int at, int width, long v) {                 // NUL-terminated, zero-padded
        put(h, at, String.format("%0" + (width - 1) + "o", v));
    }

    static List<TarEntry> untar(byte[] bytes) {
        List<TarEntry> entries = new ArrayList<>();
        int at = 0;
        while (at + 512 <= bytes.length && bytes[at] != 0) {
            String name = new String(bytes, at, 100, StandardCharsets.US_ASCII).replace("\0", "");
            int size = Integer.parseInt(new String(bytes, at + 124, 11, StandardCharsets.US_ASCII).replace("\0", "").trim(), 8);
            boolean isDir = bytes[at + 156] == '5';
            String path = name.endsWith("/") ? name.substring(0, name.length() - 1) : name;
            entries.add(new TarEntry(path, isDir ? null : Arrays.copyOfRange(bytes, at + 512, at + 512 + size)));
            at += 512 + (size + 511) / 512 * 512;
        }
        return entries;
    }

    static String sha256(byte[] b) {
        try {
            return "sha256:" + HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(b));
        } catch (Exception e) { throw new IllegalStateException(e); }
    }

    static List<String> chainIds(List<String> diffIds) {                    // OCI config spec: ChainID
        List<String> chain = new ArrayList<>(List.of(diffIds.get(0)));
        for (String diff : diffIds.subList(1, diffIds.size()))
            chain.add(sha256((chain.get(chain.size() - 1) + " " + diff).getBytes(StandardCharsets.UTF_8)));
        return chain;
    }

    static String desc(String mediaType, byte[] blob) {
        return "{\"mediaType\":\"" + mediaType + "\",\"digest\":\"" + sha256(blob) + "\",\"size\":" + blob.length + "}";
    }

    static byte[] store(Path blobs, byte[] b) throws IOException {
        Files.write(blobs.resolve(sha256(b).substring(7)), b);
        return b;
    }

    // Writes an OCI image layout and returns the manifest digest.
    static String buildImage(Path dir, List<byte[]> layers) throws IOException {
        Path blobs = Files.createDirectories(dir.resolve("blobs/sha256"));
        for (byte[] l : layers) store(blobs, l);
        String diffIds = layers.stream().map(l -> "\"" + sha256(l) + "\"").collect(Collectors.joining(","));  // uncompressed: DiffID == digest
        byte[] config = store(blobs, ("{\"architecture\":\"arm64\",\"os\":\"linux\",\"rootfs\":{\"type\":\"layers\",\"diff_ids\":["
            + diffIds + "]}}").getBytes(StandardCharsets.UTF_8));
        String layerDescs = layers.stream().map(l -> desc("application/vnd.oci.image.layer.v1.tar", l)).collect(Collectors.joining(","));
        byte[] manifest = store(blobs, ("{\"schemaVersion\":2,\"mediaType\":\"application/vnd.oci.image.manifest.v1+json\","
            + "\"config\":" + desc("application/vnd.oci.image.config.v1+json", config) + ",\"layers\":[" + layerDescs + "]}")
            .getBytes(StandardCharsets.UTF_8));
        Files.writeString(dir.resolve("index.json"),
            "{\"schemaVersion\":2,\"manifests\":[" + desc("application/vnd.oci.image.manifest.v1+json", manifest) + "]}");
        Files.writeString(dir.resolve("oci-layout"), "{\"imageLayoutVersion\":\"1.0.0\"}");
        return sha256(manifest);
    }

    static byte[] blob(Path dir, String digest) throws IOException {
        byte[] b = Files.readAllBytes(dir.resolve("blobs/sha256/" + digest.substring(7)));
        if (!sha256(b).equals(digest)) throw new IllegalStateException("digest mismatch for " + digest.substring(0, 19) + "…");
        return b;
    }

    // Reads index.json -> manifest -> layers, checks every digest, applies the layers in order.
    static void unpack(Path dir, Path root) throws IOException {
        Pattern digests = Pattern.compile("\"digest\":\"(sha256:[0-9a-f]{64})\"");
        Matcher m = digests.matcher(Files.readString(dir.resolve("index.json")));
        m.find();
        String manifest = new String(blob(dir, m.group(1)), StandardCharsets.UTF_8);
        Matcher layers = digests.matcher(manifest.substring(manifest.indexOf("\"layers\"")));
        while (layers.find()) {
            for (TarEntry e : untar(blob(dir, layers.group(1)))) {
                Path target = root.resolve(e.path());
                String name = target.getFileName().toString();
                if (name.startsWith(".wh.")) deleteRecursively(target.resolveSibling(name.substring(4)));
                else if (e.data() == null) Files.createDirectories(target);
                else { Files.createDirectories(target.getParent()); Files.write(target, e.data()); }
            }
        }
    }

    static void deleteRecursively(Path p) throws IOException {
        if (!Files.exists(p)) return;
        try (Stream<Path> s = Files.walk(p)) {
            for (Path q : s.sorted(Comparator.reverseOrder()).toList()) Files.delete(q);
        }
    }

    public static void main(String[] args) throws IOException {
        Path dir = args.length > 0 ? Path.of(args[0]) : Files.createTempDirectory("img");
        byte[] base = tar(List.of(Entry.dir("bin"), new Entry("bin/hello", "#!/bin/sh\necho hello\n", 0755),
            Entry.dir("etc"), Entry.file("etc/motd", "v1\n"), Entry.file("etc/old.conf", "legacy=true\n")));
        byte[] app = tar(List.of(Entry.dir("app"), Entry.file("app/app.txt", "my app\n"), Entry.dir("etc"),
            Entry.file("etc/motd", "v2\n"), Entry.file("etc/.wh.old.conf", "")));
        Path image = dir.resolve("image");
        System.out.println("manifest " + buildImage(image, List.of(base, app)).substring(0, 19) + "…");
        List<byte[]> layers = List.of(base, app);
        for (int i = 0; i < layers.size(); i++)
            System.out.println("layer " + (i + 1) + "  " + sha256(layers.get(i)).substring(0, 19) + "…  " + layers.get(i).length + " bytes");

        Path root = dir.resolve("rootfs");
        unpack(image, root);
        try (Stream<Path> s = Files.walk(root)) {
            for (Path p : s.filter(Files::isRegularFile).sorted().toList()) {
                List<String> lines = Files.readString(p).trim().lines().toList();
                System.out.println("  /" + root.relativize(p) + "  " + lines.get(lines.size() - 1));
            }
        }

        System.out.println("chain IDs           " + shortIds(chainIds(List.of(sha256(base), sha256(app)))));
        byte[] app2 = tar(List.of(Entry.dir("app"), Entry.file("app/app.txt", "my app, edited\n")));
        System.out.println("edit the app layer  " + shortIds(chainIds(List.of(sha256(base), sha256(app2)))));
        byte[] base2 = tar(List.of(Entry.dir("bin"), new Entry("bin/hello", "#!/bin/sh\necho hi\n", 0755)));
        System.out.println("edit the base layer " + shortIds(chainIds(List.of(sha256(base2), sha256(app)))));

        Path victim = image.resolve("blobs/sha256/" + sha256(app).substring(7));
        byte[] bytes = Files.readAllBytes(victim);
        bytes[600] = 'X';                                                     // tamper with one byte
        Files.write(victim, bytes);
        try { unpack(image, dir.resolve("rootfs2")); }
        catch (IllegalStateException e) { System.out.println("tampered: " + e.getMessage()); }
    }

    static String shortIds(List<String> ids) {
        return ids.stream().map(id -> id.substring(7, 19)).collect(Collectors.joining("  "));
    }
}
