package movix.sim;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import movix.control.ActuatedController;
import movix.control.FixedTimeController;
import movix.env.Intersection;
import movix.eval.EpisodeMetrics;
import movix.eval.Evaluator;
import movix.scenario.Caxambu;
import movix.scenario.DemandSegment;
import movix.scenario.Latorre;
import movix.scenario.RouteFileWriter;
import movix.scenario.Scenario;
import movix.scenario.Scenarios;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Usa o SUMO real: confere a ligação entre Java, rede e semáforo. */
class SumoIntegrationTest {

    private static final Path NETWORK = Path.of("sumo", "intersection.net.xml");

    private static List<int[]> simulate(Path routes, long seed, String state, int seconds) {
        List<int[]> history = new ArrayList<>();
        try (LibsumoSimulator simulator = new LibsumoSimulator(NETWORK)) {
            simulator.start(new SimulationRun(seed, routes, null));
            simulator.setSignalState(state);
            for (int i = 0; i < seconds; i++) {
                simulator.step();
                history.add(simulator.haltedPerApproach());
            }
        }
        return history;
    }

    @Test
    void redApproachesQueueAndGreenApproachesFlow(@TempDir Path directory) {
        Path routes = directory.resolve("r.rou.xml");
        RouteFileWriter.write(
                new Scenario("x", List.of(new DemandSegment(0, 300, 600, 600))), routes);

        int[] last = simulate(routes, 1, "GGrrGGrr", 200).getLast();

        assertEquals(0, last[0], "Norte verde");
        assertEquals(0, last[1], "Sul verde");
        assertTrue(last[2] > 5, "Leste vermelho: " + last[2]);
        assertTrue(last[3] > 5, "Oeste vermelho: " + last[3]);
    }

    @Test
    void detectorCountsOnlyVehiclesCloseToTheStopLine(@TempDir Path directory) {
        Path routes = directory.resolve("r.rou.xml");
        RouteFileWriter.write(
                new Scenario("x", List.of(new DemandSegment(0, 300, 900, 900))), routes);

        try (LibsumoSimulator simulator = new LibsumoSimulator(NETWORK)) {
            simulator.start(new SimulationRun(1, routes, null));
            simulator.setSignalState("rrrrrrrr");
            simulator.step();
            assertArrayEquals(new int[4], simulator.nearStopLine(30));

            for (int i = 0; i < 200; i++) {
                simulator.step();
            }
            int[] halted = simulator.haltedPerApproach();
            int[] near = simulator.nearStopLine(30);
            for (int i = 0; i < 4; i++) {
                assertTrue(halted[i] > 5, "fila maior que o alcance: " + halted[i]);
                assertTrue(near[i] >= 3 && near[i] <= 5, "30 m cabem cerca de 4: " + near[i]);
            }
        }
    }

    @Test
    void sameSeedIsIdenticalAndDifferentSeedDiffers(@TempDir Path directory) {
        Path routes = directory.resolve("r.rou.xml");
        RouteFileWriter.write(Scenarios.balanced(), routes);

        int[] a = simulate(routes, 5, "rrrrrrrr", 300).getLast();
        int[] b = simulate(routes, 5, "rrrrrrrr", 300).getLast();
        int[] c = simulate(routes, 6, "rrrrrrrr", 300).getLast();

        assertArrayEquals(a, b);
        assertFalse(java.util.Arrays.equals(a, c));
    }

    @Test
    void caxambuFreeFlowLaneKeepsMovingWhileOtherLanesQueue(@TempDir Path directory) {
        Intersection caxambu = Intersection.caxambu();
        Path routes = directory.resolve("r.rou.xml");
        Caxambu.writeRoutes(Caxambu.evaluation().get(1), routes);

        try (LibsumoSimulator simulator =
                new LibsumoSimulator(
                        Path.of("sumo", "caxambu.net.xml"),
                        caxambu.trafficLight(),
                        caxambu.lanes())) {
            simulator.start(new SimulationRun(1, routes, null));
            simulator.setSignalState("GGrrrr"); // fase 3: Mezzalira e sentido Jarinu no vermelho
            int freeLaneHalted = 0;
            for (int i = 0; i < 300; i++) {
                simulator.step();
                freeLaneHalted = Math.max(freeLaneHalted, simulator.haltedPerApproach()[0]);
            }
            int[] halted = simulator.haltedPerApproach();
            assertTrue(halted[4] > 5, "Mezzalira no vermelho: " + halted[4]);
            assertTrue(halted[3] + halted[6] > 5, "sentido Jarinu no vermelho");
            assertEquals(0, freeLaneHalted, "sentido Centro em frente nunca para");
        }
    }

