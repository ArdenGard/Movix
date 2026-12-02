package movix.rl;

/** Contrato mínimo entre o PPO e qualquer ambiente (CartPole ou semáforo). */
public interface Environment {

    int observationSize();

    int actionCount();

    /** Inicia um episódio e devolve a primeira observação. */
    float[] reset(long seed);

    StepResult step(int action);
}
