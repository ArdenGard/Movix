package movix.app;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Locale;
import movix.control.ActuatedController;
import movix.control.Controller;
import movix.control.PpoController;
import movix.env.Intersection;
import movix.env.SignalTiming;
import movix.eval.EpisodeMetrics;
import movix.eval.Evaluator;
import movix.rl.ActorCritic;
import movix.rl.PpoConfig;
import movix.sim.GuiSimulator;

/** Mostra um cenário no SUMO-GUI em tempo real, com o controlador escolhido no semáforo. */
final class DemoCommand {

    private DemoCommand() {}

    /**
     * @param scenario leve, moderado, alto, pico ou dinamico
     * @param controllerName ppo (modelo escolhido do cruzamento), atuado ou webster
     */
    static <D> void run(Site<D> site, String scenario, String controllerName, long seed)
            throws IOException {
        Intersection intersection = site.intersection();
        D demand = site.demand(scenario, seed);
        Path directory =
                Path.of("runs", "demo", site.name() + "-" + scenario + "-" + controllerName);

        ActorCritic network = null;
        try {
            Controller controller =
                    switch (controllerName) {
                        case "ppo" -> {
                            network =
                                    new ActorCritic(
                                            intersection.observationSize(),
                                            2,
                                            PpoConfig.trafficLight(),
                                            0);
                            network.load(site.demoModel());
                            yield new PpoController("ppo", network);
                        }
                        case "atuado" -> new ActuatedController(intersection);
                        case "webster" ->
                                SiteCommand.webster(site, demand, SignalTiming.defaults());
                        default ->
                                throw new IllegalArgumentException(
                                        "controlador desconhecido: " + controllerName
                                                + " (use ppo, atuado ou webster)");
                    };

            System.out.printf(
                    "%s, cenário %s, controle %s, seed %d.%n"
                            + "Tempo real: 1 h de chegadas e mais 15 min para a rede esvaziar."
                            + " Feche esta janela para parar.%n",
                    site.name(),
                    scenario,
                    controllerName,
                    seed);
            try (GuiSimulator gui =
                    new GuiSimulator(
                            site.network(),
                            intersection.trafficLight(),
                            intersection.lanes(),
                            site.guiSettings())) {
                EpisodeMetrics metrics =
                        new Evaluator(gui, directory, intersection)
                                .run(
                                        controller,
                                        scenario,
                                        file -> site.writeRoutes(demand, file),
                                        seed);
                System.out.printf(
                        Locale.ROOT,
                        "Fim. Espera média %.2f s, fila média %.2f veículos, %d viagens"
                                + " concluídas na hora de demanda.%n",
                        metrics.averageWaiting(),
                        metrics.averageQueue(),
                        metrics.throughput());
            }
        } finally {
            if (network != null) {
                network.close();
            }
        }
    }
}
