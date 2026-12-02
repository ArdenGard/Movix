package movix.rl;

import java.util.List;

/**
 * Generalized Advantage Estimation com passos de duração variável.
 *
 * <pre>
 * delta_t = r_t + gamma^tau_t * (1 - terminated_t) * V(s_{t+1}) - V(s_t)
 * A_t     = delta_t + gamma^tau_t * lambda^tau_t * (1 - episodeEnd_t) * A_{t+1}
 * </pre>
 *
 * <p>Gamma e lambda valem por unidade de tempo, então mudar o intervalo de decisão não muda o
 * horizonte em segundos.
 */
public final class Gae {

    private Gae() {}

    public static double[] advantages(List<Transition> transitions, double gamma, double lambda) {
        double[] advantages = new double[transitions.size()];
        double nextAdvantage = 0.0;

        for (int t = transitions.size() - 1; t >= 0; t--) {
            Transition transition = transitions.get(t);
            double discount = Math.pow(gamma, transition.tau());
            double bootstrap = transition.terminated() ? 0.0 : transition.nextValue();
            double delta = transition.reward() + discount * bootstrap - transition.value();
            double carried = transition.episodeEnd() ? 0.0 : nextAdvantage;

            advantages[t] = delta + discount * Math.pow(lambda, transition.tau()) * carried;
            nextAdvantage = advantages[t];
        }
        return advantages;
    }

    /** Média zero e desvio um; um mini-lote constante vira zeros, sem divisão por zero. */
    public static float[] normalize(float[] values) {
        double mean = 0.0;
        for (float value : values) {
            mean += value;
        }
        mean /= values.length;

        double variance = 0.0;
        for (float value : values) {
            variance += (value - mean) * (value - mean);
        }
        double std = Math.sqrt(variance / values.length);

        float[] normalized = new float[values.length];
        for (int i = 0; i < values.length; i++) {
            normalized[i] = (float) ((values[i] - mean) / (std + 1e-8));
        }
        return normalized;
    }

    /** Alvo do crítico: R_t = A_t + V(s_t). */
    public static double[] returns(List<Transition> transitions, double[] advantages) {
        double[] returns = new double[advantages.length];
        for (int t = 0; t < advantages.length; t++) {
            returns[t] = advantages[t] + transitions.get(t).value();
        }
        return returns;
    }
}
