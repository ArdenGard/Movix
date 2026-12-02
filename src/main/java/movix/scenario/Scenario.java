package movix.scenario;

import java.util.List;

/** Demanda de tráfego com nome, em trechos consecutivos. */
public record Scenario(String name, List<DemandSegment> segments) {

    public double meanNorthSouth() {
        return weightedMean(true);
    }

    public double meanEastWest() {
        return weightedMean(false);
    }

    private double weightedMean(boolean northSouth) {
        double sum = 0;
        double duration = 0;
        for (DemandSegment s : segments) {
            int length = s.end() - s.begin();
            sum += length * (northSouth ? s.northSouth() : s.eastWest());
            duration += length;
        }
        return sum / duration;
    }
}
