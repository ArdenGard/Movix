package movix.control;

import movix.env.EnvConfig;
import movix.rl.ActorCritic;

/** Política treinada, usada de forma determinística na avaliação. */
public final class PpoController implements Controller {

    private final String name;
    private final ActorCritic network;

    public PpoController(String name, ActorCritic network) {
        this.name = name;
        this.network = network;
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public int decisionInterval() {
        return EnvConfig.training().decisionInterval();
    }

    @Override
    public boolean skipsEmptyPhases() {
        return true;
    }

    @Override
    public int decide(float[] observation, int time) {
        return network.greedyAction(observation);
    }
}
