package movix.control;

/** Decide manter ou trocar a fase; PPO e tempo fixo usam exatamente o mesmo ambiente. */
public interface Controller {

    String name();

    /** Segundos mínimos entre consultas. */
    int decisionInterval();

    /** Controladores que veem o detector podem pular fases sem veículos. */
    default boolean skipsEmptyPhases() {
        return false;
    }

    /**
     * @param observation estado atual do cruzamento
     * @param time segundos desde o início da simulação
     */
    int decide(float[] observation, int time);
}