    @Test
    void caxambuEvaluationFinishesEveryTrip(@TempDir Path directory) {
        Intersection caxambu = Intersection.caxambu();
        try (LibsumoSimulator simulator =
                new LibsumoSimulator(
                        Path.of("sumo", "caxambu.net.xml"),
                        caxambu.trafficLight(),
                        caxambu.lanes())) {
            Caxambu.Demand demand = Caxambu.evaluation().getFirst();
            EpisodeMetrics metrics =
                    new Evaluator(simulator, directory, caxambu)
                            .run(
                                    new FixedTimeController(
                                            "x",
                                            new int[] {20, 25, 15},
                                            caxambu.firstPhaseIndex()),
                                    demand.name(),
                                    file -> Caxambu.writeRoutes(demand, file),
                                    1);
            assertEquals(0, metrics.unfinished());
            assertTrue(metrics.throughput() > 1000, "vazão: " + metrics.throughput());
        }
    }

    @Test
    void latorrePeakWithTheActuatedRuleFinishesEveryTrip(@TempDir Path directory) {
        Intersection latorre = Intersection.latorre();
        try (LibsumoSimulator simulator =
                new LibsumoSimulator(
                        Path.of("sumo", "latorre.net.xml"),
                        latorre.trafficLight(),
                        latorre.lanes())) {
            Latorre.Demand peak = Latorre.evaluation().get(2);
            EpisodeMetrics metrics =
                    new Evaluator(simulator, directory, latorre)
                            .run(
                                    new ActuatedController(latorre),
                                    peak.name(),
                                    file -> Latorre.writeRoutes(peak, file),
                                    1);
            assertEquals(0, metrics.unfinished());
            assertTrue(metrics.throughput() > 4000, "vazão: " + metrics.throughput());
        }
    }

    @Test
    void latorreLeftTurnFromTheSouthWaitsInTheMedianDuringTheAvenuePhase(
            @TempDir Path directory) {
        Intersection latorre = Intersection.latorre();
        Path routes = directory.resolve("r.rou.xml");
        Latorre.writeRoutes(Latorre.evaluation().get(1), routes);
        try (LibsumoSimulator simulator =
                new LibsumoSimulator(
                        Path.of("sumo", "latorre.net.xml"),
                        latorre.trafficLight(),
                        latorre.lanes())) {
            simulator.start(new SimulationRun(1, routes, null));
            simulator.setSignalState(latorre.greens().get(0));
            int medianQueue = 0;
            for (int i = 0; i < 300; i++) {
                simulator.step();
                int[] halted = simulator.haltedPerApproach();
                medianQueue = Math.max(medianQueue, halted[12] + halted[13]);
            }
            int[] halted = simulator.haltedPerApproach();
            int[] near = simulator.nearStopLine(30);
            assertTrue(medianQueue > 0, "quem vira à esquerda espera no canteiro");
            assertTrue(halted[6] + halted[7] > 10, "Latorre leste no vermelho");
            // O trecho final da Latorre leste é curto; o detector tem de ver a fila no anterior.
            for (int lane = 6; lane <= 7; lane++) {
                assertTrue(near[lane] >= 3, "30 m da Latorre leste, faixa " + lane + ": " + near[lane]);
            }
        }
    }

    @Test
    void evaluationProducesConsistentMetrics(@TempDir Path directory) {
        try (LibsumoSimulator simulator = new LibsumoSimulator(NETWORK)) {
            EpisodeMetrics metrics =
                    new Evaluator(simulator, directory)
                            .run(new FixedTimeController("x", 15, 15), Scenarios.balanced(), 1);

            // 4 aproximações * 450 veh/h em 1 h
            assertEquals(1800, metrics.throughput(), 150);
            assertEquals(0, metrics.unfinished());
            assertTrue(metrics.averageWaiting() > 0);
            assertEquals(metrics.totalWaiting() / 3600.0, metrics.averageQueue(), 1e-9);
        }
    }
}
