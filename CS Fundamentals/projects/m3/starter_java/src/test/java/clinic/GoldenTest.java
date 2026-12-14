package clinic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Golden-master tests: the report for every provided log must stay byte-for-byte what the
 * untouched patient printed. This fails until you record the golden files (milestone 1).
 */
class GoldenTest {

    @Test
    void everyReportMatchesTheUntouchedPatients() throws IOException {
        List<File> logs = new ArrayList<>(Arrays.asList(new File("data/edge").listFiles()));
        logs.add(new File("data/small.log"));
        logs.sort(Comparator.comparing(File::getName));
        for (File log : logs) {
            String name = log.getName().replaceFirst("\\.log$", "");
            File golden = new File("src/test/resources/golden/" + name + ".expected");
            if (!golden.exists()) {
                fail("No golden file " + golden.getPath() + " yet. Before changing any code, record what the untouched"
                        + " patient prints:\n  mkdir -p src/test/resources/golden\n  for f in data/small.log data/edge/*.log;"
                        + " do build/install/logreport/bin/logreport \"$f\" > src/test/resources/golden/$(basename \"$f\" .log).expected; done");
            }
            assertEquals(Files.readString(golden.toPath()), Main.runReport(log), "report for " + log.getPath());
        }
    }
}
