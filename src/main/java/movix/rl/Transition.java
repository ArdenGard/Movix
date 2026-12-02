package movix.rl;

/**
 * Uma experiência coletada.
 *
 * <p>{@code nextValue} é V(s_{t+1}) calculado sobre o estado seguinte real. Guardá-lo em cada
 * transição é o que permite tratar truncamento corretamente: depois de um reset, a próxima
 * transição do buffer já pertence a outro episódio.
 *
 * @param episodeEnd verdadeiro em término real ou truncamento; interrompe a propagação do GAE
 * @param terminated verdadeiro só em término real; anula o bootstrap de V(s_{t+1})
 */
public record Transition(
        float[] observation,
        int action,
        double logProb,
        double value,
        double reward,
        double nextValue,
        boolean terminated,
        boolean episodeEnd,
        double tau) {

    public Transition {
        if (!(tau > 0)) {
            throw new IllegalArgumentException("tau deve ser positivo: " + tau);
        }
        if (terminated && !episodeEnd) {
            throw new IllegalArgumentException("transição terminal precisa encerrar o episódio");
        }
    }
}
