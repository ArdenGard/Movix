package movix.control;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import movix.env.Intersection;
import movix.env.SignalTiming;
import movix.env.TrafficLightEnv;
import movix.scenario.DemandSegment;
import movix.scenario.Scenario;
import org.junit.jupiter.api.Test;

class ControllersTest {

    private static final SignalTiming TIMING = SignalTiming.defaults();

    private static float[] observation(boolean northSouth, int elapsed) {
        return new float[] {0, 0, 0, 0, northSouth ? 1 : 0, northSouth ? 0 : 1, elapsed / 60f};
    }

    @Test
    void fixedTimeSwitchesExactlyAtItsGreen() {
        FixedTimeController controller = new FixedTimeController("x", 20, 37);
        assertEquals(TrafficLightEnv.KEEP, controller.decide(observation(true, 19), 0));
        assertEquals(TrafficLightEnv.SWITCH, controller.decide(observation(true, 20), 0));
        assertEquals(TrafficLightEnv.KEEP, controller.decide(observation(false, 36), 0));
        assertEquals(TrafficLightEnv.SWITCH, controller.decide(observation(false, 37), 0));
    }

    /** Planos: 15/15 s até 600 s; depois, 10/33 s (mesmas contas dos testes do Webster). */
    private static PeriodPlanController twoPeriods() {
        Scenario scenario =
                new Scenario(
                        "x",
                        List.of(
                                new DemandSegment(0, 600, 450, 450),
                                new DemandSegment(600, 1200, 180, 900)));
        return Webster.periodControllerFor(scenario, 1800, TIMING);
    }

    @Test
    void periodPlanFollowsTheCurrentSegment() {
        PeriodPlanController controller = twoPeriods();
        assertEquals(TrafficLightEnv.SWITCH, controller.decide(observation(false, 20), 0));
        assertEquals(TrafficLightEnv.SWITCH, controller.decide(observation(false, 20), 599));
        assertEquals(TrafficLightEnv.KEEP, controller.decide(observation(false, 20), 600));
    }

    @Test
    void periodPlanKeepsTheLastPlanAfterTheDemandEnds() {
        PeriodPlanController controller = twoPeriods();
        assertEquals(TrafficLightEnv.KEEP, controller.decide(observation(false, 32), 4500));
        assertEquals(TrafficLightEnv.SWITCH, controller.decide(observation(false, 33), 4500));
    }

    @Test
    void periodPlanMustStartAtZero() {
        FixedTimeController plan = new FixedTimeController("x", 20, 20);
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        new PeriodPlanController(
                                "x", List.of(new PeriodPlanController.Period(10, plan))));
    }

    /** Observação completa, com a fila no vermelho e o detector no verde. */
    private static float[] actuatedObservation(boolean northSouth, float near, float queue) {
        float[] o = new float[11];
        o[northSouth ? 4 : 5] = 1;
        o[northSouth ? 7 : 9] = near;
        o[northSouth ? 2 : 0] = queue;
        return o;
    }

    @Test
    void actuatedHoldsGreenWhileTheDetectorSeesVehicles() {
        ActuatedController controller = new ActuatedController();
        assertEquals(
                TrafficLightEnv.KEEP, controller.decide(actuatedObservation(true, 0.25f, 0.5f), 0));
        assertEquals(
                TrafficLightEnv.KEEP, controller.decide(actuatedObservation(false, 0.25f, 0.5f), 0));
    }

    @Test
    void actuatedSwitchesWhenDetectorIsEmptyAndSomeoneWaits() {
        ActuatedController controller = new ActuatedController();
        assertEquals(
                TrafficLightEnv.SWITCH, controller.decide(actuatedObservation(true, 0f, 0.1f), 0));
        assertEquals(
                TrafficLightEnv.SWITCH, controller.decide(actuatedObservation(false, 0f, 0.1f), 0));
    }

    @Test
    void actuatedKeepsGreenWhenNobodyWaits() {
        assertEquals(
                TrafficLightEnv.KEEP,
                new ActuatedController().decide(actuatedObservation(true, 0f, 0f), 0));
    }

    /** No Caxambu: fase 1, com a fila da fase 3 (índice 1) parada no vermelho. */
    private static float[] caxambuObservation(float nearGated, float nearFreeLane, float queue) {
        Intersection caxambu = Intersection.caxambu();
        float[] o = new float[caxambu.observationSize()];
        o[caxambu.firstPhaseIndex()] = 1;
        o[caxambu.firstDetectorIndex() + 4] = nearGated;
        o[caxambu.firstDetectorIndex()] = nearFreeLane;
        o[1] = queue;
        return o;
    }

    @Test
    void actuatedIgnoresTheFreeFlowLaneWhenLookingForAGap() {
        ActuatedController controller = new ActuatedController(Intersection.caxambu());
        assertEquals(
                TrafficLightEnv.SWITCH,
                controller.decide(caxambuObservation(0f, 0.5f, 0.1f), 0));
    }

    @Test
    void actuatedHoldsTheGreenWhileAGatedLaneHasVehicles() {
        ActuatedController controller = new ActuatedController(Intersection.caxambu());
        assertEquals(
                TrafficLightEnv.KEEP,
                controller.decide(caxambuObservation(0.25f, 0f, 0.1f), 0));
    }

    @Test
    void fixedTimeWorksWithThreePhases() {
        Intersection caxambu = Intersection.caxambu();
        FixedTimeController controller =
                new FixedTimeController("x", new int[] {12, 20, 15}, caxambu.firstPhaseIndex());
        float[] o = new float[caxambu.observationSize()];
        o[caxambu.firstPhaseIndex() + 2] = 1;
        o[caxambu.elapsedIndex()] = 14 / 60f;
        assertEquals(TrafficLightEnv.KEEP, controller.decide(o, 0));
        o[caxambu.elapsedIndex()] = 15 / 60f;
        assertEquals(TrafficLightEnv.SWITCH, controller.decide(o, 0));
    }

    @Test
    void websterWithThreePhasesMatchesHandCalculation() {
        // y = 0.2 cada; Y = 0.6; L = 15; C = 27.5 / 0.4 = 68.75; g = 53.75 / 3 = 17.9
        assertArrayEquals(
                new int[] {18, 18, 18},
                Webster.greens(new double[] {360, 360, 360}, 1800, TIMING));
    }

    @Test
    void websterBalancedMatchesHandCalculation() {
        // y = 0.25 cada; Y = 0.5; L = 10; C = 20 / 0.5 = 40; g = 30 * 0.5 = 15
        assertArrayEquals(new int[] {15, 15}, Webster.greens(450, 450, 1800, TIMING));
    }

    @Test
    void websterSplitsGreenByFlowRatio() {
        // y = 0.1 e 0.5; Y = 0.6; C = 20 / 0.4 = 50; g = 40 * (1/6) e 40 * (5/6)
        int[] greens = Webster.greens(180, 900, 1800, TIMING);
        assertEquals(10, greens[0]); // 6.67 sobe para o verde mínimo
        assertEquals(33, greens[1]);
    }

    @Test
    void websterRespectsMaximumNearSaturation() {
        int[] greens = Webster.greens(100, 1800, 1800, TIMING);
        assertEquals(10, greens[0]);
        assertEquals(60, greens[1]);
    }
}
