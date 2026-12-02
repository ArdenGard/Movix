package movix.control;

import movix.env.Intersection;
import movix.env.TrafficLightEnv;

/**
 * Controle atuado clássico: mantém o verde enquanto o detector vê veículos na fase verde e troca
 * quando ele fica vazio e há alguém parado no vermelho. Faixas com verde em todas as fases não
 * contam, porque não dependem da troca.
 */
public final class ActuatedController implements Controller {

    private final Intersection intersection;

    public ActuatedController() {
        this(Intersection.synthetic());
    }

    public ActuatedController(Intersection intersection) {
        this.intersection = intersection;
    }

    @Override
    public String name() {
        return "atuado";
    }

    @Override
    public int decisionInterval() {
        return 1;
    }

    @Override
    public boolean skipsEmptyPhases() {
        return true;
    }

    @Override
    public int decide(float[] o, int time) {
        int phase = intersection.currentPhase(o);
        float nearOnGreen = 0;
        for (int lane : intersection.gatedLanes(phase)) {
            nearOnGreen += o[intersection.firstDetectorIndex() + lane];
        }
        float queueOnRed = 0;
        for (int lane : intersection.lanesOnRed(phase)) {
            queueOnRed += o[lane];
        }
        return queueOnRed > 0 && nearOnGreen == 0
                ? TrafficLightEnv.SWITCH
                : TrafficLightEnv.KEEP;
    }
}
