package movix.eval;

import java.nio.file.Path;
import java.util.function.Consumer;
import movix.control.Controller;
import movix.env.EnvConfig;
import movix.env.Intersection;
import movix.env.TrafficLightEnv;
import movix.rl.StepResult;
import movix.scenario.RouteFileWriter;
import movix.scenario.Scenario;
import movix.scenario.Scenarios;
import movix.sim.SimulationRun;
import movix.sim.TrafficSimulator;

/** Roda um controlador em um cenário e seed, e mede o resultado. */
public final class Evaluator {

    /** Depois da hora de demanda, tempo extra para os veículos restantes terminarem a viagem. */
    public static final int DRAIN_SECONDS = 900;

    private final TrafficSimulator simulator;
    private final Path workDirectory;
    private final Intersection intersection;

    public Evaluator(TrafficSimulator simulator, Path workDirectory) {
        this(simulator, workDirectory, Intersection.synthetic());
    }

    public Evaluator(TrafficSimulator simulator, Path workDirectory, Intersection intersection) {
        this.simulator = simulator;
        this.workDirectory = workDirectory;
        this.intersection = intersection;
    }

    public EpisodeMetrics run(Controller controller, Scenario scenario, long seed) {
        return run(controller, scenario.name(), file -> RouteFileWriter.write(scenario, file), seed);
    }

    /**
     * @param scenarioName nome usado no arquivo de rotas
     * @param routeWriter grava as rotas do cenário no arquivo recebido
     */
    public EpisodeMetrics run(
            Controller controller, String scenarioName, Consumer<Path> routeWriter, long seed) {
        Path routes = workDirectory.resolve(scenarioName + ".rou.xml");
        Path trips = workDirectory.resolve("tripinfo.xml");
        routeWriter.accept(routes);

        EnvConfig config =
                EnvConfig.training()
                        .with(
                                controller.decisionInterval(),
                                Scenarios.DEMAND_SECONDS + DRAIN_SECONDS);
        TrafficLightEnv environment =
                new TrafficLightEnv(
                        simulator, s -> new SimulationRun(s, routes, trips), config, intersection);
        environment.setSkipEmptyPhases(controller.skipsEmptyPhases());

        long[] totals = new long[2]; // veículo-segundos parados, chegadas
        int[] clock = new int[1];
        environment.setListener(
                (time, halted, arrived) -> {
                    clock[0] = time;
                    if (time <= Scenarios.DEMAND_SECONDS) {
                        totals[0] += halted;
                        totals[1] += arrived;
                    }
                });

        float[] observation = environment.reset(seed);
        boolean ended = false;
        while (!ended) {
            StepResult result = environment.step(controller.decide(observation, clock[0]));
            observation = result.observation();
            ended = result.episodeEnded();
        }
        simulator.close(); // o SUMO só grava o relatório ao encerrar

        TripInfoReader.Summary trips0 = TripInfoReader.read(trips);
        return new EpisodeMetrics(
                trips0.averageDelay(),
                totals[0] / (double) Scenarios.DEMAND_SECONDS,
                totals[1],
                totals[0],
                trips0.unfinished());
    }
}
