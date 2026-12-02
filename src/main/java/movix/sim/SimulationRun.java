package movix.sim;

import java.nio.file.Path;

/**
 * Parâmetros de uma execução do simulador.
 *
 * @param tripInfoFile destino do relatório de viagens, ou null quando não for necessário
 */
public record SimulationRun(long seed, Path routeFile, Path tripInfoFile) {}
