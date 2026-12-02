package movix.scenario;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Cenários de avaliação (fixos) e gerador de demanda de treino (aleatório). */
public final class Scenarios {

    public static final int DEMAND_SECONDS = 3600;

    private static final int MIN_TOTAL_FLOW = 300;
    private static final int MAX_TOTAL_FLOW = 1000;

    private Scenarios() {}

    public static Scenario balanced() {
        return new Scenario("balanceado", List.of(new DemandSegment(0, DEMAND_SECONDS, 450, 450)));
    }

    /** A via principal é a Leste-Oeste. */
    public static Scenario mainRoadHeavy() {
        return new Scenario(
                "principal-pesada", List.of(new DemandSegment(0, DEMAND_SECONDS, 150, 800)));
    }

    public static Scenario changing() {
        return new Scenario(
                "demanda-variavel",
                List.of(
                        new DemandSegment(0, 600, 250, 250),
                        new DemandSegment(600, 1500, 200, 700),
                        new DemandSegment(1500, 2700, 650, 200),
                        new DemandSegment(2700, DEMAND_SECONDS, 400, 400)));
    }

    public static List<Scenario> evaluation() {
        return List.of(balanced(), mainRoadHeavy(), changing());
    }

    /**
     * Demanda de treino: de 1 a 3 trechos iguais; em cada um, sorteia o fluxo somado dos dois
     * eixos e a fração que vai para cada eixo.
     */
    public static Scenario randomTraining(long seed) {
        Random random = new Random(seed);
        int count = 1 + random.nextInt(3);
        int length = DEMAND_SECONDS / count;

        List<DemandSegment> segments = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            int total =
                    MIN_TOTAL_FLOW + random.nextInt(MAX_TOTAL_FLOW - MIN_TOTAL_FLOW + 1);
            double share = 0.1 + 0.8 * random.nextDouble();
            int northSouth = (int) Math.round(total * share);
            int end = i == count - 1 ? DEMAND_SECONDS : (i + 1) * length;
            segments.add(new DemandSegment(i * length, end, northSouth, total - northSouth));
        }
        return new Scenario("treino-" + seed, segments);
    }
}
