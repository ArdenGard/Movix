package movix.app;

import java.nio.file.Path;
import java.util.List;
import movix.env.Intersection;
import movix.scenario.Caxambu;
import movix.scenario.Latorre;

/**
 * Cruzamento real com demanda estimada. Só o que é próprio do lugar fica aqui; treino, avaliação e
 * controladores são os mesmos para todos.
 *
 * @param <D> tipo da demanda do lugar
 */
interface Site<D> {

    /** Prefixo das pastas em {@code runs/}. */
    String name();

    Path network();

    Intersection intersection();

    /** Veículos por hora de verde em uma faixa, usado pelo Webster. */
    double saturation();

    /** Nomes dos cenários de avaliação, na ordem em que são rodados. */
    List<String> scenarios();

    D demand(String scenario, long seed);

    D training(long seed);

    void writeRoutes(D demand, Path file);

    /** Fluxo crítico médio de cada fase, para o plano de Webster. */
    double[] meanCriticalFlows(D demand);

    /** Modelo escolhido para o resultado final, usado na demonstração. */
    Path demoModel();

    /** Enquadramento do SUMO-GUI no cruzamento. */
    Path guiSettings();

    /** Cenário só da demonstração, com carga de 50%. */
    String LIGHT = "leve";

    static Site<Caxambu.Demand> caxambu() {
        return new Site<>() {
            @Override
            public String name() {
                return "caxambu";
            }

            @Override
            public Path network() {
                return Path.of("sumo", "caxambu.net.xml");
            }

            @Override
            public Intersection intersection() {
                return Intersection.caxambu();
            }

            @Override
            public double saturation() {
                return Caxambu.SATURATION;
            }

            @Override
            public List<String> scenarios() {
                return List.of("moderado", "alto", "pico", Caxambu.DYNAMIC);
            }

            @Override
            public Path demoModel() {
                return Path.of("runs", "caxambu-imitacao-train-seed1", "model");
            }

            @Override
            public Path guiSettings() {
                return Path.of("sumo", "caxambu.gui.xml");
            }

            @Override
            public Caxambu.Demand demand(String scenario, long seed) {
                if (scenario.equals(Caxambu.DYNAMIC)) {
                    return Caxambu.dynamic(seed);
                }
                if (scenario.equals(LIGHT)) {
                    return Caxambu.light();
                }
                return Caxambu.evaluation().stream()
                        .filter(d -> d.name().equals(scenario))
                        .findFirst()
                        .orElseThrow();
            }

            @Override
            public Caxambu.Demand training(long seed) {
                return Caxambu.randomTraining(seed);
            }

            @Override
            public void writeRoutes(Caxambu.Demand demand, Path file) {
                Caxambu.writeRoutes(demand, file);
            }

            @Override
            public double[] meanCriticalFlows(Caxambu.Demand demand) {
                return Caxambu.meanCriticalFlows(demand);
            }
        };
    }

    static Site<Latorre.Demand> latorre() {
        return new Site<>() {
            @Override
            public String name() {
                return "latorre";
            }

            @Override
            public Path network() {
                return Path.of("sumo", "latorre.net.xml");
            }

            @Override
            public Intersection intersection() {
                return Intersection.latorre();
            }

            @Override
            public double saturation() {
                return Latorre.SATURATION;
            }

            @Override
            public List<String> scenarios() {
                return List.of("moderado", "alto", "pico", Latorre.DYNAMIC);
            }

            @Override
            public Path demoModel() {
                return Path.of("runs", "latorre-imitacao-train-seed1", "model");
            }

            @Override
            public Path guiSettings() {
                return Path.of("sumo", "latorre.gui.xml");
            }

            @Override
            public Latorre.Demand demand(String scenario, long seed) {
                if (scenario.equals(Latorre.DYNAMIC)) {
                    return Latorre.dynamic(seed);
                }
                if (scenario.equals(LIGHT)) {
                    return Latorre.light();
                }
                return Latorre.evaluation().stream()
                        .filter(d -> d.name().equals(scenario))
                        .findFirst()
                        .orElseThrow();
            }

            @Override
            public Latorre.Demand training(long seed) {
                return Latorre.randomTraining(seed);
            }

            @Override
            public void writeRoutes(Latorre.Demand demand, Path file) {
                Latorre.writeRoutes(demand, file);
            }

            @Override
            public double[] meanCriticalFlows(Latorre.Demand demand) {
                return Latorre.meanCriticalFlows(demand);
            }
        };
    }
}
