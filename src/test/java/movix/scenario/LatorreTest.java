package movix.scenario;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LatorreTest {

    @Test
    void criticalFlowRatiosAddUpToTheRequestedLoad() {
        double[] flows = Latorre.criticalFlows(0.85, 0.55);
        double y = (flows[0] + flows[1]) / Latorre.SATURATION;
        assertEquals(0.85 * (1 - 20.0 / 90.0), y, 1e-9);
        assertEquals(0.55, flows[0] / (flows[0] + flows[1]), 1e-9);
    }

    @Test
    void phaseFlowsSplitEachAvenueWithoutChangingTheTotal() {
        double[] avenues = Latorre.criticalFlows(0.85, 0.55);
        double[] phases = Latorre.phaseFlows(0.85, 0.55);
        assertEquals(avenues[0], phases[0] + phases[1], 1e-9);
        assertEquals(avenues[1], phases[2] + phases[3], 1e-9);
    }

    /** Mesmo fluxo crítico por faixa nas duas avenidas: a Latorre, com 2 faixas, recebe menos. */
    @Test
    void routeVolumesFollowTheLaneCountOfEachAvenue(@TempDir Path directory) throws Exception {
        Path file = directory.resolve("r.rou.xml");
        Latorre.Demand demand = Latorre.evaluation().getFirst();
        Latorre.writeRoutes(demand, file);
        String xml = Files.readString(file);
        double[] critical = Latorre.criticalFlows(0.70, 0.55);
        assertEquals(critical[0] * 3, perHour(xml, Latorre.NORTH_IN), 0.05);
        assertEquals(critical[1] * 2, perHour(xml, Latorre.EAST_IN), 0.05);
    }

    private static double perHour(String xml, String from) {
        java.util.regex.Matcher m =
                java.util.regex.Pattern.compile(
                                "from=\"" + java.util.regex.Pattern.quote(from)
                                        + "\"[^>]*probability=\"([\\d.]+)\"")
                        .matcher(xml);
        double total = 0;
        while (m.find()) {
            total += Double.parseDouble(m.group(1)) * 3600;
        }
        return total;
    }

    @Test
    void evaluationHasThreeIncreasingLoads() {
        List<Latorre.Demand> demands = Latorre.evaluation();
        assertEquals(3, demands.size());
        assertEquals(0.70, demands.get(0).segments().getFirst().load());
        assertEquals(0.95, demands.get(2).segments().getFirst().load());
    }

    @Test
    void trainingAndDynamicCoverTheHourWithValidLoadsAndSplits() {
        for (long seed = 0; seed < 200; seed++) {
            for (Latorre.Demand demand : List.of(Latorre.randomTraining(seed), Latorre.dynamic(seed))) {
                List<Latorre.Segment> segments = demand.segments();
                assertEquals(0, segments.getFirst().begin());
                assertEquals(Scenarios.DEMAND_SECONDS, segments.getLast().end());
                for (Latorre.Segment segment : segments) {
                    assertTrue(segment.load() >= 0.40 && segment.load() <= 1.00);
                    assertTrue(segment.noveDeJulho() >= 0.20 && segment.noveDeJulho() <= 0.80);
                }
            }
        }
    }

    @Test
    void lightDemoScenarioIsBelowTheEvaluatedLoads() {
        assertEquals(0.50, Latorre.light().segments().getFirst().load());
        assertEquals(0.50, Caxambu.light().segments().getFirst().load());
        assertEquals("leve", Latorre.light().name());
    }

    @Test
    void demandIsReproducibleAndChangesWithTheSeed() {
        assertEquals(Latorre.dynamic(7), Latorre.dynamic(7));
        assertNotEquals(Latorre.dynamic(7).segments(), Latorre.dynamic(8).segments());
        assertEquals(Latorre.randomTraining(7), Latorre.randomTraining(7));
    }

    @Test
    void meanFlowsOfConstantDemandMatchTheCriticalFlows() {
        assertArrayEquals(
                Latorre.phaseFlows(0.70, 0.55),
                Latorre.meanCriticalFlows(Latorre.evaluation().getFirst()),
                1e-9);
    }

    @Test
    void routeFileHasAllowedMovementsOnly(@TempDir Path directory) throws Exception {
        Path file = directory.resolve("r.rou.xml");
        Latorre.writeRoutes(Latorre.evaluation().getFirst(), file);
        String xml = Files.readString(file);
        String[][] allowed = {
            {Latorre.NORTH_IN, Latorre.NORTH_OUT},
            {Latorre.NORTH_IN, Latorre.EAST_OUT},
            {Latorre.NORTH_IN, Latorre.WEST_OUT},
            {Latorre.SOUTH_IN, Latorre.SOUTH_OUT},
            {Latorre.SOUTH_IN, Latorre.WEST_OUT},
            {Latorre.EAST_IN, Latorre.EAST_OUT},
            {Latorre.EAST_IN, Latorre.SOUTH_OUT},
            {Latorre.EAST_IN, Latorre.NORTH_OUT},
            {Latorre.WEST_IN, Latorre.WEST_OUT},
            {Latorre.WEST_IN, Latorre.NORTH_OUT}
        };
        for (String[] movement : allowed) {
            String text = "from=\"" + movement[0] + "\" to=\"" + movement[1] + "\"";
            assertTrue(xml.contains(text), text);
        }
        assertEquals(10, xml.split("<flow ", -1).length - 1);
        // Conversões proibidas no OpenStreetMap.
        assertFalse(
                xml.contains(
                        "from=\"" + Latorre.SOUTH_IN + "\" to=\"" + Latorre.EAST_OUT + "\""));
        assertFalse(
                xml.contains(
                        "from=\"" + Latorre.WEST_IN + "\" to=\"" + Latorre.SOUTH_OUT + "\""));
    }
}
