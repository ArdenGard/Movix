package movix.scenario;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CaxambuTest {

    @Test
    void criticalFlowRatiosAddUpToTheRequestedLoad() {
        double[] flows = Caxambu.criticalFlows(0.85);
        double y = 0;
        for (double flow : flows) {
            y += flow / Caxambu.SATURATION;
        }
        assertEquals(0.85 * (1 - 15.0 / 90.0), y, 1e-9);
    }

    @Test
    void evaluationHasThreeIncreasingLoads() {
        List<Caxambu.Demand> demands = Caxambu.evaluation();
        assertEquals(3, demands.size());
        assertEquals(0.70, demands.get(0).segments().getFirst().load());
        assertEquals(0.95, demands.get(2).segments().getFirst().load());
    }

    @Test
    void trainingCoversTheWholeHourWithinTheLoadRange() {
        for (long seed = 0; seed < 200; seed++) {
            List<Caxambu.Segment> segments = Caxambu.randomTraining(seed).segments();
            assertEquals(0, segments.getFirst().begin());
            assertEquals(Scenarios.DEMAND_SECONDS, segments.getLast().end());
            for (Caxambu.Segment segment : segments) {
                assertTrue(segment.load() >= 0.40 && segment.load() <= 1.00);
            }
        }
    }

    @Test
    void trainingVariesTheSplitBetweenPhases() {
        double maxMezzalira = 0;
        for (long seed = 0; seed < 200; seed++) {
            for (Caxambu.Segment segment : Caxambu.randomTraining(seed).segments()) {
                Caxambu.Split split = segment.split();
                assertEquals(1.0, split.mezzalira() + split.jarinu() + split.leftTurn(), 1e-9);
                assertTrue(split.leftTurn() >= 0.10);
                maxMezzalira = Math.max(maxMezzalira, split.mezzalira());
            }
        }
        assertTrue(maxMezzalira > 0.60, "Mezzalira nunca passou de " + maxMezzalira);
    }

    @Test
    void trainingIsReproducible() {
        assertEquals(Caxambu.randomTraining(7), Caxambu.randomTraining(7));
    }

    @Test
    void dynamicDemandCoversTheHourWithValidLoadsAndSplits() {
        for (long seed = 0; seed < 200; seed++) {
            List<Caxambu.Segment> segments = Caxambu.dynamic(seed).segments();
            assertTrue(segments.size() >= 3 && segments.size() <= 6);
            assertEquals(0, segments.getFirst().begin());
            assertEquals(Scenarios.DEMAND_SECONDS, segments.getLast().end());
            for (Caxambu.Segment segment : segments) {
                assertTrue(segment.load() >= 0.50 && segment.load() <= 0.95);
                Caxambu.Split split = segment.split();
                assertEquals(1.0, split.mezzalira() + split.jarinu() + split.leftTurn(), 1e-9);
                assertTrue(split.mezzalira() >= 0.10);
                assertTrue(split.jarinu() >= 0.10);
                assertTrue(split.leftTurn() >= 0.10);
            }
        }
    }

    @Test
    void dynamicDemandIsReproducibleAndChangesWithTheSeed() {
        assertEquals(Caxambu.dynamic(7), Caxambu.dynamic(7));
        assertNotEquals(Caxambu.dynamic(7).segments(), Caxambu.dynamic(8).segments());
    }

    @Test
    void meanFlowsOfConstantDemandMatchTheCriticalFlows() {
        Caxambu.Demand constant = Caxambu.evaluation().getFirst();
        assertArrayEquals(
                Caxambu.criticalFlows(0.70), Caxambu.meanCriticalFlows(constant), 1e-9);
    }

    @Test
    void meanFlowsAreWeightedByDuration() {
        Caxambu.Split onlyLeft = new Caxambu.Split(0, 0, 1);
        Caxambu.Split onlyJarinu = new Caxambu.Split(0, 1, 0);
        Caxambu.Demand demand =
                new Caxambu.Demand(
                        "x",
                        List.of(
                                new Caxambu.Segment(0, 900, 0.6, onlyLeft),
                                new Caxambu.Segment(900, 3600, 0.6, onlyJarinu)));
        double total = Caxambu.criticalFlows(0.6)[0] / 0.35;
        assertArrayEquals(
                new double[] {0, total * 0.75, total * 0.25},
                Caxambu.meanCriticalFlows(demand),
                1e-6);
    }

    @Test
    void routeFileHasAllSixMovements(@TempDir Path directory) throws Exception {
        Path file = directory.resolve("r.rou.xml");
        Caxambu.writeRoutes(Caxambu.evaluation().getFirst(), file);
        String xml = Files.readString(file);
        for (String movement :
                List.of(
                        "from=\"M_C\" to=\"W_down\"",
                        "from=\"M_C\" to=\"C_E\"",
                        "from=\"W_up\" to=\"C_E\"",
                        "from=\"W_up\" to=\"C_M\"",
                        "from=\"E_up\" to=\"C_M\"",
                        "from=\"E_up\" to=\"W_down\"")) {
            assertTrue(xml.contains(movement), movement);
        }
    }
}
