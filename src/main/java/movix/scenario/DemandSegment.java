package movix.scenario;

/**
 * Demanda constante em um trecho do episódio.
 *
 * @param northSouth veículos/h em cada aproximação Norte e Sul
 * @param eastWest veículos/h em cada aproximação Leste e Oeste
 */
public record DemandSegment(int begin, int end, int northSouth, int eastWest) {

    public DemandSegment {
        if (end <= begin || northSouth < 0 || eastWest < 0) {
            throw new IllegalArgumentException("trecho de demanda inválido");
        }
    }
}
