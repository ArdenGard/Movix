package movix.app;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.LongFunction;
import movix.control.ActuatedController;
import movix.control.Controller;
import movix.control.FixedTimeController;
import movix.control.PpoController;
import movix.control.Webster;
import movix.env.Intersection;
import movix.env.SignalTiming;
import movix.eval.Evaluator;
import movix.rl.ActorCritic;
import movix.rl.PpoConfig;
import movix.sim.LibsumoSimulator;

/** Treino e avaliação em um cruzamento real, com demanda estimada. */
final class SiteCommand {

    private SiteCommand() {}

    /** @param imitateRule pré-treina copiando a regra atuada antes de começar o PPO */
    static <D> void train(Site<D> site, int seed, long steps, boolean imitateRule)
            throws IOException {
        String prefix = site.name() + (imitateRule ? "-imitacao-train-seed" : "-train-seed");
        TrainCommand.run(
                Path.of("runs", prefix + seed),
                site.network(),
                site.intersection(),
                (episodeSeed, routes) -> site.writeRoutes(site.training(episodeSeed), routes),
                seed,
                steps,
                imitateRule);
    }

    /**
     * @param modelDirectories sem modelos, roda só o tempo fixo e a regra atuada
     */
    static <D> void evaluate(
            Site<D> site, long firstSeed, int seedCount, List<String> modelDirectories)
            throws IOException {
        String prefix = modelDirectories.isEmpty() ? "-baseline-" : "-evaluation-";
        Path directory = Path.of("runs", site.name() + prefix + firstSeed);
        Files.createDirectories(directory);

        Intersection intersection = site.intersection();
        SignalTiming timing = SignalTiming.defaults();
        List<ActorCritic> networks = new ArrayList<>();
        List<EvaluateCommand.Row> rows = new ArrayList<>();
        try (LibsumoSimulator simulator =
                new LibsumoSimulator(
                        site.network(), intersection.trafficLight(), intersection.lanes())) {
            Evaluator evaluator = new Evaluator(simulator, directory, intersection);
            List<Controller> policies = new ArrayList<>();
            for (String model : modelDirectories) {
                ActorCritic network =
                        new ActorCritic(
                                intersection.observationSize(), 2, PpoConfig.trafficLight(), 0);
                network.load(Path.of(model));
                networks.add(network);
                policies.add(new PpoController("ppo-" + networks.size(), network));
            }

            for (String scenario : site.scenarios()) {
                List<LongFunction<Controller>> controllers = new ArrayList<>();
                controllers.add(seed -> webster(site, site.demand(scenario, seed), timing));
                controllers.add(seed -> new ActuatedController(intersection));
                policies.forEach(policy -> controllers.add(seed -> policy));

                for (LongFunction<Controller> factory : controllers) {
                    String name = "";
                    for (long seed = firstSeed; seed < firstSeed + seedCount; seed++) {
                        Controller controller = factory.apply(seed);
                        D demand = site.demand(scenario, seed);
                        name = controller.name();
                        rows.add(
                                new EvaluateCommand.Row(
                                        scenario,
                                        name,
                                        seed,
                                        evaluator.run(
                                                controller,
                                                scenario,
                                                file -> site.writeRoutes(demand, file),
                                                seed)));
                    }
                    System.out.println("concluido: " + scenario + " / " + name);
                }
            }
        } finally {
            networks.forEach(ActorCritic::close);
        }

        EvaluateCommand.writeResults(directory.resolve("results.csv"), rows);
        EvaluateCommand.writeSummary(directory.resolve("summary.csv"), rows);
    }

    /** O plano fixo recebe a demanda média real da hora, o que favorece o tempo fixo. */
    static <D> Controller webster(Site<D> site, D demand, SignalTiming timing) {
        int[] greens = Webster.greens(site.meanCriticalFlows(demand), site.saturation(), timing);
        return new FixedTimeController(
                "webster", greens, site.intersection().firstPhaseIndex());
    }
}
