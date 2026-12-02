package movix.scenario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ScenariosTest {

    @Test
    void scenariosCoverTheWholeDemandPeriodWithoutGaps() {
        for (long seed = 0; seed < 200; seed++) {
            assertContiguous(Scenarios.randomTraining(seed));
        }
        Scenarios.evaluation().forEach(ScenariosTest::assertContiguous);
    }

    private static void assertContiguous(Scenario scenario) {
        List<DemandSegment> segments = scenario.segments();
        assertEquals(0, segments.getFirst().begin());
        assertEquals(Scenarios.DEMAND_SECONDS, segments.getLast().end());
        for (int i = 1; i < segments.size(); i++) {
            assertEquals(segments.get(i - 1).end(), segments.get(i).begin());
        }
    }

    @Test
    void trainingDemandIsReproducibleAndVaries() {
        assertEquals(Scenarios.randomTraining(9), Scenarios.randomTraining(9));
        assertFalse(
                Scenarios.randomTraining(1).segments().equals(Scenarios.randomTraining(2).segments()));
    }

    @Test
    void trainingDemandStaysInsideItsRange() {
        for (long seed = 0; seed < 500; seed++) {
            for (DemandSegment s : Scenarios.randomTraining(seed).segments()) {
                int total = s.northSouth() + s.eastWest();
                assertTrue(total >= 300 && total <= 1000, "total " + total);
            }
        }
    }

    @Test
    void weightedMeanUsesSegmentDurations() {
        Scenario scenario =
                new Scenario(
                        "x",
                        List.of(new DemandSegment(0, 100, 100, 0), new DemandSegment(100, 400, 500, 0)));
        assertEquals((100 * 100 + 300 * 500) / 400.0, scenario.meanNorthSouth(), 1e-9);
        assertEquals(0.0, scenario.meanEastWest(), 1e-9);
    }

    @Test
    void routeFileExpressesFlowsPerSecond(@TempDir Path directory) throws Exception {
        Path file = directory.resolve("a.rou.xml");
        RouteFileWriter.write(
                new Scenario("x", List.of(new DemandSegment(0, 3600, 360, 720))), file);
        String xml = Files.readString(file);

        // 360 veh/h * 0.8 / 3600 = 0.08; 720 * 0.2 / 3600 = 0.04
        assertTrue(xml.contains("from=\"N_C\" to=\"C_S\" probability=\"0.080000\""));
        assertTrue(xml.contains("from=\"E_C\" to=\"C_N\" probability=\"0.040000\""));
        assertEquals(8, xml.split("<flow").length - 1);
    }

    @Test
    void routesDoNotIncludeLeftTurns(@TempDir Path directory) throws Exception {
        Path file = directory.resolve("a.rou.xml");
        RouteFileWriter.write(Scenarios.balanced(), file);
        String xml = Files.readString(file);
        assertFalse(xml.contains("from=\"N_C\" to=\"C_E\""));
        assertFalse(xml.contains("from=\"S_C\" to=\"C_W\""));
        assertFalse(xml.contains("from=\"E_C\" to=\"C_S\""));
        assertFalse(xml.contains("from=\"W_C\" to=\"C_N\""));
    }
}
