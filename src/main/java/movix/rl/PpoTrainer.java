package movix.rl;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.function.Consumer;

/** Ciclo do PPO: coletar um rollout, calcular alvos, atualizar as redes e repetir. */
public final class PpoTrainer {

    /** Resumo de uma atualização; {@code meanReturn} é NaN se nenhum episódio terminou. */
    public record Progress(
            int update, long steps, int episodes, double meanReturn, PpoMetrics metrics) {}

    private final Environment environment;
    private final ActorCritic network;
    private final PpoConfig config;
    private final Random random;
    private final RolloutBuffer buffer;

    private long nextEpisodeSeed;
    private float[] observation;
    private double episodeReturn;
    private int episodesFinished;
    private double finishedReturnSum;
    private int finishedInRollout;

    public PpoTrainer(
            Environment environment,
            ActorCritic network,
            PpoConfig config,
            long randomSeed,
            long firstEpisodeSeed) {
        this.environment = environment;
        this.network = network;
        this.config = config;
        this.random = new Random(randomSeed);
        this.buffer = new RolloutBuffer(config.rolloutSize());
        this.nextEpisodeSeed = firstEpisodeSeed;
    }

    public void train(long totalSteps, Consumer<Progress> listener) {
        long steps = 0;
        int update = 0;
        while (steps < totalSteps) {
            collectRollout();
            steps += buffer.size();
            update++;

            double meanReturn =
                    finishedInRollout == 0 ? Double.NaN : finishedReturnSum / finishedInRollout;
            PpoMetrics metrics = updateNetworks();
            listener.accept(new Progress(update, steps, episodesFinished, meanReturn, metrics));
        }
    }

    /** Preenche o buffer, continuando o episódio em andamento entre rollouts. */
    void collectRollout() {
        buffer.clear();
        finishedReturnSum = 0.0;
        finishedInRollout = 0;

        if (observation == null) {
            startEpisode();
        }
        while (!buffer.isFull()) {
            ActorCritic.ActionSample sample = network.act(observation, random);
            StepResult result = environment.step(sample.action());

            double nextValue = result.terminated() ? 0.0 : network.value(result.observation());
            buffer.add(
                    new Transition(
                            observation,
                            sample.action(),
                            sample.logProb(),
                            sample.value(),
                            result.reward(),
                            nextValue,
                            result.terminated(),
                            result.episodeEnded(),
                            result.tau()));

            episodeReturn += result.reward();
            if (result.episodeEnded()) {
                episodesFinished++;
                finishedInRollout++;
                finishedReturnSum += episodeReturn;
                startEpisode();
            } else {
                observation = result.observation();
            }
        }
    }

    private void startEpisode() {
        observation = environment.reset(nextEpisodeSeed++);
        episodeReturn = 0.0;
    }

    /** Executa as épocas e devolve a média das métricas dos mini-lotes. */
    private PpoMetrics updateNetworks() {
        RolloutBatch batch = buffer.toBatch(config.gamma(), config.lambda());
        List<Integer> order = new ArrayList<>(batch.size());
        for (int i = 0; i < batch.size(); i++) {
            order.add(i);
        }

        List<PpoMetrics> all = new ArrayList<>();
        for (int epoch = 0; epoch < config.epochs(); epoch++) {
            Collections.shuffle(order, random);
            for (int start = 0; start < batch.size(); start += config.minibatchSize()) {
                int end = Math.min(start + config.minibatchSize(), batch.size());
                int[] indices = new int[end - start];
                for (int i = start; i < end; i++) {
                    indices[i - start] = order.get(i);
                }
                all.add(network.trainMinibatch(batch.subset(indices), config));
            }
        }
        return average(all);
    }

    private static PpoMetrics average(List<PpoMetrics> metrics) {
        float policy = 0, value = 0, entropy = 0, kl = 0, clip = 0;
        double norm = 0;
        for (PpoMetrics m : metrics) {
            policy += m.policyLoss();
            value += m.valueLoss();
            entropy += m.entropy();
            kl += m.approxKl();
            clip += m.clipFraction();
            norm += m.gradNorm();
        }
        int n = metrics.size();
        return new PpoMetrics(policy / n, value / n, entropy / n, kl / n, clip / n, norm / n);
    }

    RolloutBuffer buffer() {
        return buffer;
    }
}
