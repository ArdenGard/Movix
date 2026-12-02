package movix.env;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.IntFunction;
import movix.rl.StepResult;
import movix.sim.FakeSimulator;
import movix.sim.SimulationRun;
import org.junit.jupiter.api.Test;

class TrafficLightEnvTest {

    // Escala explícita: os valores esperados não mudam quando a calibração muda.
    private static final EnvConfig CONFIG =
            new EnvConfig(SignalTiming.defaults(), 5, 3600, 100.0, 40);
    private static final float EPS = 1e-6f;

    private static FakeSimulator simulator(IntFunction<int[]> halted) {
        return new FakeSimulator(halted, 1);
    }

    private static TrafficLightEnv env(FakeSimulator simulator, EnvConfig config) {
        return new TrafficLightEnv(
                simulator, seed -> new SimulationRun(seed, Path.of("r.xml"), null), config);
    }

    private static IntFunction<int[]> constant(int n, int s, int e, int w) {
        return second -> new int[] {n, s, e, w};
    }

    /** Só a conversão à esquerda, servida pela última fase, tem fila. */
    private static String greenAfterOneSwitch(boolean skipEmptyPhases) {
        FakeSimulator simulator =
                new FakeSimulator(
                        second -> new int[] {0, 3, 0, 0, 0, 0, 0}, second -> new int[7], 1);
        TrafficLightEnv env =
                new TrafficLightEnv(
                        simulator,
                        seed -> new SimulationRun(seed, Path.of("r.xml"), null),
                        CONFIG.with(1, 3600),
                        Intersection.caxambu());
        env.setSkipEmptyPhases(skipEmptyPhases);
        env.reset(1);
        env.step(TrafficLightEnv.SWITCH);
        return simulator.statesPerSecond.getLast();
    }

    @Test
    void extendedObservationReportsRedTimeLaneCountsAndZoneTime() {
        Intersection caxambu = Intersection.caxambu();
        FakeSimulator simulator =
                new FakeSimulator(second -> new int[7], second -> new int[7], 1)
                        .withVehicles(second -> new int[] {0, 0, 0, 0, 20, 0, 0})
                        .withIdsNearStopLine(
                                second ->
                                        List.of(
                                                List.of(),
                                                List.of(),
                                                List.of(),
                                                List.of(),
                                                List.of("parado"),
                                                List.of(),
                                                List.of()));
        TrafficLightEnv env =
                new TrafficLightEnv(
                        simulator,
                        seed -> new SimulationRun(seed, Path.of("r.xml"), null),
                        CONFIG.with(1, 3600),
                        caxambu);
        float[] o = env.reset(1);
        // Depois de 10 s de verde mínimo na fase 0, as fases 1 e 2 nunca tiveram verde.
        assertEquals(0f, o[caxambu.firstRedTimeIndex()], EPS);
        assertEquals(10 / 120f, o[caxambu.firstRedTimeIndex() + 1], EPS);
        assertEquals(10 / 120f, o[caxambu.firstRedTimeIndex() + 2], EPS);
        assertEquals(20 / 40f, o[caxambu.firstLaneCountIndex() + 4], EPS);
        // O veículo parado está na zona desde o primeiro segundo.
        assertEquals(9 / 60f, o[caxambu.firstZoneTimeIndex() + 4], EPS);
        assertEquals(0f, o[caxambu.firstZoneTimeIndex()], EPS);
    }

    @Test
    void switchJumpsToThePhaseWithDemandWhenSkippingIsOn() {
        assertEquals("GGrrrr", greenAfterOneSwitch(true));
    }

    @Test
    void switchFollowsTheCycleWhenSkippingIsOff() {
        assertEquals("GrrrGG", greenAfterOneSwitch(false));
    }

    @Test
    void resetStartsTheRequestedSeedAndRunsMinimumGreen() {
        FakeSimulator simulator = simulator(constant(0, 0, 0, 0));
        env(simulator, CONFIG).reset(77);
        assertEquals(77, simulator.runs.getFirst().seed());
        assertEquals(Collections.nCopies(10, "GGrrGGrr"), simulator.statesPerSecond);
    }

