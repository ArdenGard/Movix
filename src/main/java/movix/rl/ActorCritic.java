package movix.rl;

import ai.djl.Device;
import ai.djl.MalformedModelException;
import ai.djl.Model;
import ai.djl.engine.Engine;
import ai.djl.ndarray.NDArray;
import ai.djl.ndarray.NDList;
import ai.djl.ndarray.NDManager;
import ai.djl.ndarray.index.NDIndex;
import ai.djl.ndarray.types.Shape;
import ai.djl.nn.Activation;
import ai.djl.nn.Parameter;
import ai.djl.nn.ParallelBlock;
import ai.djl.nn.SequentialBlock;
import ai.djl.nn.core.Linear;
import ai.djl.training.DefaultTrainingConfig;
import ai.djl.training.GradientCollector;
import ai.djl.training.Trainer;
import ai.djl.training.loss.Loss;
import ai.djl.training.optimizer.Optimizer;
import ai.djl.util.Pair;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Redes de ator e crítico, independentes, treinadas por um único otimizador.
 *
 * <p>Regra de memória: todo tensor temporário nasce em um sub-gerenciador fechado no fim do
 * método, e dados entram e saem daqui como arrays Java.
 */
public final class ActorCritic implements AutoCloseable {

    /** Ação escolhida com o log-prob e o valor do estado em que foi escolhida. */
    public record ActionSample(int action, double logProb, double value) {}

    private static final String MODEL_NAME = "actor-critic";

    private final Model model;
    private final DefaultTrainingConfig trainingConfig;
    private final int observationSize;
    private float learningRate;
    private Trainer trainer;
    private int skippedUpdates;

    /** Quantos descartes são detalhados no log; depois disso, só são contados. */
    private static final int MAX_SKIP_REPORTS = 20;

    public ActorCritic(int observationSize, int actionCount, PpoConfig config, int seed) {
        Engine.getInstance().setRandomSeed(seed);
        this.observationSize = observationSize;
        this.learningRate = (float) config.learningRate();
        this.model = Model.newInstance(MODEL_NAME, Device.cpu());
        this.model.setBlock(buildBlock(actionCount, config.hiddenSize()));

        Optimizer adam =
                Optimizer.adam()
                        .optLearningRateTracker((parameter, update) -> learningRate)
                        .optEpsilon(1e-5f)
                        .build();
        // A Loss é exigida pela API do Trainer, mas não é usada: a loss real vem de PpoLoss.
        this.trainingConfig =
                new DefaultTrainingConfig(Loss.l2Loss())
                        .optOptimizer(adam)
                        .optDevices(new Device[] {Device.cpu()});
        this.trainer = model.newTrainer(trainingConfig);
        this.trainer.initialize(new Shape(1, observationSize));
    }

    private static ParallelBlock buildBlock(int actionCount, int hiddenSize) {
        ParallelBlock block =
                new ParallelBlock(
                        outputs ->
                                new NDList(
                                        outputs.get(0).singletonOrThrow(),
                                        outputs.get(1).singletonOrThrow()));
        block.add(mlp(hiddenSize, actionCount));
        block.add(mlp(hiddenSize, 1));
        return block;
    }

    private static SequentialBlock mlp(int hiddenSize, int outputSize) {
        return new SequentialBlock()
                .add(Linear.builder().setUnits(hiddenSize).build())
                .add(Activation::tanh)
                .add(Linear.builder().setUnits(hiddenSize).build())
                .add(Activation::tanh)
                .add(Linear.builder().setUnits(outputSize).build());
    }

    /** Vale para as próximas atualizações; o estado do otimizador é mantido. */
    public void setLearningRate(double learningRate) {
        this.learningRate = (float) learningRate;
    }

    public void save(Path directory) throws IOException {
        Files.createDirectories(directory);
        model.save(directory, MODEL_NAME);
    }

    /**
     * Substitui os pesos por um modelo salvo. O Trainer é recriado porque guarda em cache as
     * referências aos pesos: sem isso, a rede continuaria usando os pesos anteriores.
     */
    public void load(Path directory) throws IOException {
        trainer.close();
        try {
            model.load(directory, MODEL_NAME);
        } catch (MalformedModelException e) {
            throw new IOException("modelo inválido em " + directory, e);
        }
        trainer = model.newTrainer(trainingConfig);
    }

