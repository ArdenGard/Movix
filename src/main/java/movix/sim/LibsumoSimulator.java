package movix.sim;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.eclipse.sumo.libsumo.Lane;
import org.eclipse.sumo.libsumo.Simulation;
import org.eclipse.sumo.libsumo.StringVector;
import org.eclipse.sumo.libsumo.TrafficLight;
import org.eclipse.sumo.libsumo.Vehicle;

/** Roda o SUMO dentro da JVM, via libsumo: uma simulação por vez nesta JVM. */
public final class LibsumoSimulator implements TrafficSimulator {

    private static final String DEFAULT_TRAFFIC_LIGHT = "C";
    private static final String[] DEFAULT_LANES = {"N_C_0", "S_C_0", "E_C_0", "W_C_0"};

    static {
        String sumoHome = System.getenv("SUMO_HOME");
        if (sumoHome == null) {
            throw new IllegalStateException("variável SUMO_HOME não definida");
        }
        // O System32 tem outra libcrypto.dll, incompatível, que teria prioridade sobre a do SUMO.
        for (String library : new String[] {"libcrypto", "libsumojni"}) {
            System.load(
                    Path.of(sumoHome, "bin", System.mapLibraryName(library))
                            .toAbsolutePath()
                            .toString());
        }
    }

    private final Path networkFile;
    private final String trafficLight;
    private final String[][] lanes;
    private boolean running;

    public LibsumoSimulator(Path networkFile) {
        this(networkFile, DEFAULT_TRAFFIC_LIGHT, List.of(DEFAULT_LANES));
    }

    /** @param lanes faixas observadas; ver {@link TrafficSimulator} para a sequência "a+b" */
    public LibsumoSimulator(Path networkFile, String trafficLight, List<String> lanes) {
        this.networkFile = networkFile;
        this.trafficLight = trafficLight;
        this.lanes = TrafficSimulator.chains(lanes);
    }

    @Override
    public void start(SimulationRun run) {
        close();
        List<String> arguments =
                new ArrayList<>(
                        List.of(
                                "sumo",
                                "--net-file", networkFile.toAbsolutePath().toString(),
                                "--route-files", run.routeFile().toAbsolutePath().toString(),
                                "--seed", Long.toString(run.seed()),
                                "--step-length", "1",
                                // Com teleporte, veículos presos sumiriam da fila e das métricas.
                                "--time-to-teleport", "-1",
                                "--no-step-log", "true",
                                "--no-warnings", "true",
                                "--duration-log.disable", "true"));
        if (run.tripInfoFile() != null) {
            arguments.addAll(
                    List.of(
                            "--tripinfo-output", run.tripInfoFile().toAbsolutePath().toString(),
                            "--tripinfo-output.write-unfinished", "true"));
        }
        Simulation.start(new StringVector(arguments));
        running = true;
    }

    @Override
    public void setSignalState(String state) {
        TrafficLight.setRedYellowGreenState(trafficLight, state);
    }

    @Override
    public void step() {
        Simulation.step();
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
        return Simulation.getArrivedNumber();
    }

    @Override
    public void close() {
        if (running) {
            Simulation.close();
            running = false;
        }
    }
}