    @Test
    void observationIsNormalized() {
        float[] observation = env(simulator(constant(4, 10, 20, 40)), CONFIG).reset(1);
        assertArrayEquals(
                new float[] {0.1f, 0.25f, 0.5f, 1f, 1f, 0f, 10f / 60f, 0f, 0f, 0f, 0f},
                observation,
                EPS);
    }

    @Test
    void detectorIsNormalizedAndClipped() {
        FakeSimulator simulator =
                new FakeSimulator(constant(0, 0, 0, 0), second -> new int[] {1, 2, 4, 9}, 1);
        float[] observation = env(simulator, CONFIG).reset(1);
        assertArrayEquals(
                new float[] {0.25f, 0.5f, 1f, 1f},
                Arrays.copyOfRange(observation, 7, 11),
                EPS);
    }

    @Test
    void tauUsesTheSameTimeUnitForAnyDecisionInterval() {
        TrafficLightEnv env = env(simulator(constant(0, 0, 0, 0)), CONFIG.with(1, 3600));
        env.reset(1);
        assertEquals(1.0 / 5.0, env.step(TrafficLightEnv.KEEP).tau(), 1e-9);
    }

    @Test
    void oneSecondIntervalDecidesEverySecondOfGreen() {
        FakeSimulator simulator = simulator(constant(0, 0, 0, 0));
        TrafficLightEnv env = env(simulator, CONFIG.with(1, 3600));
        env.reset(1);
        env.step(TrafficLightEnv.KEEP);
        assertEquals(11, simulator.statesPerSecond.size());
    }

    @Test
    void queueAboveCapacityIsClippedToOne() {
        assertEquals(1f, env(simulator(constant(90, 0, 0, 0)), CONFIG).reset(1)[0], EPS);
    }

    @Test
    void keepAdvancesOneIntervalAndKeepsTheGreen() {
        FakeSimulator simulator = simulator(constant(0, 0, 0, 0));
        TrafficLightEnv env = env(simulator, CONFIG);
        env.reset(1);
        StepResult result = env.step(TrafficLightEnv.KEEP);

        assertEquals(15, simulator.statesPerSecond.size());
        assertEquals(Collections.nCopies(15, "GGrrGGrr"), simulator.statesPerSecond);
        assertEquals(1.0, result.tau());
        assertEquals(15f / 60f, result.observation()[6], EPS);
    }

    @Test
    void switchRunsYellowAllRedAndMinimumGreen() {
        FakeSimulator simulator = simulator(constant(0, 0, 0, 0));
        TrafficLightEnv env = env(simulator, CONFIG);
        env.reset(1);
        StepResult result = env.step(TrafficLightEnv.SWITCH);

        List<String> expected = new ArrayList<>(Collections.nCopies(10, "GGrrGGrr"));
        expected.addAll(Collections.nCopies(3, "yyrryyrr"));
        expected.addAll(Collections.nCopies(2, "rrrrrrrr"));
        expected.addAll(Collections.nCopies(10, "rrGGrrGG"));
        assertEquals(expected, simulator.statesPerSecond);
        assertEquals(3.0, result.tau()); // 15 s em unidades de 5 s
        assertEquals(0f, result.observation()[4], EPS);
        assertEquals(1f, result.observation()[5], EPS);
        assertEquals(10f / 60f, result.observation()[6], EPS);
    }

    @Test
    void maximumGreenForcesTheSwitchInsideTheSameStep() {
        FakeSimulator simulator = simulator(constant(0, 0, 0, 0));
        TrafficLightEnv env = env(simulator, CONFIG);
        env.reset(1);
        StepResult result = null;
        for (int i = 0; i < 10; i++) { // de 10 s para 60 s de verde
            result = env.step(TrafficLightEnv.KEEP);
        }
        // 5 s até o limite + 3 amarelo + 2 all-red + 10 verde mínimo
        assertEquals(4.0, result.tau());
        assertEquals(1f, result.observation()[5], EPS);
        // 10 do reset + 9 passos de 5 s + último passo de 20 s
        assertEquals(75, simulator.statesPerSecond.size());
    }

