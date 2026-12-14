package chat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** The users file: one `name:iterations:saltBase64:hashBase64` per line (L33's PBKDF2 storage). */
public final class UserStore {
    static final Pattern USER_NAME = Pattern.compile("[a-z0-9_]{1,16}");

    record Credential(int iterations, byte[] salt, byte[] hash) { }

    private final Map<String, Credential> users;
    private final Credential dummy;

    UserStore(Map<String, Credential> users) {
        this.users = Map.copyOf(users);
        int most = users.values().stream().mapToInt(Credential::iterations).max().orElse(600_000);
        // Unknown names are checked against this, so both kinds of failure cost the same (L55).
        this.dummy = new Credential(most, new byte[16], new byte[32]);
    }

    public boolean verify(String name, String password) {
        Credential c = users.getOrDefault(name, dummy);
        boolean matches = MessageDigest.isEqual(pbkdf2(password, c.salt(), c.iterations()), c.hash());
        return matches && users.containsKey(name);
    }

    static byte[] pbkdf2(String password, byte[] salt, int iterations) {
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(new PBEKeySpec(password.toCharArray(), salt, iterations, 256))
                .getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    public static UserStore load(Path path) throws UsageError {
        List<String> lines;
        try {
            lines = Files.readAllLines(path);
        } catch (IOException e) {
            throw new UsageError("cannot read users file " + path);
        }
        Map<String, Credential> users = new HashMap<>();
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i).trim();
            if (line.isEmpty() || line.startsWith("#")) continue;
            String where = path + " line " + (i + 1) + ": ";
            String[] parts = line.split(":", -1);
            if (parts.length != 4) throw new UsageError(where + "expected name:iterations:salt:hash");
            String name = parts[0];
            if (!USER_NAME.matcher(name).matches()) throw new UsageError(where + "bad user name '" + name + "'");
            if (users.containsKey(name)) throw new UsageError(where + "duplicate user '" + name + "'");
            int iterations;
            byte[] salt, hash;
            try {
                iterations = Integer.parseInt(parts[1]);
            } catch (NumberFormatException e) {
                iterations = 0;
            }
            if (iterations <= 0) throw new UsageError(where + "bad iteration count '" + parts[1] + "'");
            try {
                salt = Base64.getDecoder().decode(parts[2]);
                hash = Base64.getDecoder().decode(parts[3]);
            } catch (IllegalArgumentException e) {
                throw new UsageError(where + "salt and hash must be Base64");
            }
            if (hash.length != 32) throw new UsageError(where + "hash must be 32 bytes");
            users.put(name, new Credential(iterations, salt, hash));
        }
        return new UserStore(users);
    }
}
