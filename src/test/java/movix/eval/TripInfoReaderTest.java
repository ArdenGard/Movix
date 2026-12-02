package movix.eval;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class TripInfoReaderTest {

    @Test
    void sumsWaitingAndDepartDelayAndCountsUnfinished(@TempDir Path directory) throws Exception {
        Path file = directory.resolve("t.xml");
        Files.writeString(
                file,
                """
                <tripinfos>
                  <tripinfo id="a" arrival="40.00" waitingTime="10.00" departDelay="2.00"/>
                  <tripinfo id="b" arrival="-1" waitingTime="20.00" departDelay="4.00"/>
                </tripinfos>
                """);

        TripInfoReader.Summary summary = TripInfoReader.read(file);
        assertEquals(2, summary.vehicles());
        assertEquals(36.0, summary.totalDelay(), 1e-9);
        assertEquals(1, summary.unfinished());
        assertEquals(18.0, summary.averageDelay(), 1e-9);
    }

    @Test
    void emptyReportHasZeroAverage(@TempDir Path directory) throws Exception {
        Path file = directory.resolve("t.xml");
        Files.writeString(file, "<tripinfos></tripinfos>");
        assertEquals(0.0, TripInfoReader.read(file).averageDelay());
    }
}