    @Test
    void rewardIsMinusSumOfHaltedVehicleSecondsOverScale() {
        // No segundo s, cada uma das 4 aproximações tem s veículos: total 4s
        FakeSimulator simulator = simulator(second -> new int[] {second, second, second, second});
        TrafficLightEnv env = env(simulator, CONFIG);
        env.reset(1);
        StepResult result = env.step(TrafficLightEnv.KEEP);
        // Segundos 11 a 15: 4 * (11 + 12 + 13 + 14 + 15) = 260
        assertEquals(-260.0 / 100.0, result.reward(), 1e-9);
    }

    @Test
    void rewardCoversTheWholeTransitionInterval() {
        TrafficLightEnv env = env(simulator(constant(1, 1, 0, 0)), CONFIG);
        env.reset(1);
        // 15 segundos com 2 veículos parados = 30 veículo-segundos
        assertEquals(-30.0 / 100.0, env.step(TrafficLightEnv.SWITCH).reward(), 1e-9);
    }

    @Test
    void sumOfRewardsEqualsTotalWaiting() {
        FakeSimulator simulator = simulator(constant(2, 1, 0, 1));
        EnvConfig config = CONFIG.with(5, 300);
        TrafficLightEnv env = env(simulator, config);
        long[] listened = new long[1];
        env.setListener((time, halted, arrived) -> listened[0] += halted);
        env.reset(1);
        long haltedInReset = listened[0];

        double total = 0;
        StepResult result;
        int action = 0;
        do {
            result = env.step(action);
            total += result.reward();
            action = 1 - action;
        } while (!result.episodeEnded());

        assertEquals(-(listened[0] - haltedInReset) / 100.0, total, 1e-9);
    }

    @Test
    void horizonTruncatesWithoutTerminating() {
        FakeSimulator simulator = simulator(constant(0, 0, 0, 0));
        TrafficLightEnv env = env(simulator, CONFIG.with(5, 20));
        env.reset(1);
        assertFalse(env.step(TrafficLightEnv.KEEP).episodeEnded()); // t = 15
        StepResult result = env.step(TrafficLightEnv.KEEP); // t = 20
        assertTrue(result.truncated());
        assertFalse(result.terminated());
    }

    @Test
    void horizonCutsTheTransitionShort() {
        FakeSimulator simulator = simulator(constant(0, 0, 0, 0));
        TrafficLightEnv env = env(simulator, CONFIG.with(5, 12));
        env.reset(1);
        StepResult result = env.step(TrafficLightEnv.SWITCH);
        assertTrue(result.truncated());
        assertEquals(12, simulator.statesPerSecond.size());
        assertEquals(2.0 / 5.0, result.tau(), 1e-9);
    }

    @Test
    void rejectsInvalidActionAndStepBeforeReset() {
        TrafficLightEnv env = env(simulator(constant(0, 0, 0, 0)), CONFIG);
        assertThrows(IllegalStateException.class, () -> env.step(TrafficLightEnv.KEEP));
        env.reset(1);
        assertThrows(IllegalArgumentException.class, () -> env.step(2));
    }

    @Test
    void listenerSeesEverySecond() {
        FakeSimulator simulator = simulator(constant(1, 1, 1, 0));
        TrafficLightEnv env = env(simulator, CONFIG);
        List<Integer> times = new ArrayList<>();
        env.setListener(
                (time, halted, arrived) -> {
                    times.add(time);
                    assertEquals(3, halted);
                    assertEquals(1, arrived);
                });
        env.reset(1);
        env.step(TrafficLightEnv.KEEP);
        assertEquals(15, times.size());
        assertEquals(15, times.getLast());
    }
}
