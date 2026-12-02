package movix.app;

import java.nio.file.Path;
import java.util.List;
import movix.scenario.DemandSegment;
import movix.scenario.RouteFileWriter;
import movix.scenario.Scenario;
import movix.sim.LibsumoSimulator;
import movix.sim.SimulationRun;

/** Mede o fluxo de saturação: verde permanente e demanda muito acima da capacidade. */
final class CalibrateCommand {

    private static final int WARM_UP = 300;
    private static final int DURATION = 1800;
    private static final int APPROACHES_WITH_GREEN = 2;

    private CalibrateCommand() {}

    static void run() {
        Path routes = Path.of("runs", "calibrate", "saturation.rou.xml");
        RouteFileWriter.write(
                new Scenario(
                        "saturacao",
                        List.of(new DemandSegment(0, WARM_UP + DURATION, 3000, 0))),
                routes);

        long startMillis = System.currentTimeMillis();
        int arrived = 0;
        try (LibsumoSimulator simulator = new LibsumoSimulator(Main.NETWORK)) {
            simulator.start(new SimulationRun(1, routes, null));
            simulator.setSignalState("GGrrGGrr");
            for (int second = 1; second <= WARM_UP + DURATION; second++) {
                simulator.step();
                simulator.haltedPerApproach();
                if (second > WARM_UP) {
                    arrived += simulator.arrivedLastStep();
                }
            }
        }
        double seconds = (System.currentTimeMillis() - startMillis) / 1000.0;

        double saturation = arrived * 3600.0 / DURATION / APPROACHES_WITH_GREEN;
        System.out.printf("Fluxo de saturacao: %.0f veiculos/h por aproximacao%n", saturation);
        System.out.printf(
                "Velocidade: %.0f passos simulados/s (com filas cheias)%n",
                (WARM_UP + DURATION) / seconds);
    }
}
