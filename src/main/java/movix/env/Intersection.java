package movix.env;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/**
 * O que muda de um cruzamento para outro.
 *
 * <p>Observação: fila por faixa; fase em one-hot; tempo de verde; veículos ao alcance do detector
 * por faixa. Com {@code timedLanes}, vêm ainda o tempo sem verde de cada fase, os veículos na
 * faixa inteira e o tempo de travessia da zona do detector nas faixas indicadas.
 *
 * @param trafficLight identificador do semáforo na rede do SUMO
 * @param lanes faixas observadas; a recompensa soma os veículos parados em todas
 * @param phases fases, na ordem em que o ciclo as percorre
 * @param timedLanes índices, em {@code lanes}, das faixas que terminam no semáforo e têm o tempo
 *     de travessia medido; vazio mantém a observação curta
 */
public record Intersection(
        String trafficLight, List<String> lanes, List<Phase> phases, List<Integer> timedLanes) {

    /**
     * @param green estado das ligações durante o verde
     * @param servedLanes índices, em {@code lanes}, das faixas com verde nesta fase
     */
    public record Phase(String green, List<Integer> servedLanes) {}

    /** Cruzamento sintético: 4 aproximações de 1 faixa e 2 fases, sem conversão à esquerda. */
    public static Intersection synthetic() {
        return new Intersection(
                "C",
                List.of("N_C_0", "S_C_0", "E_C_0", "W_C_0"),
                List.of(
                        new Phase("GGrrGGrr", List.of(0, 1)),
                        new Phase("rrGGrrGG", List.of(2, 3))),
                List.of());
    }

    /**
     * Av. Humberto Cereser x Av. José Mezzalira (Caxambu, Jundiaí). As fases seguem a descrição da
     * prefeitura; o verde do sentido Jarinu em frente junto com a fase 2 foi deduzido da geometria.
     *
     * <p>Ligações: 0 leste em frente, 1 leste à esquerda, 2 Mezzalira à direita, 3 Mezzalira à
     * esquerda, 4 oeste à direita, 5 oeste em frente. O sentido Centro em frente (ligação 0) fica
     * livre em todas as fases; a ligação 3 entra por uma faixa de aceleração (suposta) e não o
     * cruza.
     */
    public static Intersection caxambu() {
        return new Intersection(
                "C",
                List.of("E_C_0", "E_C_1", "W_C_0", "W_C_1", "M_C_0", "E_up_0", "W_up_0"),
                List.of(
                        new Phase("GrGGrr", List.of(0, 4)),
                        new Phase("GrrrGG", List.of(0, 2, 3)),
                        new Phase("GGrrrr", List.of(0, 1))),
                List.of(0, 1, 2, 3, 4));
    }

    /** Semáforo único que o SUMO cria ao juntar as duas metades do cruzamento da Latorre. */
    public static final String LATORRE_TRAFFIC_LIGHT =
            "joinedS_253270648_256952828_cluster_265482327_265482328_cluster_265482329_265482330";

    /**
     * Av. Nove de Julho x Av. Prefeito Luís Latorre (Jundiaí), com a geometria importada do
     * OpenStreetMap ({@code sumo/latorre-gerar.cmd}). Cada pista da Nove de Julho é um nó, e os
     * dois são ligados pelos trechos da Latorre no canteiro, de ~9 m. Três das quatro conversões
     * à direita têm alça livre, fora do semáforo. A Nove de Julho tem 3 faixas por sentido e a
     * Latorre, 2.
     *
     * <p>Faixas observadas, cada uma da linha de retenção para trás: 0-2 Nove de Julho norte, 3-5
     * Nove de Julho sul, 6-7 Latorre leste, 8-9 Latorre oeste, 10-11 canteiro da Latorre leste,
     * 12-13 canteiro da Latorre oeste.
     *
     * <p>O plano real não é público. As fases 0 e 2 são as que o SUMO gera para o conjunto; as
     * fases 1 e 3 (suposição) dão vez às conversões à esquerda. Nelas, as faixas servidas são a da
     * esquerda na aproximação e a do canteiro: o canteiro cabe 1 carro por faixa, então a fila de
     * quem vai virar fica na aproximação.
     *
     * <p>Ligações no nó da pista norte: 0 oeste à direita, 1-2 oeste em frente, 3 norte à direita,
     * 4-6 norte em frente, 7 norte à esquerda, 8-9 leste em frente (canteiro), 10 leste à
     * esquerda. No nó da pista sul: 11-12 oeste em frente (canteiro), 13 leste à direita, 14-15
     * leste em frente, 16 sul à direita, 17-19 sul em frente.
     */
    public static Intersection latorre() {
        List<String> lanes = new ArrayList<>();
        // Trechos de cada faixa e quantas faixas a via tem.
        Map<String, Integer> approaches = new LinkedHashMap<>();
        approaches.put("361648991#2_%d+361648991#1_%d", 3);
        approaches.put("1344483754#3_%d+1344483754#2_%d+1344483754#0_%d", 3);
        approaches.put("1447690456#2_%d+1447690456#1_%d", 2);
        approaches.put("1305625159#0_%d", 2);
        approaches.put("32670784#0_%d", 2);
        approaches.put("1305625159#2_%d", 2);
        approaches.forEach(
                (approach, count) -> {
                    for (int lane = 0; lane < count; lane++) {
                        lanes.add(approach.replace("%d", Integer.toString(lane)));
                    }
                });
        List<Integer> all = new ArrayList<>();
        for (int i = 0; i < lanes.size(); i++) {
            all.add(i);
        }
        return new Intersection(
                LATORRE_TRAFFIC_LIGHT,
                lanes,
                List.of(
                        // 0: Nove de Julho nos dois sentidos; quem vira à esquerda para no canteiro
                        new Phase("rrrGGGGGrrrrrrrrGGGG", List.of(0, 1, 2, 3, 4, 5)),
                        // 1: Nove de Julho norte e o canteiro se esvazia (esquerda protegida)
                        new Phase("rrrGGGGGrrrGGrrrrrrr", List.of(2, 13)),
                        // 2: Latorre nos dois sentidos; a esquerda do sentido leste cede
                        new Phase(
                                "GGGrrrrrGGgGGGGGrrrr", List.of(6, 7, 8, 9, 10, 11, 12, 13)),
                        // 3: Latorre leste com esquerda protegida
                        new Phase("rrrrrrrrGGGGGGGGrrrr", List.of(7, 11))),
                all);
    }

    public List<String> greens() {
        return phases.stream().map(Phase::green).toList();
    }

    public int firstPhaseIndex() {
        return lanes.size();
    }

    public int elapsedIndex() {
        return lanes.size() + phases.size();
    }

    public int firstDetectorIndex() {
        return elapsedIndex() + 1;
    }

    public boolean extendedObservation() {
        return !timedLanes.isEmpty();
    }

    public int firstRedTimeIndex() {
        return firstDetectorIndex() + lanes.size();
    }

    public int firstLaneCountIndex() {
        return firstRedTimeIndex() + phases.size();
    }

    public int firstZoneTimeIndex() {
        return firstLaneCountIndex() + lanes.size();
    }

    public int observationSize() {
        return extendedObservation()
                ? firstZoneTimeIndex() + timedLanes.size()
                : firstDetectorIndex() + lanes.size();
    }

    /** Fase atual, lida do one-hot da observação. */
    public int currentPhase(float[] observation) {
        for (int i = 0; i < phases.size(); i++) {
            if (observation[firstPhaseIndex() + i] > 0.5f) {
                return i;
            }
        }
        throw new IllegalArgumentException("observação sem fase ativa");
    }

    /** Faixas servidas nesta fase e que perdem o verde em alguma outra. */
    public List<Integer> gatedLanes(int phase) {
        List<Integer> gated = new ArrayList<>();
        for (int lane : phases.get(phase).servedLanes()) {
            if (!servedInEveryPhase(lane)) {
                gated.add(lane);
            }
        }
        return gated;
    }

    /** Faixas que têm verde em outra fase, mas não nesta. */
    public List<Integer> lanesOnRed(int phase) {
        TreeSet<Integer> red = new TreeSet<>();
        phases.forEach(p -> red.addAll(p.servedLanes()));
        red.removeAll(phases.get(phase).servedLanes());
        return List.copyOf(red);
    }

    /**
     * Próxima fase, na ordem do ciclo, com veículo parado ou ao alcance do detector em uma faixa
     * que depende dela. Sem demanda em nenhuma, segue o ciclo normalmente.
     */
    public int nextPhaseWithDemand(int phase, int[] halted, int[] near) {
        int count = phases.size();
        for (int step = 1; step < count; step++) {
            int candidate = (phase + step) % count;
            for (int lane : gatedLanes(candidate)) {
                if (halted[lane] > 0 || near[lane] > 0) {
                    return candidate;
                }
            }
        }
        return (phase + 1) % count;
    }

    private boolean servedInEveryPhase(int lane) {
        return phases.stream().allMatch(p -> p.servedLanes().contains(lane));
    }
}
