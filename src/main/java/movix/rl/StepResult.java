package movix.rl;

/**
 * Resultado de um passo do ambiente.
 *
 * @param observation estado seguinte (em truncamento, é o último estado real do episódio)
 * @param reward recompensa acumulada no intervalo de decisão
 * @param terminated o episódio chegou a um estado terminal real, sem valor futuro
 * @param truncated o episódio foi cortado por limite de tempo, ainda com valor futuro
 * @param tau duração do intervalo em unidades de decisão; o desconto aplicado é gamma^tau
 */
public record StepResult(
        float[] observation, double reward, boolean terminated, boolean truncated, double tau) {

    public StepResult {
        if (!(tau > 0)) {
            throw new IllegalArgumentException("tau deve ser positivo: " + tau);
        }
    }

    public boolean episodeEnded() {
        return terminated || truncated;
    }
}
