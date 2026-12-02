package movix.rl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Random;
import org.junit.jupiter.api.Test;

class CategoricalTest {

    @Test
    void neverSamplesZeroProbabilityAction() {
        Random random = new Random(1);
        for (int i = 0; i < 10_000; i++) {
            assertEquals(1, Categorical.sample(new float[] {0f, 1f, 0f}, random));
        }
    }

    @Test
    void empiricalFrequencyMatchesProbability() {
        Random random = new Random(42);
        int n = 100_000;
        int ones = 0;
        for (int i = 0; i < n; i++) {
            ones += Categorical.sample(new float[] {0.3f, 0.7f}, random);
        }
        assertEquals(0.7, ones / (double) n, 0.01);
    }

    @Test
    void sameSeedGivesSameSequence() {
        Random a = new Random(7);
        Random b = new Random(7);
        float[] p = {0.2f, 0.5f, 0.3f};
        for (int i = 0; i < 1000; i++) {
            assertEquals(Categorical.sample(p, a), Categorical.sample(p, b));
        }
    }

    @Test
    void rejectsDistributionWithoutPositiveProbability() {
        assertThrows(
                IllegalArgumentException.class,
                () -> Categorical.sample(new float[] {0f, 0f}, new Random(1)));
    }

    @Test
    void argmaxReturnsLargest() {
        assertEquals(2, Categorical.argmax(new float[] {0.1f, 0.2f, 0.7f}));
    }
}
