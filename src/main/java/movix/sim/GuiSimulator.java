package movix.sim;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.eclipse.sumo.libtraci.Lane;
import org.eclipse.sumo.libtraci.Simulation;
import org.eclipse.sumo.libtraci.StringVector;
import org.eclipse.sumo.libtraci.TrafficLight;
import org.eclipse.sumo.libtraci.Vehicle;

/**
 * Abre o SUMO-GUI e anda em tempo real: cada segundo simulado espera um segundo de relógio. Só
 * para demonstração; o treino e a avaliação usam {@link LibsumoSimulator}, que não abre janela.
 *
 * <p>Para o movimento parecer contínuo, cada segundo é feito de {@value #SUBSTEPS} passos menores.
 * O controlador continua decidindo a cada segundo, mas os carros andam de forma um pouco diferente
 * do treino (passo de 1 s), então os números da demonstração não substituem a avaliação.
 *
 * <p>Usa a libtraci, porque a libsumo roda o SUMO dentro da JVM, sem interface gráfica.
 */
public final class GuiSimulator implements TrafficSimulator {

    private static final long SECOND_NANOS = 1_000_000_000L;
    private static final int SUBSTEPS = 10;

    static {
        String sumoHome = System.getenv("SUMO_HOME");
        if (sumoHome == null) {
            throw new IllegalStateException("variável SUMO_HOME não definida");
        }
        System.load(
                Path.of(sumoHome, "bin", System.mapLibraryName("libtracijni"))
                        .toAbsolutePath()
                        .toString());
    }

    private final Path networkFile;
    private final String trafficLight;
    private final String[][] lanes;
    private final Path guiSettings;
    private boolean running;
    private long startNanos;
    private long steps;
    private int arrived;

    public GuiSimulator(
            Path networkFile, String trafficLight, List<String> lanes, Path guiSettings) {
        this.networkFile = networkFile;
        this.trafficLight = trafficLight;
        this.lanes = TrafficSimulator.chains(lanes);
        this.guiSettings = guiSettings;
    }

    @Override
    public void start(SimulationRun run) {
        close();
        List<String> arguments =
                new ArrayList<>(
                        List.of(
                                "sumo-gui",
                                "--net-file", networkFile.toAbsolutePath().toString(),
                                "--route-files", run.routeFile().toAbsolutePath().toString(),
                                "--seed", Long.toString(run.seed()),
                                "--step-length", Double.toString(1.0 / SUBSTEPS),
                                "--time-to-teleport", "-1",
                                "--no-step-log", "true",
                                "--no-warnings", "true",
                                "--duration-log.disable", "true",
                                "--gui-settings-file", guiSettings.toAbsolutePath().toString(),
                                "--start", "true",
                                "--quit-on-end", "false"));
        if (run.tripInfoFile() != null) {
            arguments.addAll(
                    List.of(
                            "--tripinfo-output", run.tripInfoFile().toAbsolutePath().toString(),
                            "--tripinfo-output.write-unfinished", "true"));
        }
        Simulation.start(new StringVector(arguments));
        running = true;
        steps = 0;
        arrived = 0;
        startNanos = System.nanoTime();
    }

    @Override
    public void setSignalState(String state) {
        TrafficLight.setRedYellowGreenState(trafficLight, state);
    }

    /** Avança um segundo, em passos menores, acompanhando o relógio. */
    @Override
    public void step() {
        arrived = 0;
        for (int i = 0; i < SUBSTEPS; i++) {
            Simulation.step();
            arrived += Simulation.getArrivedNumber();
            waitUntil(startNanos + (steps * SUBSTEPS + i + 1) * SECOND_NANOS / SUBSTEPS);
        }
        steps++;
        if (steps % 60 == 0) {
            long real = (System.nanoTime() - startNanos) / SECOND_NANOS;
            System.out.printf(
                    "tempo simulado: %d min | relógio: %d min %02d s%n",
                    steps / 60, real / 60, real % 60);
        }
    }

    private static void waitUntil(long nanos) {
        long wait = nanos - System.nanoTime();
        if (wait > 0) {
            try {
                Thread.sleep(wait / 1_000_000, (int) (wait % 1_000_000));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("demonstração interrompida", e);
            }
        }
    }

    @Override
    public int[] haltedPerApproach() {
        int[] halted = new int[lanes.length];
        for (int i = 0; i < halted.length; i++) {
            for (String lane : lanes[i]) {
                halted[i] += Lane.getLastStepHaltingNumber(lane);
            }
        }
        return halted;
    }

    @Override
    public int[] nearStopLine(double meters) {
        return idsNearStopLine(meters).stream().mapToInt(List::size).toArray();
    }

    /** A distância é medida ao longo da sequência, a partir da linha de retenção. */
    @Override
    public List<List<String>> idsNearStopLine(double meters) {
        List<List<String>> ids = new ArrayList<>(lanes.length);
        for (String[] chain : lanes) {
            List<String> near = new ArrayList<>();
            double offset = 0;
            for (String lane : chain) {
                if (offset >= meters) {
                    break;
                }
                double length = Lane.getLength(lane);
                for (String vehicle : Lane.getLastStepVehicleIDs(lane)) {
                    if (offset + length - Vehicle.getLanePosition(vehicle) <= meters) {
                        near.add(vehicle);
                    }
                }
                offset += length;
            }
            ids.add(near);
        }
        return ids;
    }

    @Override
    public int[] vehiclesPerLane() {
        int[] vehicles = new int[lanes.length];
        for (int i = 0; i < vehicles.length; i++) {
            for (String lane : lanes[i]) {
                vehicles[i] += Lane.getLastStepVehicleNumber(lane);
            }
        }
        return vehicles;
    }

    @Override
    public int arrivedLastStep() {
        return arrived;
    }

    @Override
    public void close() {
        if (running) {
            Simulation.close();
            running = false;
        }
    }
}
