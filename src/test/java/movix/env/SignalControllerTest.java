package movix.env;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class SignalControllerTest {

    private static final SignalTiming TIMING = new SignalTiming(10, 60, 3, 2);

    private static void tick(SignalController signal, int seconds) {
        for (int i = 0; i < seconds; i++) {
            signal.tick();
        }
    }

    @Test
    void cannotSwitchBeforeMinimumGreen() {
        SignalController signal = new SignalController(TIMING);
        tick(signal, 9);
        assertFalse(signal.canSwitch());
        assertThrows(IllegalStateException.class, signal::requestSwitch);
        signal.tick();
        assertTrue(signal.canSwitch());
    }

    @Test
    void mustSwitchAtMaximumGreen() {
        SignalController signal = new SignalController(TIMING);
        tick(signal, 59);
        assertFalse(signal.mustSwitch());
        signal.tick();
        assertTrue(signal.mustSwitch());
    }

    @Test
    void transitionFollowsYellowThenAllRedThenOtherGreen() {
        SignalController signal = new SignalController(TIMING);
        tick(signal, 10);
        signal.requestSwitch();

        List<String> states = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            states.add(signal.state());
            signal.tick();
        }
        assertEquals(
                List.of(
                        "yyrryyrr", "yyrryyrr", "yyrryyrr", "rrrrrrrr", "rrrrrrrr", "rrGGrrGG"),
                states);
        assertEquals(SignalController.EAST_WEST, signal.phase());
    }

    @Test
    void newGreenRestartsMinimumGreen() {
        SignalController signal = new SignalController(TIMING);
        tick(signal, 10);
        signal.requestSwitch();
        tick(signal, 5);
        assertEquals(0, signal.elapsedGreen());
        assertFalse(signal.canSwitch());
    }

    @Test
    void cannotRequestSwitchDuringClearance() {
        SignalController signal = new SignalController(TIMING);
        tick(signal, 10);
        signal.requestSwitch();
        assertFalse(signal.canSwitch());
        assertThrows(IllegalStateException.class, signal::requestSwitch);
    }

    @Test
    void zeroAllRedGoesFromYellowToGreen() {
        SignalController signal = new SignalController(new SignalTiming(10, 60, 3, 0));
        tick(signal, 10);
        signal.requestSwitch();
        tick(signal, 3);
        assertEquals("rrGGrrGG", signal.state());
    }

    /** Sob pedidos aleatórios, nenhuma sequência insegura pode aparecer. */
    @Test
    void randomRequestsNeverProduceUnsafeSequences() {
        Random random = new Random(1);
        SignalController signal = new SignalController(TIMING);
        String previous = signal.state();
        int sameFor = 0;

        for (int second = 0; second < 200_000; second++) {
            if (signal.mustSwitch() || (signal.canSwitch() && random.nextBoolean())) {
                signal.requestSwitch();
            }
            String state = signal.state();
            assertFalse(state.contains("G") && state.contains("y"));
            assertAllowedTransition(previous, state, sameFor);
            sameFor = state.equals(previous) ? sameFor + 1 : 1;
            previous = state;
            signal.tick();
        }
    }

    private static void assertAllowedTransition(String previous, String state, int sameFor) {
        if (previous.equals(state)) {
            return;
        }
        if (previous.contains("G")) {
            assertTrue(state.contains("y"), previous + " -> " + state);
            assertTrue(sameFor >= 10, "verde curto: " + sameFor);
            assertTrue(sameFor <= 60, "verde longo: " + sameFor);
        } else if (previous.contains("y")) {
            assertEquals("rrrrrrrr", state);
            assertEquals(3, sameFor);
        } else {
            assertTrue(state.contains("G"), previous + " -> " + state);
            assertEquals(2, sameFor);
        }
    }
}
