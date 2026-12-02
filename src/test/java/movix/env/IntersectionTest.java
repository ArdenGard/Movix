package movix.env;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.junit.jupiter.api.Test;

class IntersectionTest {

    private static final SignalTiming TIMING = new SignalTiming(10, 60, 3, 2);

    private static void tick(SignalController signal, int seconds) {
        for (int i = 0; i < seconds; i++) {
            signal.tick();
        }
    }

    @Test
    void syntheticKeepsTheElevenValueObservation() {
        Intersection synthetic = Intersection.synthetic();
        assertEquals(TrafficLightEnv.OBSERVATION_SIZE, synthetic.observationSize());
        assertEquals(4, synthetic.firstPhaseIndex());
        assertEquals(6, synthetic.elapsedIndex());
        assertEquals(7, synthetic.firstDetectorIndex());
    }

    @Test
    void caxambuHasSevenLanesAndThreePhases() {
        Intersection caxambu = Intersection.caxambu();
        // 7 filas, 3 de fase, 1 de verde, 7 de detector, 3 sem verde, 7 de faixa, 5 de zona
        assertEquals(33, caxambu.observationSize());
        assertEquals(18, caxambu.firstRedTimeIndex());
        assertEquals(21, caxambu.firstLaneCountIndex());
        assertEquals(28, caxambu.firstZoneTimeIndex());
    }

    @Test
    void latorreMainPhasesMatchThePlanGeneratedBySumo() throws Exception {
        String net = java.nio.file.Files.readString(java.nio.file.Path.of("sumo", "latorre.net.xml"));
        List<String> generated = new java.util.ArrayList<>();
        java.util.regex.Matcher m =
                java.util.regex.Pattern.compile("<phase duration=\"\\d+\"\\s+state=\"(\\w+)\"")
                        .matcher(net);
        while (m.find()) {
            if (!m.group(1).contains("y")) {
                generated.add(m.group(1));
            }
        }
        List<String> greens = Intersection.latorre().greens();
        assertEquals(generated, List.of(greens.get(0), greens.get(2)));
    }

    /** Grupos de ligações que se cruzam: nenhuma fase pode dar verde a dois do mesmo par. */
    @Test
    void latorreLeftTurnPhasesNeverOpenConflictingMovements() {
        int[] northAtE = {3, 4, 5, 6, 7};
        int[] westAtE = {0, 1, 2};
        int[] eastAtE = {8, 9, 10};
        int[] southAtW = {16, 17, 18, 19};
        int[] eastAtW = {13, 14, 15};
        int[] westAtW = {11, 12};
        int[][][] conflicts = {
            {northAtE, westAtE}, {northAtE, eastAtE}, {southAtW, eastAtW}, {southAtW, westAtW}
        };
        for (String phase : Intersection.latorre().greens()) {
            for (int[][] pair : conflicts) {
                boolean a = java.util.Arrays.stream(pair[0]).anyMatch(i -> phase.charAt(i) == 'G');
                boolean b = java.util.Arrays.stream(pair[1]).anyMatch(i -> phase.charAt(i) == 'G');
                assertEquals(false, a && b, phase);
            }
        }
        // A esquerda do leste só é protegida quando a Latorre oeste está fechada.
        String protectedLeft = Intersection.latorre().greens().get(3);
        assertEquals('G', protectedLeft.charAt(10));
        assertEquals('r', protectedLeft.charAt(1));
    }

    @Test
    void latorreObservationGrowsWithTheLanes() {
        Intersection latorre = Intersection.latorre();
        // 14 filas, 4 de fase, 1 de verde, 14 de detector, 4 sem verde, 14 de faixa, 14 de zona
        assertEquals(65, latorre.observationSize());
        assertEquals(List.of(2, 13), latorre.gatedLanes(1));
        assertEquals(List.of(7, 11), latorre.gatedLanes(3));
        assertEquals(20, latorre.greens().get(1).length());
    }

    /** A Nove de Julho tem 3 faixas por sentido e a Latorre, 2. */
    @Test
    void latorreHasThreeLanesOnTheAvenueAndTwoOnTheCrossStreet() {
        List<String> lanes = Intersection.latorre().lanes();
        assertEquals(14, lanes.size());
        assertEquals(6, lanes.stream().filter(l -> l.startsWith("361648991") || l.startsWith("1344483754")).count());
        assertEquals(8, lanes.stream().filter(l -> !l.startsWith("361648991") && !l.startsWith("1344483754")).count());
    }

