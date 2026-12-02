package movix.env;

/**
 * Configuração do ambiente.
 *
 * @param decisionInterval segundos mínimos entre decisões
 * @param horizon duração do episódio em segundos
 * @param rewardScale constante C da recompensa
 * @param queueCapacity fila usada na normalização (300 m / 7,5 m por veículo)
 */
public record EnvConfig(
        SignalTiming timing,
        int decisionInterval,
        int horizon,
        double rewardScale,
        int queueCapacity) {

    public static final int DEFAULT_DECISION_INTERVAL = 1;
    /** Unidade de tau: fixa, para o desconto por segundo não depender do intervalo de decisão. */
    public static final int TIME_UNIT_SECONDS = 5;
    public static final int EPISODE_SECONDS = 3600;
    /** Alcance do detector, a montante da linha de retenção. */
    public static final double DETECTOR_METERS = 30.0;
    /** Veículos que cabem no alcance do detector: 30 m / 7,5 m por veículo. */
    public static final int DETECTOR_CAPACITY = 4;
    /** Calibrada para V(s) ficar na ordem de unidades; com 100, o crítico dominava o gradiente. */
    public static final double REWARD_SCALE = 1000.0;
    public static final int QUEUE_CAPACITY = 40;
    /** Normaliza o tempo sem verde; com 3 fases, o máximo possível é 135 s. */
    public static final double RED_TIME_SCALE = 120.0;
    /** Normaliza o tempo na zona do detector; livre, um veículo leva cerca de 3 s. */
    public static final double ZONE_TIME_SCALE = 60.0;

    public static EnvConfig training() {
        return new EnvConfig(
                SignalTiming.defaults(),
                DEFAULT_DECISION_INTERVAL,
                EPISODE_SECONDS,
                REWARD_SCALE,
                QUEUE_CAPACITY);
    }

    public EnvConfig with(int newDecisionInterval, int newHorizon) {
        return new EnvConfig(timing, newDecisionInterval, newHorizon, rewardScale, queueCapacity);
    }
}
