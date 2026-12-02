package movix.rl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class PpoTrainerTest {

    private static final PpoConfig CONFIG =
            new PpoConfig(0.99, 0.95, 0.2, 0.5, 0.0, 1e-3, 0.5, 6, 2, 3, 16);

    /** Episódio de 3 passos que termina como o roteiro mandar. */
    private static final class ScriptedEnv implements Environment {
        private final boolean endsByTruncation;
        private final List<Long> seeds = new ArrayList<>();
        private int step;

        ScriptedEnv(boolean endsByTruncation) {
            this.endsByTruncation = endsByTruncation;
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
            seeds.add(seed);
            step = 0;
            return new float[] {0f, 1f};
        }

        @Override
        public StepResult step(int action) {
            step++;
            boolean end = step == 3;
            return new StepResult(
                    new float[] {step, 1f},
                    1.0,
                    end && !endsByTruncation,
                    end && endsByTruncation,
                    2.0);
        }
    }

    /** Sem estado: recompensa 1 ao escolher a ação indicada pela observação. */
    private static final class MatchEnv implements Environment {
        private final Random random = new Random(3);
        private int target;
        private int step;

        @Override
        public int observationSize() {
            return 2;
        }

        @Override
        public int actionCount() {
            return 2;
        }

        private float[] next() {
            target = random.nextInt(2);
            return target == 0 ? new float[] {1f, 0f} : new float[] {0f, 1f};
        }

        @Override
        public float[] reset(long seed) {
            step = 0;
            return next();
        }

        @Override
        public StepResult step(int action) {
            double reward = action == target ? 1.0 : 0.0;
            step++;
            return new StepResult(next(), reward, step == 10, false, 1.0);
        }
    }

    @Test
    void truncatedTransitionBootstrapsFromItsLastState() {
        try (ActorCritic net = new ActorCritic(2, 2, CONFIG, 1)) {
            PpoTrainer trainer = new PpoTrainer(new ScriptedEnv(true), net, CONFIG, 1, 100);
            trainer.collectRollout();

            Transition last = trainer.buffer().transitions().get(2);
            assertTrue(last.episodeEnd());
            assertFalse(last.terminated());
            assertEquals(net.value(new float[] {3f, 1f}), last.nextValue(), 1e-6);
        }
    }

    @Test
    void terminalTransitionHasZeroNextValue() {
        try (ActorCritic net = new ActorCritic(2, 2, CONFIG, 1)) {
            PpoTrainer trainer = new PpoTrainer(new ScriptedEnv(false), net, CONFIG, 1, 100);
            trainer.collectRollout();

            Transition last = trainer.buffer().transitions().get(2);
            assertTrue(last.terminated());
            assertEquals(0.0, last.nextValue());
        }
    }

    @Test
    void newEpisodesGetConsecutiveSeedsAndTauIsKept() {
        try (ActorCritic net = new ActorCritic(2, 2, CONFIG, 1)) {
            ScriptedEnv env = new ScriptedEnv(true);
            PpoTrainer trainer = new PpoTrainer(env, net, CONFIG, 1, 100);
            trainer.collectRollout();

            assertEquals(List.of(100L, 101L, 102L), env.seeds);
            assertEquals(2.0, trainer.buffer().transitions().get(0).tau());
        }
    }

    @Test
    void episodeContinuesAcrossRollouts() {
        PpoConfig config = new PpoConfig(0.99, 0.95, 0.2, 0.5, 0.0, 1e-3, 0.5, 2, 1, 2, 16);
        try (ActorCritic net = new ActorCritic(2, 2, config, 1)) {
            ScriptedEnv env = new ScriptedEnv(true);
            PpoTrainer trainer = new PpoTrainer(env, net, config, 1, 100);
            trainer.collectRollout();
            trainer.collectRollout();

            // 4 passos em episódios de 3: um reset inicial e um após o terceiro passo
            assertEquals(List.of(100L, 101L), env.seeds);
        }
    }

    @Test
    void learnsToMatchTheObservation() {
        PpoConfig config = new PpoConfig(0.9, 0.95, 0.2, 0.5, 0.0, 3e-3, 0.5, 128, 4, 32, 16);
        try (ActorCritic net = new ActorCritic(2, 2, config, 2)) {
            List<PpoTrainer.Progress> history = new ArrayList<>();
            new PpoTrainer(new MatchEnv(), net, config, 2, 0).train(128 * 30, history::add);

            assertEquals(30, history.size());
            assertTrue(history.getLast().meanReturn() > 9.0, "retorno " + history.getLast());
            assertEquals(0, net.greedyAction(new float[] {1f, 0f}));
            assertEquals(1, net.greedyAction(new float[] {0f, 1f}));
        }
    }
}
