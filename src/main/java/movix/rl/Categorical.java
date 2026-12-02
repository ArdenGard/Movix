package movix.rl;

import java.util.Random;

/** Amostragem de uma distribuição discreta com gerador Java, para ser reproduzível. */
public final class Categorical {

    private Categorical() {}

    public static int sample(float[] probabilities, Random random) {
        double total = 0.0;
        for (float probability : probabilities) {
            total += probability;
        }
        double threshold = random.nextDouble() * total;

        double cumulative = 0.0;
        int lastPossible = -1;
        for (int action = 0; action < probabilities.length; action++) {
            if (probabilities[action] > 0) {
                cumulative += probabilities[action];
                lastPossible = action;
                if (threshold < cumulative) {
                    return action;
                }
            }
        }
        if (lastPossible < 0) {
            throw new IllegalArgumentException("distribuição sem probabilidade positiva");
        }
        return lastPossible;
    }

    public static int argmax(float[] values) {
        int best = 0;
        for (int i = 1; i < values.length; i++) {
            if (values[i] > values[best]) {
                best = i;
            }
        }
        return best;
    }
}
