package movix.control;

import movix.env.EnvConfig;
import movix.env.TrafficLightEnv;

/** Troca de fase ao atingir um verde predefinido, com resolução de um segundo. */
public final class FixedTimeController implements Controller {

    private static final int SYNTHETIC_FIRST_PHASE_INDEX = 4;

    private final String name;
    private final int[] greens;
    private final int firstPhaseIndex;
    private final int maxGreen;

    public FixedTimeController(String name, int greenNorthSouth, int greenEastWest) {
        this(name, new int[] {greenNorthSouth, greenEastWest}, SYNTHETIC_FIRST_PHASE_INDEX);
    }

    /**
     * @param greens verde de cada fase, em segundos
     * @param firstPhaseIndex posição do one-hot de fase na observação
     */
    public FixedTimeController(String name, int[] greens, int firstPhaseIndex) {
        this.name = name;
        this.greens = greens.clone();
        this.firstPhaseIndex = firstPhaseIndex;
        this.maxGreen = EnvConfig.training().timing().maxGreen();
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public int decisionInterval() {
        return 1;
    }

    @Override
    public int decide(float[] observation, int time) {
        int phase = 0;
        while (observation[firstPhaseIndex + phase] <= 0.5f) {
            phase++;
        }
        int elapsed = Math.round(observation[firstPhaseIndex + greens.length] * maxGreen);
        return elapsed >= greens[phase] ? TrafficLightEnv.SWITCH : TrafficLightEnv.KEEP;
    }
}
