package movix.rl;

import java.util.ArrayList;
import java.util.List;

/**
 * Guarda as transições em objetos Java comuns, fora da memória nativa do DJL, para que
 * a coleta não acumule tensores entre as atualizações.
 */
public final class RolloutBuffer {

    private final int capacity;
    private final List<Transition> transitions;

    public RolloutBuffer(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("capacidade deve ser positiva: " + capacity);
        }
        this.capacity = capacity;
        this.transitions = new ArrayList<>(capacity);
    }

    public void add(Transition transition) {
        if (isFull()) {
            throw new IllegalStateException("buffer cheio: " + capacity);
        }
        transitions.add(transition);
    }

    public boolean isFull() {
        return transitions.size() == capacity;
    }

    public int size() {
        return transitions.size();
    }

    public void clear() {
        transitions.clear();
    }

    List<Transition> transitions() {
        return List.copyOf(transitions);
    }

    public RolloutBatch toBatch(double gamma, double lambda) {
        if (transitions.isEmpty()) {
            throw new IllegalStateException("buffer vazio");
        }
        double[] advantages = Gae.advantages(transitions, gamma, lambda);
        double[] returns = Gae.returns(transitions, advantages);

        int n = transitions.size();
        float[][] observations = new float[n][];
        int[] actions = new int[n];
        float[] logProbs = new float[n];
        float[] advantagesOut = new float[n];
        float[] returnsOut = new float[n];

        for (int i = 0; i < n; i++) {
            Transition transition = transitions.get(i);
            observations[i] = transition.observation();
            actions[i] = transition.action();
            logProbs[i] = (float) transition.logProb();
            advantagesOut[i] = (float) advantages[i];
            returnsOut[i] = (float) returns[i];
        }
        return new RolloutBatch(observations, actions, logProbs, advantagesOut, returnsOut);
    }
}
