package movix.env;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class ZoneTimerTest {

    private static List<List<String>> one(String... ids) {
        return List.of(List.of(ids));
    }

    @Test
    void crossingTimeIsMeasuredFromEntryToExit() {
        ZoneTimer timer = new ZoneTimer(1);
        timer.update(1, one("a"));
        timer.update(2, one("a"));
        timer.update(3, one("a"));
        timer.update(4, one());
        assertArrayEquals(new double[] {3}, timer.seconds());
    }

    @Test
    void stalledVehicleRaisesTheValueEvenWithoutCrossings() {
        ZoneTimer timer = new ZoneTimer(1);
        for (int t = 1; t <= 21; t++) {
            timer.update(t, one("parado"));
        }
        assertArrayEquals(new double[] {20}, timer.seconds());
    }

    @Test
    void stalledVehicleOverridesAnOldFastCrossing() {
        ZoneTimer timer = new ZoneTimer(1);
        timer.update(1, one("rapido"));
        timer.update(3, one("parado"));
        for (int t = 4; t <= 20; t++) {
            timer.update(t, one("parado"));
        }
        // O rápido levou 2 s, mas o parado já está há 17 s na zona.
        assertArrayEquals(new double[] {17}, timer.seconds());
    }

    @Test
    void crossingsOlderThanTheWindowAreForgotten() {
        ZoneTimer timer = new ZoneTimer(1);
        timer.update(1, one("a"));
        timer.update(6, one());
        assertArrayEquals(new double[] {5}, timer.seconds());
        timer.update(6 + ZoneTimer.WINDOW_SECONDS, one());
        assertArrayEquals(new double[] {0}, timer.seconds());
    }

    @Test
    void lanesAreIndependent() {
        ZoneTimer timer = new ZoneTimer(2);
        timer.update(1, List.of(List.of("a"), List.of("b")));
        timer.update(3, List.of(List.of(), List.of("b")));
        assertArrayEquals(new double[] {2, 2}, timer.seconds());
    }

    @Test
    void resetForgetsEverything() {
        ZoneTimer timer = new ZoneTimer(1);
        timer.update(1, one("a"));
        timer.update(5, one());
        timer.reset();
        assertArrayEquals(new double[] {0}, timer.seconds());
    }
}
