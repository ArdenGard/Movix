package movix.eval;

/**
 * Métricas de um episódio de avaliação.
 *
 * @param averageWaiting média por veículo de espera na via mais atraso para entrar na rede (s)
 * @param averageQueue veículos parados, em média, durante a hora de demanda
 * @param throughput veículos que concluíram a viagem durante a hora de demanda
 * @param totalWaiting veículo-segundos parados durante a hora de demanda
 * @param unfinished veículos que não concluíram a viagem até o fim do período de esvaziamento
 */
public record EpisodeMetrics(
        double averageWaiting,
        double averageQueue,
        long throughput,
        long totalWaiting,
        long unfinished) {}
