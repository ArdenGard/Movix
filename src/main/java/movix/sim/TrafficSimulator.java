package movix.sim;

import java.util.List;

/**
 * O que o ambiente precisa do simulador; permite testar sem abrir o SUMO.
 *
 * <p>Uma faixa observada pode ser uma sequência de faixas do SUMO separadas por "+", da linha de
 * retenção para trás, como "A_0+B_0". Isso acontece quando uma alça ou um retorno corta a
 * aproximação perto do semáforo: a fila continua no trecho anterior.
 */
public interface TrafficSimulator extends AutoCloseable {

    static String[][] chains(List<String> lanes) {
        return lanes.stream().map(lane -> lane.split("\\+")).toArray(String[][]::new);
    }

    /** Encerra uma execução anterior, se houver, e inicia outra. */
    void start(SimulationRun run);

    /** Aplica o estado às ligações do cruzamento. */
    void setSignalState(String state);

    /** Avança um segundo. */
    void step();

    /** Veículos parados em cada faixa observada. */
    int[] haltedPerApproach();

    /** Veículos, parados ou não, a até {@code meters} do fim de cada faixa observada. */
    int[] nearStopLine(double meters);

    /** Identificadores dos veículos a até {@code meters} do fim de cada faixa observada. */
    List<List<String>> idsNearStopLine(double meters);

    /** Veículos, parados ou não, em toda a extensão de cada faixa observada. */
    int[] vehiclesPerLane();

    /** Veículos que concluíram a viagem no último passo. */
    int arrivedLastStep();

    @Override
    void close();
}
