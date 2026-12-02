package movix.app;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import movix.control.ActuatedController;
import movix.control.Controller;
import movix.control.PpoController;
import movix.control.Webster;
import movix.env.SignalTiming;
import movix.env.TrafficLightEnv;
import movix.eval.EpisodeMetrics;
import movix.eval.Evaluator;
import movix.rl.ActorCritic;
import movix.rl.PpoConfig;
import movix.scenario.Scenario;
import movix.scenario.Scenarios;
import movix.sim.LibsumoSimulator;

/** Compara os controladores nos mesmos cenários e seeds, nunca usadas no treino. */
final class EvaluateCommand {

    /** Medido pelo comando calibrate. */
    static final double SATURATION_FLOW = 1702;

    record Row(String scenario, String controller, long seed, EpisodeMetrics metrics) {}

    private EvaluateCommand() {}

    /**
     * @param firstSeed 4001 para validação (decisões de ajuste); 6001 para o resultado final
     * @param modelDirectories sem modelos, só os planos fixos rodam, em runs/baseline-seed
     */
    static void run(long firstSeed, int seedCount, List<String> modelDirectories)
            throws IOException {
        String prefix = modelDirectories.isEmpty() ? "baseline-" : "evaluation-";
        Path directory = Path.of("runs", prefix + firstSeed);
        Files.createDirectories(directory);

        List<ActorCritic> networks = new ArrayList<>();
        List<Row> rows = new ArrayList<>();
        try (LibsumoSimulator simulator = new LibsumoSimulator(Main.NETWORK)) {
            Evaluator evaluator = new Evaluator(simulator, directory);
            List<Controller> policies = new ArrayList<>();
            for (String model : modelDirectories) {
                ActorCritic network =
                        new ActorCritic(
                                TrafficLightEnv.OBSERVATION_SIZE, 2, PpoConfig.trafficLight(), 0);
                network.load(Path.of(model));
                networks.add(network);
                policies.add(new PpoController("ppo-" + networks.size(), network));
            }

            for (Scenario scenario : Scenarios.evaluation()) {
                List<Controller> controllers = new ArrayList<>();
                controllers.add(
                        Webster.controllerFor(
                                scenario, SATURATION_FLOW, SignalTiming.defaults()));
                if (scenario.segments().size() > 1) {
                    controllers.add(
                            Webster.periodControllerFor(
                                    scenario, SATURATION_FLOW, SignalTiming.defaults()));
                }
                controllers.add(new ActuatedController());
                controllers.addAll(policies);

                for (Controller controller : controllers) {
                    for (long seed = 0; seed < seedCount; seed++) {
                        long evaluationSeed = firstSeed + seed;
                        rows.add(
                                new Row(
                                        scenario.name(),
                                        controller.name(),
                                        evaluationSeed,
                                        evaluator.run(controller, scenario, evaluationSeed)));
                    }
                    System.out.println("concluido: " + scenario.name() + " / " + controller.name());
                }
            }
        } finally {
            networks.forEach(ActorCritic::close);
        }

        writeResults(directory.resolve("results.csv"), rows);
        writeSummary(directory.resolve("summary.csv"), rows);
    }

    static void writeResults(Path file, List<Row> rows) throws IOException {
        try (PrintWriter csv = new PrintWriter(Files.newBufferedWriter(file))) {
            csv.println(
                    "scenario,controller,seed,avg_waiting_s,avg_queue,throughput,"
                            + "total_waiting_veh_s,unfinished");
            for (Row row : rows) {
                EpisodeMetrics m = row.metrics();
                csv.printf(
                        Locale.ROOT,
                        "%s,%s,%d,%.3f,%.3f,%d,%d,%d%n",
                        row.scenario(),
                        row.controller(),
                        row.seed(),
                        m.averageWaiting(),
                        m.averageQueue(),
                        m.throughput(),
                        m.totalWaiting(),
                        m.unfinished());
            }
        }
    }

    /** Agrupa por cenário e família (todas as seeds de treino do PPO formam uma família). */
    static void writeSummary(Path file, List<Row> rows) throws IOException {
        Map<String, List<EpisodeMetrics>> groups = new LinkedHashMap<>();
        for (Row row : rows) {
            String family = row.controller().split("-")[0];
            groups.computeIfAbsent(row.scenario() + "," + family, k -> new ArrayList<>())
                    .add(row.metrics());
        }

        try (PrintWriter csv = new PrintWriter(Files.newBufferedWriter(file))) {
            String header =
                    "scenario,controller,runs,avg_waiting_mean,avg_waiting_std,avg_queue_mean,"
                            + "avg_queue_std,throughput_mean,throughput_std,total_waiting_mean,"
                            + "total_waiting_std,unfinished_mean";
            csv.println(header);
            System.out.println(header);
            for (Map.Entry<String, List<EpisodeMetrics>> group : groups.entrySet()) {
                List<EpisodeMetrics> m = group.getValue();
                String line =
                        String.format(
                                Locale.ROOT,
                                "%s,%d,%s,%s,%s,%s,%.2f",
                                group.getKey(),
                                m.size(),
                                meanStd(m.stream().mapToDouble(EpisodeMetrics::averageWaiting).toArray()),
                                meanStd(m.stream().mapToDouble(EpisodeMetrics::averageQueue).toArray()),
                                meanStd(m.stream().mapToDouble(EpisodeMetrics::throughput).toArray()),
                                meanStd(m.stream().mapToDouble(EpisodeMetrics::totalWaiting).toArray()),
                                m.stream().mapToDouble(EpisodeMetrics::unfinished).average().orElse(0));
                csv.println(line);
                System.out.println(line);
            }
        }
    }

    private static String meanStd(double[] values) {
        double mean = 0;
        for (double value : values) {
            mean += value;
        }
        mean /= values.length;

        double variance = 0;
        for (double value : values) {
            variance += (value - mean) * (value - mean);
        }
        double std = values.length > 1 ? Math.sqrt(variance / (values.length - 1)) : 0;
        return String.format(Locale.ROOT, "%.2f,%.2f", mean, std);
    }
}
