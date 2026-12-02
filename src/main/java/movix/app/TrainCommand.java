package movix.app;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Random;
import java.util.function.BiConsumer;
import movix.control.ActuatedController;
import movix.env.EnvConfig;
import movix.env.Intersection;
import movix.env.TrafficLightEnv;
import movix.rl.ActorCritic;
import movix.rl.Imitation;
import movix.rl.PpoConfig;
import movix.rl.PpoTrainer;
import movix.scenario.RouteFileWriter;
import movix.scenario.Scenarios;
import movix.sim.LibsumoSimulator;
import movix.sim.SimulationRun;

/** Treina um modelo com demanda aleatória e grava progresso e pesos. */
final class TrainCommand {

    private static final int IMITATION_EPISODES = 40;
    private static final int IMITATION_EPOCHS = 50;
    /** Longe das seeds de episódio usadas pelo PPO, que começam em seed * 1_000_000. */
    private static final long IMITATION_SEED_OFFSET = 900_000L;
    /** Com 3e-4, o PPO se afastou da regra copiada e piorou no cenário de pico. */
    private static final double FINE_TUNING_LEARNING_RATE = 3e-5;

    private TrainCommand() {}

    static void run(int seed, long steps) throws IOException {
        run(
                Path.of("runs", "train-seed" + seed),
                Main.NETWORK,
                Intersection.synthetic(),
                (episodeSeed, routes) ->
                        RouteFileWriter.write(Scenarios.randomTraining(episodeSeed), routes),
                seed,
                steps,
                false);
    }

    /**
     * @param routeWriter grava no arquivo as rotas de treino do episódio com a seed recebida
     * @param imitateRule pré-treina copiando a regra atuada antes de começar o PPO
     */
    static void run(
            Path directory,
            Path networkFile,
            Intersection intersection,
            BiConsumer<Long, Path> routeWriter,
            int seed,
            long steps,
            boolean imitateRule)
            throws IOException {
        Files.createDirectories(directory);
        Path routes = directory.resolve("episode.rou.xml");

        PpoConfig config = PpoConfig.trafficLight();
        long start = System.currentTimeMillis();

        try (LibsumoSimulator simulator =
                        new LibsumoSimulator(
                                networkFile, intersection.trafficLight(), intersection.lanes());
                ActorCritic network =
                        new ActorCritic(intersection.observationSize(), 2, config, seed);
                PrintWriter csv = new PrintWriter(Files.newBufferedWriter(directory.resolve("progress.csv")))) {

            TrafficLightEnv environment =
                    new TrafficLightEnv(
                            simulator,
                            episodeSeed -> {
                                routeWriter.accept(episodeSeed, routes);
                                return new SimulationRun(episodeSeed, routes, null);
                            },
                            EnvConfig.training(),
                            intersection);
            environment.setSkipEmptyPhases(true);

            if (imitateRule) {
                pretrain(environment, network, intersection, config, seed);
                network.save(directory.resolve("model-imitation"));
                network.setLearningRate(FINE_TUNING_LEARNING_RATE);
            }

            csv.println("update,steps,episodes,mean_return,policy,value,entropy,kl,clip,grad_norm");
            new PpoTrainer(environment, network, config, seed, seed * 1_000_000L)
                    .train(
                            steps,
                            p -> {
                                writeRow(csv, p);
                                long seconds = (System.currentTimeMillis() - start) / 1000;
                                System.out.printf(
                                        Locale.ROOT,
                                        "update=%d passos=%d episodios=%d retorno=%.1f"
                                                + " valor=%.3f entropia=%.3f kl=%.4f t=%ds%n",
                                        p.update(),
                                        p.steps(),
                                        p.episodes(),
                                        p.meanReturn(),
                                        p.metrics().valueLoss(),
                                        p.metrics().entropy(),
                                        p.metrics().approxKl(),
                                        seconds);
                            });
            network.save(directory.resolve("model"));
        }
        System.out.println("Modelo salvo em " + directory.resolve("model"));
    }

    private static void pretrain(
            TrafficLightEnv environment,
            ActorCritic network,
            Intersection intersection,
            PpoConfig config,
            int seed) {
        ActuatedController rule = new ActuatedController(intersection);
        Imitation.Dataset data =
                Imitation.collect(
                        environment,
                        observation -> rule.decide(observation, 0),
                        IMITATION_EPISODES,
                        seed * 1_000_000L + IMITATION_SEED_OFFSET,
                        config.gamma());
        double loss =
                Imitation.fit(network, data, config, IMITATION_EPOCHS, new Random(seed));
        double[] accuracy = Imitation.accuracyPerAction(network, data, 2);
        System.out.printf(
                Locale.ROOT,
                "imitacao: exemplos=%d loss=%.4f acerto_manter=%.4f acerto_trocar=%.4f%n",
                data.size(),
                loss,
                accuracy[TrafficLightEnv.KEEP],
                accuracy[TrafficLightEnv.SWITCH]);
    }

    private static void writeRow(PrintWriter csv, PpoTrainer.Progress p) {
        csv.printf(
                Locale.ROOT,
                "%d,%d,%d,%.4f,%.5f,%.5f,%.5f,%.6f,%.4f,%.4f%n",
                p.update(),
                p.steps(),
                p.episodes(),
                p.meanReturn(),
                p.metrics().policyLoss(),
                p.metrics().valueLoss(),
                p.metrics().entropy(),
                p.metrics().approxKl(),
                p.metrics().clipFraction(),
                p.metrics().gradNorm());
        csv.flush();
    }
}
