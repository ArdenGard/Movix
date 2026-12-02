package movix.control;

import java.util.ArrayList;
import java.util.List;
import movix.env.SignalTiming;
import movix.scenario.DemandSegment;
import movix.scenario.Scenario;

/**
 * Tempo fixo pelo método de Webster:
 *
 * <pre>
 * y_i = q_i / s;  Y = soma de y_i;  L = tempo perdido por ciclo
 * C   = (1.5 L + 5) / (1 - Y)
 * g_i = (C - L) * y_i / Y
 * </pre>
 */
public final class Webster {

    /** Maior Y aceito; acima disso a fórmula explode perto da saturação. */
    private static final double MAX_FLOW_RATIO = 0.9;

    /** Sem hífen: no resumo, o hífen separa a família do controlador (ppo-1, ppo-2...). */
    public static final String PERIOD_PLAN_NAME = "webster_periodo";

    private Webster() {}

    /** Verdes de Norte-Sul e Leste-Oeste, em segundos, dentro dos limites do semáforo. */
    public static int[] greens(
            double flowNorthSouth, double flowEastWest, double saturation, SignalTiming timing) {
        return greens(new double[] {flowNorthSouth, flowEastWest}, saturation, timing);
    }

    /** Verde de cada fase, a partir do fluxo crítico de cada uma, em veículos por hora. */
    public static int[] greens(double[] criticalFlows, double saturation, SignalTiming timing) {
        int phases = criticalFlows.length;
        double y = 0;
        for (double flow : criticalFlows) {
            y += flow / saturation;
        }
        int[] greens = new int[phases];
        if (y <= 0) {
            java.util.Arrays.fill(greens, timing.minGreen());
            return greens;
        }

        double lost = (double) phases * timing.clearance();
        double cycle = (1.5 * lost + 5) / (1 - Math.min(y, MAX_FLOW_RATIO));
        cycle = Math.min(cycle, phases * (timing.maxGreen() + (double) timing.clearance()));
        double totalGreen = cycle - lost;

        for (int i = 0; i < phases; i++) {
            greens[i] = clamp(totalGreen * (criticalFlows[i] / saturation) / y, timing);
        }
        return greens;
    }

    public static FixedTimeController controllerFor(
            Scenario scenario, double saturation, SignalTiming timing) {
        int[] greens =
                greens(scenario.meanNorthSouth(), scenario.meanEastWest(), saturation, timing);
        return new FixedTimeController("webster", greens[0], greens[1]);
    }

    /** Um plano de Webster para cada trecho de demanda do cenário. */
    public static PeriodPlanController periodControllerFor(
            Scenario scenario, double saturation, SignalTiming timing) {
        List<PeriodPlanController.Period> periods = new ArrayList<>();
        for (DemandSegment segment : scenario.segments()) {
            int[] greens = greens(segment.northSouth(), segment.eastWest(), saturation, timing);
            periods.add(
                    new PeriodPlanController.Period(
                            segment.begin(),
                            new FixedTimeController("plano", greens[0], greens[1])));
        }
        return new PeriodPlanController(PERIOD_PLAN_NAME, periods);
    }

    private static int clamp(double green, SignalTiming timing) {
        return (int) Math.max(timing.minGreen(), Math.min(timing.maxGreen(), Math.round(green)));
    }
}
