package movix.app;

import movix.rl.ActorCritic;
import movix.rl.CartPole;
import movix.rl.Environment;
import movix.rl.PpoConfig;
import movix.rl.PpoTrainer;
import movix.rl.StepResult;

/** Prova de que o PPO aprende: critério é média gulosa >= 450 em 3 de 3 seeds. */
final class CartPoleValidation {

    private static final long TOTAL_STEPS = 300_000;
    private static final int EVALUATION_EPISODES = 20;
    private static final double REQUIRED_RETURN = 450;

    private CartPoleValidation() {}

    static boolean run() {
        PpoConfig config = PpoConfig.defaults();
        boolean allPassed = true;
        for (int seed = 1; seed <= 3; seed++) {
            long start = System.currentTimeMillis();
            Environment environment = new CartPole();
            try (ActorCritic network =
                    new ActorCritic(
                            environment.observationSize(),
                            environment.actionCount(),
                            config,
                            seed)) {
                new PpoTrainer(environment, network, config, seed, seed * 1_000_000L)
                        .train(TOTAL_STEPS, CartPoleValidation::log);

                double score = evaluate(network);
                long seconds = (System.currentTimeMillis() - start) / 1000;
                System.out.printf(
                        "SEED %d: retorno guloso medio = %.1f (%d s)%n", seed, score, seconds);
                allPassed &= score >= REQUIRED_RETURN;
            }
        }
        System.out.println(allPassed ? "APROVADO" : "REPROVADO");
        return allPassed;
    }

    private static double evaluate(ActorCritic network) {
        double total = 0;
        CartPole environment = new CartPole();
        for (int episode = 0; episode < EVALUATION_EPISODES; episode++) {
            float[] observation = environment.reset(900_000L + episode);
            boolean ended = false;
            while (!ended) {
                StepResult result = environment.step(network.greedyAction(observation));
                total += result.reward();
                observation = result.observation();
                ended = result.episodeEnded();
            }
        }
        return total / EVALUATION_EPISODES;
    }

    private static void log(PpoTrainer.Progress p) {
        if (p.update() % 10 == 0) {
            System.out.printf(
                    "update=%d passos=%d retorno=%.1f valor=%.3f entropia=%.3f kl=%.4f clip=%.2f%n",
                    p.update(),
                    p.steps(),
                    p.meanReturn(),
                    p.metrics().valueLoss(),
                    p.metrics().entropy(),
                    p.metrics().approxKl(),
                    p.metrics().clipFraction());
        }
    }
}
