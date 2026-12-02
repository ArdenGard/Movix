package movix.rl;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Random;
import org.junit.jupiter.api.Test;

class ImitationTest {

    private static final PpoConfig CONFIG =
            new PpoConfig(0.99, 0.95, 0.2, 0.5, 0.0, 1e-3, 0.5, 64, 32, 3, 16);

    /** Observação sorteada em {-1, 1}; cada episódio tem {@code length} passos de tau fixo. */
    private static final class CountingEnv implements Environment {
        private final Random random = new Random(5);
        private final int length;
        private final double tau;
        private int step;

        CountingEnv(int length, double tau) {
            this.length = length;
            this.tau = tau;
        }

        private float[] next() {
            return new float[] {random.nextBoolean() ? 1f : -1f, step};
        }

        @Override
        public int observationSize() {
            return 2;
        }

        @Override
        public int actionCount() {
            return 2;
        }

        @Override
        public float[] reset(long seed) {
            step = 0;
            return next();
        }

        @Override
        public StepResult step(int action) {
            step++;
            return new StepResult(next(), 1.0, false, step == length, tau);
        }
    }

    @Test
    void returnsAreDiscountedByTauAndTheTailIsDropped() {
        Imitation.Dataset data =
                Imitation.collect(new CountingEnv(3, 100), o -> 0, 1, 0, 0.99);
        // Com tau = 100, o último passo acumula 100 (< 200) e sai; os outros dois ficam.
        assertEquals(2, data.size());
        double gamma100 = Math.pow(0.99, 100);
        assertEquals(1 + gamma100, data.returns()[0], 1e-4);
        assertEquals(1 + gamma100 * (1 + gamma100), data.returns()[1], 1e-4);
    }

    @Test
    void recordsTheActionChosenByTheTeacher() {
        Imitation.Dataset data =
                Imitation.collect(new CountingEnv(5, 100), o -> o[0] > 0 ? 1 : 0, 2, 0, 0.99);
        for (int i = 0; i < data.size(); i++) {
            assertEquals(data.observations()[i][0] > 0 ? 1 : 0, data.actions()[i]);
        }
    }

    @Test
    void learningRateCanBeChangedAfterConstruction() {
        Imitation.Dataset data =
                Imitation.collect(new CountingEnv(50, 10), o -> o[0] > 0 ? 1 : 0, 1, 0, 0.99);
        try (ActorCritic network = new ActorCritic(2, 2, CONFIG, 1)) {
            float[] initial = network.parameters();

            network.setLearningRate(0);
            Imitation.fit(network, data, CONFIG, 1, new Random(2));
            assertArrayEquals(initial, network.parameters());

            network.setLearningRate(1e-3);
            Imitation.fit(network, data, CONFIG, 1, new Random(2));
            assertFalse(Arrays.equals(initial, network.parameters()));
        }
    }

    @Test
    void networkLearnsToCopyTheTeacher() {
        Imitation.Dataset data =
                Imitation.collect(new CountingEnv(50, 10), o -> o[0] > 0 ? 1 : 0, 10, 0, 0.99);
        try (ActorCritic network = new ActorCritic(2, 2, CONFIG, 1)) {
            Imitation.fit(network, data, CONFIG, 40, new Random(2));
            double[] accuracy = Imitation.accuracyPerAction(network, data, 2);
            assertTrue(accuracy[0] > 0.95, "ação 0: " + accuracy[0]);
            assertTrue(accuracy[1] > 0.95, "ação 1: " + accuracy[1]);
        }
    }
}