    /** Amostra uma ação da política atual. */
    public ActionSample act(float[] observation, Random random) {
        try (NDManager manager = newScope()) {
            NDList output = trainer.evaluate(new NDList(singleton(manager, observation)));
            float[] logProbs = output.get(0).logSoftmax(1).toFloatArray();
            float value = output.get(1).toFloatArray()[0];

            float[] probabilities = new float[logProbs.length];
            for (int i = 0; i < logProbs.length; i++) {
                probabilities[i] = (float) Math.exp(logProbs[i]);
            }
            int action = Categorical.sample(probabilities, random);
            return new ActionSample(action, logProbs[action], value);
        }
    }

    /** Ação mais provável; usada na avaliação. */
    public int greedyAction(float[] observation) {
        try (NDManager manager = newScope()) {
            NDList output = trainer.evaluate(new NDList(singleton(manager, observation)));
            return Categorical.argmax(output.get(0).toFloatArray());
        }
    }

    /** V(s), usado no bootstrap de truncamento e no fim do rollout. */
    public double value(float[] observation) {
        try (NDManager manager = newScope()) {
            NDList output = trainer.evaluate(new NDList(singleton(manager, observation)));
            return output.get(1).toFloatArray()[0];
        }
    }

    /** Uma atualização completa: normaliza vantagens, calcula gradientes, recorta e aplica. */
    public PpoMetrics trainMinibatch(RolloutBatch minibatch, PpoConfig config) {
        try (NDManager manager = newScope()) {
            PpoMetrics metrics = computeGradients(manager, minibatch, config);
            double gradNorm = gradientNorm();
            if (!Double.isFinite(gradNorm)
                    || !Float.isFinite(metrics.policyLoss())
                    || !Float.isFinite(metrics.valueLoss())) {
                skip(minibatch, metrics, gradNorm);
                return metrics.withGradNorm(gradNorm);
            }
            scaleGradients(config.maxGradNorm(), gradNorm);
            trainer.step();
            return metrics.withGradNorm(gradNorm);
        }
    }

    /** Mini-lotes descartados por perda ou gradiente não finito. */
    public int skippedUpdates() {
        return skippedUpdates;
    }

    /**
     * Descarta o passo. Sem isto, um gradiente NaN passava pelo recorte ("NaN > limite" é falso)
     * e o otimizador gravava NaN nos pesos. Os gradientes são zerados aqui porque quem os zera,
     * normalmente, é o passo do otimizador.
     */
    private void skip(RolloutBatch minibatch, PpoMetrics metrics, double gradNorm) {
        skippedUpdates++;
        for (Pair<String, Parameter> parameter : model.getBlock().getParameters()) {
            try (NDArray gradient = parameter.getValue().getArray().getGradient()) {
                gradient.set(new NDIndex("..."), 0f);
            }
        }
        if (skippedUpdates <= MAX_SKIP_REPORTS) {
            System.err.printf(
                    "aviso: mini-lote descartado (%d): perda_politica=%s perda_valor=%s norma=%s"
                            + " retornos_nao_finitos=%d vantagens_nao_finitas=%d"
                            + " observacoes_nao_finitas=%d maior_retorno=%.3g%n",
                    skippedUpdates,
                    metrics.policyLoss(),
                    metrics.valueLoss(),
                    gradNorm,
                    nonFinite(minibatch.returns()),
                    nonFinite(minibatch.advantages()),
                    java.util.Arrays.stream(minibatch.observations())
                            .mapToInt(ActorCritic::nonFinite)
                            .filter(count -> count > 0)
                            .count(),
                    maxAbs(minibatch.returns()));
        }
    }

    private static int nonFinite(float[] values) {
        int count = 0;
        for (float value : values) {
            if (!Float.isFinite(value)) {
                count++;
            }
        }
        return count;
    }

    private static double maxAbs(float[] values) {
        double max = 0;
        for (float value : values) {
            if (Float.isFinite(value)) {
                max = Math.max(max, Math.abs(value));
            }
        }
        return max;
    }

