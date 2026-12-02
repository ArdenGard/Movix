package movix.control;

import java.util.List;

/** Plano de tempo fixo que muda em horários predefinidos, como um plano por período do dia. */
public final class PeriodPlanController implements Controller {

    /** Plano válido a partir de {@code begin}, até o início do período seguinte. */
    public record Period(int begin, FixedTimeController plan) {}

    private final String name;
    private final List<Period> periods;

    /** @param periods em ordem crescente de início; o primeiro deve começar em 0 */
    public PeriodPlanController(String name, List<Period> periods) {
        if (periods.isEmpty() || periods.getFirst().begin() != 0) {
            throw new IllegalArgumentException("o primeiro período deve começar em 0");
        }
        this.name = name;
        this.periods = List.copyOf(periods);
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public int decisionInterval() {
        return 1;
    }

    @Override
    public int decide(float[] observation, int time) {
        Period current = periods.getFirst();
        for (Period period : periods) {
            if (period.begin() <= time) {
                current = period;
            }
        }
        return current.plan().decide(observation, time);
    }
}