    @Test
    void syntheticHasNoExtendedObservation() {
        assertEquals(false, Intersection.synthetic().extendedObservation());
    }

    @Test
    void freeFlowLaneIsNotGated() {
        Intersection caxambu = Intersection.caxambu();
        assertEquals(List.of(4), caxambu.gatedLanes(0));
        assertEquals(List.of(2, 3), caxambu.gatedLanes(1));
        assertEquals(List.of(1), caxambu.gatedLanes(2));
    }

    @Test
    void lanesOnRedIgnoreFreeFlowAndUpstreamLanes() {
        assertEquals(List.of(1, 2, 3), Intersection.caxambu().lanesOnRed(0));
    }

    @Test
    void transitionKeepsFreeFlowGreenAndClearsTheRest() {
        SignalController signal =
                new SignalController(TIMING, Intersection.caxambu().greens());
        assertEquals("GrGGrr", signal.state());
        tick(signal, 10);
        signal.requestSwitch();
        assertEquals("Gryyrr", signal.state());
        tick(signal, 3);
        assertEquals("Grrrrr", signal.state());
        tick(signal, 2);
        assertEquals("GrrrGG", signal.state());
    }

    @Test
    void cycleVisitsEveryPhaseInOrderAndWrapsAround() {
        SignalController signal =
                new SignalController(TIMING, Intersection.caxambu().greens());
        for (int expected : new int[] {1, 2, 0}) {
            tick(signal, 10);
            signal.requestSwitch();
            tick(signal, 5);
            assertEquals(expected, signal.phase());
        }
    }

    @Test
    void nextPhaseSkipsThePhaseWithoutVehicles() {
        Intersection caxambu = Intersection.caxambu();
        int[] halted = new int[7];
        int[] near = new int[7];
        halted[1] = 2; // só a conversão à esquerda, da fase 2, tem fila
        assertEquals(2, caxambu.nextPhaseWithDemand(0, halted, near));
    }

    @Test
    void nextPhaseKeepsTheCycleOrderWhenSeveralHaveDemand() {
        Intersection caxambu = Intersection.caxambu();
        int[] halted = new int[7];
        int[] near = new int[7];
        halted[4] = 1; // fase 0
        near[2] = 1; // fase 1
        assertEquals(1, caxambu.nextPhaseWithDemand(0, halted, near));
        assertEquals(0, caxambu.nextPhaseWithDemand(2, halted, near));
    }

    @Test
    void freeFlowLaneDoesNotCountAsDemand() {
        Intersection caxambu = Intersection.caxambu();
        int[] halted = new int[7];
        int[] near = new int[7];
        halted[0] = 5;
        near[0] = 3;
        assertEquals(1, caxambu.nextPhaseWithDemand(0, halted, near));
    }

    @Test
    void withTwoPhasesTheOtherOneIsAlwaysNext() {
        Intersection synthetic = Intersection.synthetic();
        assertEquals(1, synthetic.nextPhaseWithDemand(0, new int[4], new int[4]));
        assertEquals(0, synthetic.nextPhaseWithDemand(1, new int[4], new int[4]));
    }

    @Test
    void switchCanJumpToAChosenPhase() {
        SignalController signal =
                new SignalController(TIMING, Intersection.caxambu().greens());
        tick(signal, 10);
        signal.requestSwitch(2);
        assertEquals("Gryyrr", signal.state());
        tick(signal, 3);
        assertEquals("Grrrrr", signal.state());
        tick(signal, 2);
        assertEquals("GGrrrr", signal.state());
        assertEquals(2, signal.phase());
    }

    @Test
    void switchToTheCurrentPhaseIsRejected() {
        SignalController signal =
                new SignalController(TIMING, Intersection.caxambu().greens());
        tick(signal, 10);
        assertThrows(IllegalArgumentException.class, () -> signal.requestSwitch(0));
    }

    @Test
    void lastPhaseLeavesTheLeftTurnOnYellow() {
        SignalController signal =
                new SignalController(TIMING, Intersection.caxambu().greens());
        signal.reset(2);
        tick(signal, 10);
        signal.requestSwitch();
        assertEquals("Gyrrrr", signal.state());
    }
}
