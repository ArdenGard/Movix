package movix.rl;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.function.ToIntFunction;

/**
 * Pré-treino por clonagem de comportamento: o ator aprende a copiar uma regra e o crítico aprende
 * o retorno obtido por ela. O PPO continua o treino a partir daí.
 */
public final class Imitation {

    /**
     * O episódio é cortado por tempo, e o retorno dos últimos passos ignora o que viria depois.
     * Com gamma = 0,99, o que fica além desse trecho pesa 13%.
     */
    static final double DISCARDED_TAIL_TAU = 200;

    /** Exemplos da regra; os retornos estão na mesma posição das observações. */
    public record Dataset(float[][] observations, int[] actions, float[] returns) {
        public int size() {
            return actions.length;
        }
    }

    private Imitation() {}

    public static Dataset collect(
            Environment environment,
            ToIntFunction<float[]> teacher,
            int episodes,
            long firstEpisodeSeed,
            double gamma) {
        List<float[]> observations = new ArrayList<>();
        List<Integer> actions = new ArrayList<>();
        List<Float> returns = new ArrayList<>();

        for (int episode = 0; episode < episodes; episode++) {
            List<float[]> seen = new ArrayList<>();
            List<Integer> taken = new ArrayList<>();
            List<StepResult> results = new ArrayList<>();

            float[] observation = environment.reset(firstEpisodeSeed + episode);
            StepResult result;
            do {
                int action = teacher.applyAsInt(observation);
                result = environment.step(action);
                seen.add(observation);
                taken.add(action);
                results.add(result);
                observation = result.observation();
            } while (!result.episodeEnded());

            double discounted = 0;
            double tail = 0;
            for (int i = results.size() - 1; i >= 0; i--) {
                StepResult step = results.get(i);
                discounted = step.reward() + Math.pow(gamma, step.tau()) * discounted;
                tail += step.tau();
                if (tail >= DISCARDED_TAIL_TAU) {
                    observations.add(seen.get(i));
                    actions.add(taken.get(i));
                    returns.add((float) discounted);
                }
            }
        }

        int[] actionArray = new int[actions.size()];
        float[] returnArray = new float[returns.size()];
        for (int i = 0; i < actionArray.length; i++) {
            actionArray[i] = actions.get(i);
            returnArray[i] = returns.get(i);
        }
        return new Dataset(observations.toArray(new float[0][]), actionArray, returnArray);
    }

    /** @return loss média da última época */
    public static double fit(
            ActorCritic network, Dataset data, PpoConfig config, int epochs, Random random) {
        List<Integer> order = new ArrayList<>(data.size());
        for (int i = 0; i < data.size(); i++) {
            order.add(i);
        }

        double lastEpochLoss = Double.NaN;
        for (int epoch = 0; epoch < epochs; epoch++) {
            Collections.shuffle(order, random);
            double sum = 0;
            int batches = 0;
            for (int start = 0; start < data.size(); start += config.minibatchSize()) {
                int count = Math.min(config.minibatchSize(), data.size() - start);
                float[][] observations = new float[count][];
                int[] actions = new int[count];
                float[] returns = new float[count];
                for (int i = 0; i < count; i++) {
                    int index = order.get(start + i);
                    observations[i] = data.observations()[index];
                    actions[i] = data.actions()[index];
                    returns[i] = data.returns()[index];
                }
                sum += network.trainImitation(observations, actions, returns, config);
                batches++;
            }
            lastEpochLoss = sum / batches;
        }
        return lastEpochLoss;
    }

    /** Fração de acerto da política determinística, entre os exemplos de cada ação. */
    public static double[] accuracyPerAction(ActorCritic network, Dataset data, int actionCount) {
        int[] hits = new int[actionCount];
        int[] totals = new int[actionCount];
        for (int i = 0; i < data.size(); i++) {
            totals[data.actions()[i]]++;
            if (network.greedyAction(data.observations()[i]) == data.actions()[i]) {
                hits[data.actions()[i]]++;
            }
        }
        double[] accuracy = new double[actionCount];
        for (int action = 0; action < actionCount; action++) {
            accuracy[action] = totals[action] == 0 ? Double.NaN : hits[action] / (double) totals[action];
        }
        return accuracy;
    }
}
