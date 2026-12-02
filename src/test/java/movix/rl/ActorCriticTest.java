package movix.rl;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ai.djl.ndarray.NDManager;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Random;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ActorCriticTest {

    private static final float[] STATE = {0.5f, -0.25f};

    private static final PpoConfig CONFIG =
            new PpoConfig(0.99, 0.95, 0.2, 0.5, 0.0, 1e-2, 0.5, 8, 1, 8, 16);

    private static ActorCritic network(int seed) {
        return new ActorCritic(2, 2, CONFIG, seed);
    }

    /** Ação 1 tem vantagem positiva e ação 0, negativa; o retorno-alvo é sempre 3. */
    private static RolloutBatch batchFavoringActionOne(ActorCritic net, Random random) {
        int n = 32;
        float[][] observations = new float[n][];
        int[] actions = new int[n];
        float[] logProbs = new float[n];
        float[] advantages = new float[n];
        float[] returns = new float[n];
        for (int i = 0; i < n; i++) {
            ActorCritic.ActionSample sample = net.act(STATE, random);
            observations[i] = STATE;
            actions[i] = sample.action();
            logProbs[i] = (float) sample.logProb();
            advantages[i] = sample.action() == 1 ? 1f : -1f;
            returns[i] = 3f;
        }
        return new RolloutBatch(observations, actions, logProbs, advantages, returns);
    }

    private static double frequencyOfActionOne(ActorCritic net, Random random) {
        int n = 2000;
        int ones = 0;
        for (int i = 0; i < n; i++) {
            ones += net.act(STATE, random).action();
        }
        return ones / (double) n;
    }

    @Test
    void sameSeedGivesSameInitialParameters() {
        try (ActorCritic a = network(11);
                ActorCritic b = network(11)) {
            assertArrayEquals(a.parameters(), b.parameters());
        }
    }

    @Test
    void differentSeedsGiveDifferentInitialParameters() {
        try (ActorCritic a = network(11);
                ActorCritic b = network(12)) {
            assertFalse(Arrays.equals(a.parameters(), b.parameters()));
        }
    }

    @Test
    void actProducesConsistentLogProb() {
        try (ActorCritic net = network(1)) {
            Random random = new Random(1);
            for (int i = 0; i < 20; i++) {
                ActorCritic.ActionSample sample = net.act(STATE, random);
                assertTrue(sample.logProb() <= 0);
                assertEquals(net.value(STATE), sample.value(), 1e-6);
            }
        }
    }

    @Test
    void storedLogProbMatchesRecomputedOne() {
        // Sem mudança nos pesos, a razão do PPO precisa ser 1 em toda amostra.
        try (ActorCritic net = network(2);
                NDManager scope = net.newScope()) {
            RolloutBatch batch = batchFavoringActionOne(net, new Random(2));
            PpoMetrics metrics = net.computeGradients(scope, batch, CONFIG);
            assertEquals(0f, metrics.approxKl(), 1e-5f);
            assertEquals(0f, metrics.clipFraction(), 1e-5f);
        }
    }

    @Test
    void rejectsObservationOfWrongSize() {
        try (ActorCritic net = network(3)) {
            assertThrows(IllegalArgumentException.class, () -> net.value(new float[3]));
        }
    }

    @Test
    void updateChangesActorAndCriticParameters() {
        try (ActorCritic net = network(4)) {
            float[] before = net.parameters();
            net.trainMinibatch(batchFavoringActionOne(net, new Random(4)), CONFIG);
            float[] after = net.parameters();

            assertEquals(before.length, after.length);
            int half = before.length / 2;
            assertFalse(
                    Arrays.equals(Arrays.copyOf(before, half), Arrays.copyOf(after, half)),
                    "ator não mudou");
            assertFalse(
                    Arrays.equals(
                            Arrays.copyOfRange(before, half, before.length),
                            Arrays.copyOfRange(after, half, after.length)),
                    "crítico não mudou");
        }
    }

    @Test
    void gradientsAreClearedAfterAnUpdate() {
        // O GradientCollector do DJL não zera gradientes: depende do otimizador.
        try (ActorCritic net = network(5)) {
            net.trainMinibatch(batchFavoringActionOne(net, new Random(5)), CONFIG);
            assertEquals(0.0, net.gradientNorm(), 1e-12);
        }
    }

    /**
     * Um alvo não finito deixa a norma do gradiente em NaN; "NaN > limite" é falso, então o
     * recorte não agia e o otimizador gravava NaN nos pesos (treino da seed 1 na Latorre).
     */
    @Test
    void nonFiniteMinibatchIsSkippedWithoutTouchingTheWeights() {
        try (ActorCritic net = network(8)) {
            RolloutBatch good = batchFavoringActionOne(net, new Random(8));
            float[] returns = good.returns().clone();
            returns[3] = Float.NaN;
            RolloutBatch bad =
                    new RolloutBatch(
                            good.observations(), good.actions(), good.oldLogProbs(),
                            good.advantages(), returns);
            float[] before = net.parameters();

            net.trainMinibatch(bad, CONFIG);

            assertArrayEquals(before, net.parameters());
            assertEquals(0.0, net.gradientNorm(), 1e-12);
            assertEquals(1, net.skippedUpdates());

            net.trainMinibatch(good, CONFIG);
            float[] after = net.parameters();
            for (float parameter : after) {
                assertTrue(Float.isFinite(parameter));
            }
            assertFalse(Arrays.equals(before, after), "o mini-lote seguinte treina normalmente");
            assertEquals(1, net.skippedUpdates());
        }
    }

    @Test
    void clippingLimitsTheGlobalNorm() {
        try (ActorCritic net = network(6);
                NDManager scope = net.newScope()) {
            net.computeGradients(scope, batchFavoringActionOne(net, new Random(6)), CONFIG);
            double original = net.gradientNorm();
            double limit = original / 4;

            assertEquals(original, net.clipGradients(limit), 1e-6);
            assertEquals(limit, net.gradientNorm(), limit * 1e-3);
        }
    }

    @Test
    void clippingKeepsGradientBelowTheLimitUntouched() {
        try (ActorCritic net = network(7);
                NDManager scope = net.newScope()) {
            net.computeGradients(scope, batchFavoringActionOne(net, new Random(7)), CONFIG);
            float[] before = net.gradients();
            net.clipGradients(net.gradientNorm() * 2);
            assertArrayEquals(before, net.gradients());
        }
    }

    @Test
    void trainingMovesPolicyAndValueInTheRightDirection() {
        try (ActorCritic net = network(8)) {
            Random random = new Random(8);
            double startFrequency = frequencyOfActionOne(net, random);
            double startValueError = Math.abs(net.value(STATE) - 3);

            for (int i = 0; i < 120; i++) {
                net.trainMinibatch(batchFavoringActionOne(net, random), CONFIG);
            }

            assertTrue(
                    frequencyOfActionOne(net, random) > Math.max(0.9, startFrequency),
                    "política não aprendeu a preferir a ação 1");
            assertTrue(Math.abs(net.value(STATE) - 3) < startValueError / 4, "crítico não aprendeu");
            assertEquals(1, net.greedyAction(STATE));
        }
    }

    @Test
    void savedModelGivesTheSameOutputsWhenLoaded(@TempDir Path directory) throws Exception {
        try (ActorCritic trained = network(10);
                ActorCritic restored = network(99)) {
            Random random = new Random(10);
            for (int i = 0; i < 5; i++) {
                trained.trainMinibatch(batchFavoringActionOne(trained, random), CONFIG);
            }
            trained.save(directory);
            restored.load(directory);

            assertArrayEquals(trained.parameters(), restored.parameters());
            assertEquals(trained.value(STATE), restored.value(STATE), 1e-6);
        }
    }

    @Test
    void updatesDoNotLeakNativeArrays() {
        try (ActorCritic net = network(9)) {
            Random random = new Random(9);
            RolloutBatch batch = batchFavoringActionOne(net, random);
            // As primeiras chamadas criam o estado interno do Adam.
            for (int i = 0; i < 3; i++) {
                net.trainMinibatch(batch, CONFIG);
            }
            long before = countManagedArrays();

            for (int i = 0; i < 50; i++) {
                net.trainMinibatch(batch, CONFIG);
                net.act(STATE, random);
                net.value(STATE);
                net.greedyAction(STATE);
            }
            assertEquals(before, countManagedArrays());
        }
    }

    private static long countManagedArrays() {
        // O pai de um gerenciador-base é o gerenciador do sistema, raiz de todos os tensores.
        try (NDManager base = NDManager.newBaseManager()) {
            return base.getParentManager().getManagedArrays().size();
        }
    }
}