    /**
     * Uma atualização do pré-treino: o ator imita as ações e o crítico aprende os retornos.
     *
     * @return loss do mini-lote
     */
    public float trainImitation(
            float[][] observations, int[] actions, float[] returns, PpoConfig config) {
        long[] actionsAsLong = new long[actions.length];
        for (int i = 0; i < actions.length; i++) {
            actionsAsLong[i] = actions[i];
        }
        try (NDManager manager = newScope()) {
            NDArray actionArray = manager.create(actionsAsLong);
            NDArray returnArray = manager.create(returns);
            float loss;
            try (GradientCollector collector = trainer.newGradientCollector()) {
                NDList output = trainer.forward(new NDList(manager.create(observations)));
                NDArray logProbs =
                        output.get(0).logSoftmax(1).gather(actionArray.expandDims(1), 1).squeeze(1);
                NDArray values = output.get(1).squeeze(1);
                NDArray total =
                        logProbs.mean()
                                .neg()
                                .add(
                                        returnArray
                                                .sub(values)
                                                .pow(2)
                                                .mean()
                                                .mul((float) config.valueCoefficient()));
                collector.backward(total);
                loss = total.getFloat();
            }
            clipGradients(config.maxGradNorm());
            trainer.step();
            return loss;
        }
    }

    PpoMetrics computeGradients(NDManager manager, RolloutBatch batch, PpoConfig config) {
        long[] actionsAsLong = new long[batch.size()];
        for (int i = 0; i < actionsAsLong.length; i++) {
            actionsAsLong[i] = batch.actions()[i];
        }
        NDArray observations = manager.create(batch.observations());
        NDArray actions = manager.create(actionsAsLong);
        NDArray oldLogProbs = manager.create(batch.oldLogProbs());
        NDArray advantages = manager.create(Gae.normalize(batch.advantages()));
        NDArray returns = manager.create(batch.returns());

        try (GradientCollector collector = trainer.newGradientCollector()) {
            NDList output = trainer.forward(new NDList(observations));
            NDArray logits = output.get(0);
            NDArray values = output.get(1).squeeze(1);
            PpoLoss.Result result =
                    PpoLoss.compute(
                            logits, values, actions, oldLogProbs, advantages, returns, config);
            collector.backward(result.total());
            return result.metrics();
        }
    }

    /**
     * Recorte pela norma global. A norma é calculada em Java e cada referência devolvida por
     * {@code getGradient()} é fechada, pois cada chamada cria um objeto nativo novo.
     *
     * @return norma antes do recorte
     */
    double clipGradients(double maxNorm) {
        double totalNorm = gradientNorm();
        scaleGradients(maxNorm, totalNorm);
        return totalNorm;
    }

    private void scaleGradients(double maxNorm, double totalNorm) {
        if (totalNorm > maxNorm) {
            float coefficient = (float) (maxNorm / (totalNorm + 1e-6));
            for (Pair<String, Parameter> parameter : model.getBlock().getParameters()) {
                try (NDArray gradient = parameter.getValue().getArray().getGradient()) {
                    gradient.muli(coefficient);
                }
            }
        }
    }

    double gradientNorm() {
        double squared = 0.0;
        for (float component : gradients()) {
            squared += component * component;
        }
        return Math.sqrt(squared);
    }

    float[] gradients() {
        List<float[]> parts = new ArrayList<>();
        for (Pair<String, Parameter> parameter : model.getBlock().getParameters()) {
            try (NDArray gradient = parameter.getValue().getArray().getGradient()) {
                parts.add(gradient.toFloatArray());
            }
        }
        return concat(parts);
    }

    float[] parameters() {
        List<float[]> parts = new ArrayList<>();
        for (Pair<String, Parameter> parameter : model.getBlock().getParameters()) {
            parts.add(parameter.getValue().getArray().toFloatArray());
        }
        return concat(parts);
    }

    NDManager newScope() {
        return model.getNDManager().newSubManager();
    }

    private NDArray singleton(NDManager manager, float[] observation) {
        if (observation.length != observationSize) {
            throw new IllegalArgumentException(
                    "observação com " + observation.length + " posições; esperado "
                            + observationSize);
        }
        return manager.create(observation).expandDims(0);
    }

    private static float[] concat(List<float[]> parts) {
        int length = 0;
        for (float[] part : parts) {
            length += part.length;
        }
        float[] all = new float[length];
        int offset = 0;
        for (float[] part : parts) {
            System.arraycopy(part, 0, all, offset, part.length);
            offset += part.length;
        }
        return all;
    }

    @Override
    public void close() {
        trainer.close();
        model.close();
    }
}
