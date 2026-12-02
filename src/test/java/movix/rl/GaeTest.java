package movix.rl;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.junit.jupiter.api.Test;

class GaeTest {

    private static final double EPS = 1e-9;
    private static final float[] OBS = {0f};

    private static Transition step(double reward, double value, double nextValue) {
        return new Transition(OBS, 0, 0.0, value, reward, nextValue, false, false, 1.0);
    }

    private static Transition truncated(double reward, double value, double nextValue) {
        return new Transition(OBS, 0, 0.0, value, reward, nextValue, false, true, 1.0);
    }

    private static Transition terminal(double reward, double value, double nextValue) {
        return new Transition(OBS, 0, 0.0, value, reward, nextValue, true, true, 1.0);
    }

    private static Transition withTau(double reward, double value, double nextValue, double tau) {
        return new Transition(OBS, 0, 0.0, value, reward, nextValue, false, false, tau);
    }

    @Test
    void lambdaZeroEqualsOneStepTdError() {
        // delta_0 = 1 + 0.9 * 1 - 0.5 = 1.4; delta_1 = 2 + 0.9 * 3 - 1 = 3.7
        double[] result = Gae.advantages(List.of(step(1, 0.5, 1), step(2, 1, 3)), 0.9, 0.0);
        assertArrayEquals(new double[] {1.4, 3.7}, result, EPS);
    }

    @Test
    void advantagePropagatesBackwards() {
        // A_1 = 3.7; A_0 = 1.4 + 0.9 * 0.5 * 3.7 = 3.065
        double[] result = Gae.advantages(List.of(step(1, 0.5, 1), step(2, 1, 3)), 0.9, 0.5);
        assertArrayEquals(new double[] {3.065, 3.7}, result, EPS);
    }

    @Test
    void terminalStateDoesNotBootstrap() {
        // delta = 1 + 0 - 0.5, mesmo com nextValue enorme
        double[] result = Gae.advantages(List.of(terminal(1, 0.5, 100)), 0.9, 0.95);
        assertArrayEquals(new double[] {0.5}, result, EPS);
    }

    @Test
    void truncationBootstrapsFromTheLastRealState() {
        // delta = 1 + 0.9 * 2 - 0.5 = 2.3
        double[] result = Gae.advantages(List.of(truncated(1, 0.5, 2)), 0.9, 0.95);
        assertArrayEquals(new double[] {2.3}, result, EPS);
    }

    @Test
    void advantageDoesNotCrossEpisodeBoundary() {
        for (Transition end : List.of(truncated(1, 0.5, 2), terminal(1, 0.5, 2))) {
            double alone = Gae.advantages(List.of(end), 0.9, 0.95)[0];
            double before = Gae.advantages(List.of(end, step(50, 0, 50)), 0.9, 0.95)[0];
            assertEquals(alone, before, EPS);
        }
    }

    @Test
    void lastTransitionOfRolloutStillBootstraps() {
        // rollout pode acabar no meio do episódio; delta = 0 + 0.9 * 10 - 0 = 9
        double[] result = Gae.advantages(List.of(step(0, 0, 10)), 0.9, 0.95);
        assertArrayEquals(new double[] {9.0}, result, EPS);
    }

    @Test
    void variableDurationDiscountsByGammaToTheTau() {
        // 0.9^3 = 0.729; delta = 0 + 0.729 * 1 - 0
        double[] result = Gae.advantages(List.of(withTau(0, 0, 1, 3)), 0.9, 0.95);
        assertArrayEquals(new double[] {0.729}, result, EPS);
    }

    @Test
    void variableDurationAlsoDiscountsThePropagatedAdvantage() {
        // A_1 = 1; A_0 = 0 + 0.9^3 * 0.5^3 * 1 = 0.729 * 0.125 = 0.091125
        double[] result =
                Gae.advantages(List.of(withTau(0, 0, 0, 3), step(1, 0, 0)), 0.9, 0.5);
        assertArrayEquals(new double[] {0.091125, 1.0}, result, EPS);
    }

    @Test
    void splittingAStepKeepsTheSameHorizon() {
        // Dois passos de tau 0.5 propagam o mesmo que um passo de tau 1.
        double[] whole = Gae.advantages(List.of(step(0, 0, 0), step(1, 0, 0)), 0.9, 0.5);
        double[] split =
                Gae.advantages(
                        List.of(withTau(0, 0, 0, 0.5), withTau(0, 0, 0, 0.5), step(1, 0, 0)),
                        0.9,
                        0.5);
        assertEquals(whole[0], split[0], EPS);
    }

    @Test
    void returnsAreAdvantagePlusValue() {
        List<Transition> transitions = List.of(step(1, 0.5, 1), step(2, 1, 3));
        double[] returns = Gae.returns(transitions, new double[] {3.065, 3.7});
        assertArrayEquals(new double[] {3.565, 4.7}, returns, EPS);
    }

    @Test
    void lambdaOneOnFullEpisodeEqualsDiscountedReturnMinusValue() {
        // G_0 = 1 + 0.5 * 2 + 0.25 * 4 = 3; A_0 = 3 - V_0
        List<Transition> episode =
                List.of(step(1, 1.5, 0.75), step(2, 0.75, 0.25), terminal(4, 0.25, 0));
        double[] result = Gae.advantages(episode, 0.5, 1.0);
        assertEquals(3.0 - 1.5, result[0], EPS);
    }

    @Test
    void normalizeGivesZeroMeanAndUnitStd() {
        // media 2, desvio sqrt(2/3)
        float[] result = Gae.normalize(new float[] {1f, 2f, 3f});
        float expected = (float) (1 / Math.sqrt(2.0 / 3.0));
        assertArrayEquals(new float[] {-expected, 0f, expected}, result, 1e-5f);
    }

    @Test
    void normalizeOfConstantValuesIsZero() {
        assertArrayEquals(new float[] {0f, 0f}, Gae.normalize(new float[] {5f, 5f}), 1e-6f);
    }

    @Test
    void rejectsInvalidTransitions() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new Transition(OBS, 0, 0, 0, 0, 0, false, false, 0.0));
        assertThrows(
                IllegalArgumentException.class,
                () -> new Transition(OBS, 0, 0, 0, 0, 0, true, false, 1.0));
    }
}
