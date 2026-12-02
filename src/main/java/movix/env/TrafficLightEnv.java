package movix.env;

import java.util.ArrayList;
import java.util.List;
import java.util.function.LongFunction;
import movix.rl.Environment;
import movix.rl.StepResult;
import movix.sim.SimulationRun;
import movix.sim.TrafficSimulator;

/**
 * Cruzamento como problema de RL. Definição completa em docs/mdp.md.
 *
 * <p>Observação: fila por faixa em [0, 1]; fase em one-hot; tempo de verde em [0, 1]; veículos ao
 * alcance do detector por faixa, em [0, 1]. No cruzamento sintético são 11 valores.
 *
 * <p>Ações: {@link #KEEP} mantém o verde por um intervalo; {@link #SWITCH} inicia a troca. O
 * agente só é consultado quando a troca é permitida.
 *
 * <p>Recompensa: r = -(1/C) * soma, em cada segundo do intervalo, dos veículos parados.
 */
public final class TrafficLightEnv implements Environment {

    public static final int KEEP = 0;
    public static final int SWITCH = 1;
    /** Tamanho da observação no cruzamento sintético. */
    public static final int OBSERVATION_SIZE = 11;

    /** Recebe cada segundo simulado; usado pela avaliação. */
    public interface SecondListener {
        void onSecond(int time, int totalHalted, int arrived);
    }

    private final TrafficSimulator simulator;
    private final LongFunction<SimulationRun> runs;
    private final EnvConfig config;
    private final Intersection intersection;
    private final SignalController signal;

    private SecondListener listener = (time, halted, arrived) -> {};
    private boolean skipEmptyPhases;
    private final ZoneTimer zoneTimer;
    private final int[] lastGreen;
    private int[] vehicles;
    private int[] halted;
    private int time;
    private String appliedState;

    public TrafficLightEnv(
            TrafficSimulator simulator, LongFunction<SimulationRun> runs, EnvConfig config) {
        this(simulator, runs, config, Intersection.synthetic());
    }

    public TrafficLightEnv(
            TrafficSimulator simulator,
            LongFunction<SimulationRun> runs,
            EnvConfig config,
            Intersection intersection) {
        this.simulator = simulator;
        this.runs = runs;
        this.config = config;
        this.intersection = intersection;
        this.signal = new SignalController(config.timing(), intersection.greens());
        this.halted = new int[intersection.lanes().size()];
        this.vehicles = new int[intersection.lanes().size()];
        this.zoneTimer = new ZoneTimer(intersection.timedLanes().size());
        this.lastGreen = new int[intersection.phases().size()];
    }

    public void setListener(SecondListener listener) {
        this.listener = listener;
    }

    /** Com {@code true}, a troca vai para a próxima fase com demanda, em vez da seguinte do ciclo. */
    public void setSkipEmptyPhases(boolean skipEmptyPhases) {
        this.skipEmptyPhases = skipEmptyPhases;
    }

    @Override
    public int observationSize() {
        return intersection.observationSize();
    }

    @Override
    public int actionCount() {
        return 2;
    }

    @Override
    public float[] reset(long seed) {
        simulator.start(runs.apply(seed));
        signal.reset(0);
        halted = new int[intersection.lanes().size()];
        vehicles = new int[intersection.lanes().size()];
        zoneTimer.reset();
        java.util.Arrays.fill(lastGreen, 0);
        time = 0;
        appliedState = null;
        while (!signal.canSwitch()) {
            advanceOneSecond();
        }
        return observation();
    }

    @Override
    public StepResult step(int action) {
        if (action != KEEP && action != SWITCH) {
            throw new IllegalArgumentException("ação inválida: " + action);
        }
        if (!signal.canSwitch()) {
            throw new IllegalStateException("step sem decisão pendente; chame reset antes");
        }
        if (action == SWITCH) {
            startSwitch();
        }

        int duration = 0;
        long haltedSeconds = 0;
        boolean decisionPending = false;
        while (!decisionPending && time < config.horizon()) {
            haltedSeconds += advanceOneSecond();
            duration++;
            if (signal.mustSwitch()) {
                startSwitch();
            }
            decisionPending = signal.canSwitch() && duration >= config.decisionInterval();
        }

        double reward = -haltedSeconds / config.rewardScale();
        double tau = duration / (double) EnvConfig.TIME_UNIT_SECONDS;
        // O episódio sempre acaba por limite de tempo: há tráfego depois dele.
        boolean truncated = time >= config.horizon();
        return new StepResult(observation(), reward, false, truncated, tau);
    }

    private void startSwitch() {
        if (skipEmptyPhases) {
            int[] near = simulator.nearStopLine(EnvConfig.DETECTOR_METERS);
            signal.requestSwitch(intersection.nextPhaseWithDemand(signal.phase(), halted, near));
        } else {
            signal.requestSwitch();
        }
    }

    private int advanceOneSecond() {
        String state = signal.state();
        if (!state.equals(appliedState)) {
            simulator.setSignalState(state);
            appliedState = state;
        }
        simulator.step();
        signal.tick();
        time++;

        halted = simulator.haltedPerApproach();
        if (signal.inGreen()) {
            lastGreen[signal.phase()] = time;
        }
        if (intersection.extendedObservation()) {
            vehicles = simulator.vehiclesPerLane();
            List<List<String>> near = simulator.idsNearStopLine(EnvConfig.DETECTOR_METERS);
            List<List<String>> timed = new ArrayList<>();
            for (int lane : intersection.timedLanes()) {
                timed.add(near.get(lane));
            }
            zoneTimer.update(time, timed);
        }
        int total = 0;
        for (int queue : halted) {
            total += queue;
        }
        listener.onSecond(time, total, simulator.arrivedLastStep());
        return total;
    }

    private float[] observation() {
        float[] observation = new float[intersection.observationSize()];
        for (int i = 0; i < halted.length; i++) {
            observation[i] = Math.min(halted[i] / (float) config.queueCapacity(), 1f);
        }
        observation[intersection.firstPhaseIndex() + signal.phase()] = 1f;
        observation[intersection.elapsedIndex()] =
                Math.min(signal.elapsedGreen() / (float) config.timing().maxGreen(), 1f);
        int[] near = simulator.nearStopLine(EnvConfig.DETECTOR_METERS);
        for (int i = 0; i < near.length; i++) {
            observation[intersection.firstDetectorIndex() + i] =
                    Math.min(near[i] / (float) EnvConfig.DETECTOR_CAPACITY, 1f);
        }
        if (intersection.extendedObservation()) {
            for (int p = 0; p < lastGreen.length; p++) {
                observation[intersection.firstRedTimeIndex() + p] =
                        (float) Math.min((time - lastGreen[p]) / EnvConfig.RED_TIME_SCALE, 1);
            }
            for (int i = 0; i < vehicles.length; i++) {
                observation[intersection.firstLaneCountIndex() + i] =
                        Math.min(vehicles[i] / (float) config.queueCapacity(), 1f);
            }
            double[] zone = zoneTimer.seconds();
            for (int i = 0; i < zone.length; i++) {
                observation[intersection.firstZoneTimeIndex() + i] =
                        (float) Math.min(zone[i] / EnvConfig.ZONE_TIME_SCALE, 1);
            }
        }
        return observation;
    }
}
