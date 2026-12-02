package movix.sim;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;

/** Simulador roteirizado: a fila em cada segundo vem de uma função, sem SUMO. */
public final class FakeSimulator implements TrafficSimulator {

    public final List<SimulationRun> runs = new ArrayList<>();
    /** Estado efetivamente ativo em cada segundo simulado. */
    public final List<String> statesPerSecond = new ArrayList<>();

    private final IntFunction<int[]> haltedAtSecond;
    private final IntFunction<int[]> nearAtSecond;
    private final int arrivedPerSecond;
    private IntFunction<int[]> vehiclesAtSecond;
    private IntFunction<List<List<String>>> idsAtSecond;
    private String state;
    private int second;

    public FakeSimulator(IntFunction<int[]> haltedAtSecond, int arrivedPerSecond) {
        this(haltedAtSecond, second -> new int[4], arrivedPerSecond);
    }

    public FakeSimulator(
            IntFunction<int[]> haltedAtSecond,
            IntFunction<int[]> nearAtSecond,
            int arrivedPerSecond) {
        this.haltedAtSecond = haltedAtSecond;
        this.nearAtSecond = nearAtSecond;
        this.arrivedPerSecond = arrivedPerSecond;
        this.vehiclesAtSecond = haltedAtSecond;
        this.idsAtSecond =
                second -> {
                    List<List<String>> empty = new ArrayList<>();
                    for (int i = 0; i < haltedAtSecond.apply(second).length; i++) {
                        empty.add(List.of());
                    }
                    return empty;
                };
    }

    /** Veículos em cada faixa; por padrão, os mesmos que estão parados. */
    public FakeSimulator withVehicles(IntFunction<int[]> vehicles) {
        this.vehiclesAtSecond = vehicles;
        return this;
    }

    /** Veículos na zona do detector; por padrão, nenhum. */
    public FakeSimulator withIdsNearStopLine(IntFunction<List<List<String>>> ids) {
        this.idsAtSecond = ids;
        return this;
    }

    @Override
    public void start(SimulationRun run) {
        runs.add(run);
        statesPerSecond.clear();
        second = 0;
        state = null;
    }

    @Override
    public void setSignalState(String newState) {
        state = newState;
    }

    @Override
    public void step() {
        second++;
        statesPerSecond.add(state);
    }

    @Override
    public int[] haltedPerApproach() {
        return haltedAtSecond.apply(second);
    }

    @Override
    public int[] nearStopLine(double meters) {
        return nearAtSecond.apply(second);
    }

    @Override
    public List<List<String>> idsNearStopLine(double meters) {
        return idsAtSecond.apply(second);
    }

    @Override
    public int[] vehiclesPerLane() {
        return vehiclesAtSecond.apply(second);
    }

    @Override
    public int arrivedLastStep() {
        return arrivedPerSecond;
    }

    @Override
    public void close() {}
}
